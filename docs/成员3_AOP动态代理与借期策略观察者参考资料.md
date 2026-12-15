# 成员 3 参考资料：JDK 动态代理、拦截器责任链与图书借期策略/观察者事件

> **定位**：负责 MiniSpring 的“基于接口的 JDK 动态代理 + 日志/耗时拦截器责任链”，以及 `demo-library` 的“学生/教师借期策略”和“借阅成功同步事件观察者”，对应**执行模型（四条运行时路径）**与**图 4（AOP 与业务调用时序图）**。

---

## 1. 负责的源码文件导航

### 1.1 框架层（`minispring-core`）
| 文件 | 核心职责 | 重点关注方法 |
| :--- | :--- | :--- |
| `core/annotation/Monitored.java` | 标记在业务实现类 `public` 方法上，触发 AOP 增强 | — |
| `core/aop/ProxyFactory.java` / `JdkProxyFactory.java` | 扫描 `@Monitored`、校验接口并生成 JDK 动态代理（代理模式） | `wrapIfNecessary`、`handleInvocation`、`collectAllInterfaces` |
| `core/aop/MethodInvocation.java` / `DefaultMethodInvocation.java` | 每次代理调用新建的调用上下文，按索引推进拦截器链 | `proceed()` |
| `core/aop/MethodInterceptor.java` | 拦截器统一接口（责任链模式） | `invoke(MethodInvocation)` |
| `core/aop/LoggingInterceptor.java` | 外层日志拦截器（`log-enter` / `finally: log-exit`） | `invoke` |
| `core/aop/TimingInterceptor.java` | 内层耗时拦截器（`timer-start` / `finally: duration + timer-end`） | `invoke` |
| `core/aop/TraceRecorder.java` | 可观察轨迹与耗时记录器，供测试精准断言 | `record`、`recordDuration`、`getEvents` |

### 1.2 业务层（`demo-library`）
| 文件 | 核心职责 |
| :--- | :--- |
| `library/model/BorrowerRole.java` | 借阅者身份枚举：`STUDENT`、`TEACHER` |
| `library/policy/BorrowPolicy.java` / `StudentBorrowPolicy.java` / `TeacherBorrowPolicy.java` | 借期计算策略接口与实现（学生 14 天、教师 30 天） |
| `library/policy/BorrowPolicyRouter.java` | 根据每次请求的 `BorrowerRole` 动态路由对应策略 |
| `library/event/BorrowSucceededEvent.java` | 借阅成功事件载体（不可变 `record`） |
| `library/event/BorrowEventListener.java` / `BorrowEventPublisher.java` | 同步事件发布器与监听器抽象（观察者模式） |
| `library/event/BorrowNoticeListener.java` / `BorrowAuditListener.java` | 通知监听器（委托 `NoticeSender`）与内存审计监听器 |

---

## 2. 核心机制与代码走读

### 2.1 JDK 动态代理与方法匹配逻辑
1. `JdkProxyFactory.wrapIfNecessary(beanName, target)` 先扫描实现类（`target.getClass().getMethods()`）是否存在标注了 `@Monitored` 的非 `Object` 公开方法；若不存在，直接返回原始 `target`（零代理开销）。
2. 若存在 `@Monitored`，调用 `collectAllInterfaces(targetClass)` 沿继承链收集全部接口；若接口为空，立即抛出 `BeanCreationException`（对应 `E05`）。
3. 代理拦截逻辑 `handleInvocation(...)`：
   - `Object` 自带方法（`equals`/`hashCode`/`toString`）直接反射转发，不走拦截器；
   - 通过 `targetClass.getMethod(method.getName(), method.getParameterTypes())` 定位实现类方法；
   - 若实现类方法标有 `@Monitored`，**每次调用都 `new DefaultMethodInvocation(...)`**，顺序传入 `[LoggingInterceptor, TimingInterceptor]` 并执行 `proceed()`；
   - 未标注 `@Monitored` 的接口方法（如 `VenueOperations.getRegisteredCount()`）直接转发给目标，不产生任何拦截轨迹。

### 2.2 固定嵌套顺序与异常传播（`finally` 机制）
- 正常执行轨迹严格为：
  `log-enter` → `timer-start` → `target`（仅执行 1 次）→ `timer-end` → `log-exit`。
- 异常路径：
  1. 目标方法抛出 `RuntimeException` 时，Java 反射会将其包裹在 `InvocationTargetException` 中；
  2. `DefaultMethodInvocation.proceed()` 捕获 `InvocationTargetException` 并立即 `throw ex.getTargetException()`，把**原始业务异常原样抛出**；
  3. 异常沿调用栈向外回退时，依次触发 `TimingInterceptor` 的 `finally`（记录耗时与 `timer-end`）和 `LoggingInterceptor` 的 `finally`（记录 `log-exit`），最后原样到达业务调用方（`T10` 验证）。

### 2.3 策略路由与同步事件解耦
- `BorrowPolicyRouter` 通过 MiniSpring 构造器注入获得 `StudentBorrowPolicy` 与 `TeacherBorrowPolicy`，每次借书按 `request.role()` 动态路由，不修改 `StandardBorrowWorkflow`。
- `BorrowEventPublisher` 在借阅记录落库后同步遍历通知 `BorrowNoticeListener` 与 `BorrowAuditListener`；由于 `book.borrow()` 失败时会提前抛异常，失败借阅不会走到发布步骤，保证两个监听器均零触发（`T16` 验证）。

---

## 3. 负责的设计模式解析

| 层次 | 模式 | 解决的真实问题 | 本仓库核心类与方法 | 与替代方案的权衡 |
| :--- | :--- | :--- | :--- | :--- |
| 框架 | **代理模式** | 不修改业务实现类代码即可透明增强 `@Monitored` 方法 | `JdkProxyFactory.wrapIfNecessary()` | 替代方案是在业务方法里手写日志与计时，会造成横切关注点污染。 |
| 框架 | **责任链模式** | 多种方法增强按固定顺序嵌套，并保证异常时完整收尾 | `MethodInterceptor`、`DefaultMethodInvocation.proceed()` | 替代方案是在 `InvocationHandler` 中把日志和计时硬编码写死，不利于增删拦截器与复用。 |
| 业务 | **策略模式** | 学生（14 天）与教师（30 天）借期规则不同 | `BorrowPolicy`、`BorrowPolicyRouter.resolve()` | 替代方案是在工作流中写 `if/switch`，每新增一种身份（如研究生、校友）都要修改工作流代码。 |
| 业务 | **观察者模式** | 借阅成功后需同时做通知和审计，但不能写死在借阅核心流程中 | `BorrowEventPublisher.publish()`、`BorrowNoticeListener`、`BorrowAuditListener` | 替代方案是在工作流直接调用通知类和审计类，会导致高耦合与单元测试困难。 |

---

## 4. 负责的测试用例与单独运行命令

| 用例 | 测试类与方法 | 验证的核心规则 |
| :--- | :--- | :--- |
| **T09** | `MiniSpringAopAndMetricsTest.t09_monitoredInterceptorChainOrderAndSingleTargetCall` | 拦截轨迹精确匹配且目标仅执行 1 次；非监控方法不触发拦截 |
| **T10** | `MiniSpringAopAndMetricsTest.t10_exceptionPropagationAndFinallyExecution` | 目标抛运行时异常时原样传播且两层 `finally` 均执行 |
| **T11** | `MiniSpringAopAndMetricsTest.t11_proxyInjectedAndConcreteClassLookupFails` | 代理经接口注入其他 Bean 仍生效；按具体实现类获取报 `BeanTypeMismatchException` |
| **E05** | `MiniSpringExceptionTest.e05_monitoredWithoutInterface` | 无接口类标注 `@Monitored` 抛明确 `BeanCreationException` |
| **T15** | `LibraryBusinessUnitTest.t15_policiesAndStateTransitions` | 学生 14 天、教师 30 天策略路由正确 |
| **T16** | `LibraryBusinessUnitTest.t16_observerEventDispatch` | 借阅成功两监听器各触发 1 次；失败均不触发 |

单独运行命令：
```powershell
mvn test -pl minispring-tests -Dtest=MiniSpringAopAndMetricsTest#t09*+t10*+t11*,MiniSpringExceptionTest#e05*,LibraryBusinessUnitTest#t15*+t16*
```

---

## 5. 答辩 5 分钟讲稿大纲与高频追问 Q&A

### 讲解顺序建议
1. **图 4 时序图走读（2 分钟）**：从 `LibraryOperations.borrowBook()` 入口讲起，一步步走完外层日志 -> 内层计时 -> 目标方法 -> 业务策略/状态/事件 -> 正常返回与异常 `finally` 回退。
2. **JDK 代理边界说明（1 分钟）**：说明为什么必须有接口、为什么按实现类获取会失败、为什么 `this.otherMethod()` 自调用不经代理。
3. **执行模型四条路径串讲（1 分钟）**：概括普通获取、依赖装配、AOP 业务协作、容器关闭四条运行时链路。
4. **业务策略 + 观察者（1 分钟）**：展示 `T16` 如何证明成功触发、失败零触发。

### 高频追问 Q&A
- **Q1：为什么每次代理方法调用都要 `new DefaultMethodInvocation(...)`，不能复用同一个对象吗？**
  - **答**：`DefaultMethodInvocation` 内部持有推进游标 `currentIndex` 以及当次调用的 `method` 和 `arguments`。若复用同一个对象，第二次调用时游标已经到达末尾，会导致拦截器完全跳过，甚至在嵌套调用时互相覆盖状态。
- **Q2：如果 `ServiceA` 内部调用自己的 `this.monitoredMethod()`，会走日志和计时拦截器吗？**
  - **答**：不会。因为 `this` 指向的是原始目标对象而非 JDK 代理对象，这与真实 Spring AOP 默认行为一致，也是本项目的已知限制之一。
- **Q3：为什么事件发布器做在 `demo-library` 业务模块里，而不是做进 `minispring-core`？**
  - **答**：遵循最小职责边界。借阅成功事件属于特定领域语义，放在业务模块内用同步观察者即可清晰解耦，避免让核心框架膨胀或承担非必要的框架级事件总线复杂度。

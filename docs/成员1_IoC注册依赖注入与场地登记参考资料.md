# 成员 1 参考资料：IoC 注册、构造器依赖注入与场地登记应用

> **定位**：负责 MiniSpring 的“元数据注册 + 反射实例化 + 构造器 DI + 循环依赖检测”核心主线，以及业务案例一 `demo-venue`（校园场地登记系统），对应**问题模型**与**图 3（Bean 创建与依赖注入时序图）**。

---

## 1. 负责的源码文件导航

### 1.1 框架层（`minispring-core`）
| 文件 | 核心职责 | 重点关注方法 |
| :--- | :--- | :--- |
| `core/annotation/Qualifier.java` | 构造器参数按名称限定注解 | `value()` |
| `core/bean/BeanDefinition.java` | 不可变 Bean 元数据（名称、类型、作用域） | 构造校验与 getter |
| `core/bean/BeanDefinitionRegistry.java` / `DefaultBeanDefinitionRegistry.java` | Bean 定义注册表，仅存元数据、绝不 `new` 对象 | `registerBeanDefinition`、`getBeanDefinition`、`findBeanNamesForType` |
| `core/factory/BeanInstantiator.java` | 通用反射对象创建器（工厂思想） | `instantiate`、`resolveArguments`、`validateConcreteClass` |
| `core/factory/DefaultBeanFactory.java` | 协调查找、递归解析依赖、循环依赖检测与栈复位 | `internalGetBean`、`createBean`、`buildCyclePath` |
| `core/exception/*` | 清晰异常体系（重复注册、缺失、歧义、循环依赖、类型不匹配） | `CircularDependencyException.getCyclePath()` |

### 1.2 业务层（`demo-venue`）
| 文件 | 核心职责 |
| :--- | :--- |
| `venue/VenueOperations.java` | 场地登记对外业务接口（供 JDK 代理暴露） |
| `venue/VenueService.java` | 业务实现：单构造器注入 `VenueStore` 与 `@Qualifier("emailNotice") NoticeSender`，`reserve()` 标注 `@Monitored` |
| `venue/VenueStore.java` | 内存记录存储（`"活动编号:场地名称"`） |
| `venue/NoticeSender.java` / `EmailNoticeSender.java` / `CampusNoticeSender.java` | 双通知渠道实现，验证多候选场景下 `@Qualifier` 的消歧作用 |
| `venue/VenueDemoApp.java` | 场地登记独立运行演示入口（覆盖 V01、V02） |

---

## 2. 核心机制与代码走读

### 2.1 为什么要把“发现/注册”与“创建/管理”分开？
- `ctx.register("venueStore", VenueStore.class, ScopeType.SINGLETON)` 发生在 `NEW` 状态，只向 `DefaultBeanDefinitionRegistry` 写入 `BeanDefinition`，**此时没有任何业务对象被创建**。
- 直到 `ctx.start()` 后第一次外部 `getBean(...)` 或作为其他 Bean 的构造参数被解析时，`DefaultBeanFactory.createBean()` 才真正按需创建对象。
- **扩展价值**：未来即使增加 `@Component` 自动目录扫描，也只需要新增一个 `ComponentScanner` 扫描 `.class` 文件并调用同一个 `BeanDefinitionRegistry.registerBeanDefinition(...)`，后面的创建、DI、生命周期和 AOP 完全复用，无需改动 `DefaultBeanFactory`。

### 2.2 构造器依赖注入与 `@Qualifier` 消歧规则
1. `BeanInstantiator.instantiate()` 先校验目标类必须是**具体类**（非接口、抽象类、枚举、注解、基本类型），且 `beanClass.getConstructors().length == 1`（恰好 1 个 `public` 构造器）。
2. 遍历构造器参数（拒绝基本类型参数，绝不注入 `null`）：
   - 若参数标注了 `@Qualifier("emailNotice")`：调用 `internalResolver.resolveByNameAndType("emailNotice", NoticeSender.class)`；先检查名称是否存在，再校验已注册类与参数类型兼容，最后校验对外实例（含代理）与参数类型兼容。
   - 若未标注 `@Qualifier`：调用 `internalResolver.resolveByType(paramType)`；`0` 个候选抛 `NoSuchBeanDefinitionException`，`> 1` 个候选抛 `NoUniqueBeanDefinitionException`。

### 2.3 循环依赖检测与失败复位（必讲重点）
- `DefaultBeanFactory` 维护 `Set<String> currentlyInCreation = new LinkedHashSet<>()`（使用 `LinkedHashSet` 保留进入顺序）。
- 进入 `createBean(def)` 时：
  1. 若 `currentlyInCreation.contains(beanName)`，立即调用 `buildCyclePath(beanName)` 截取出 `cycleA -> cycleB -> cycleA` 完整环路并抛出 `CircularDependencyException`。
  2. 否则将其加入集合，并在 `try { ... } finally { currentlyInCreation.remove(beanName); }` 中执行创建。
- **为什么 `finally` 极其关键**：无论创建因循环依赖、依赖缺失还是构造器异常而失败，`currentlyInCreation` 都会被彻底清理，且失败对象不会进入 `SingletonScope` 缓存，从而保证后续获取其他正常 Bean 不受污染。

---

## 3. 负责的设计模式解析

| 模式/思想 | 解决的真实问题 | 本仓库核心类与方法 | 替代方案与为什么不用 |
| :--- | :--- | :--- | :--- |
| **工厂思想** | 框架不知道未来会有哪些业务类，必须能统一创建任意注册的 Bean | `BeanInstantiator.instantiate(BeanDefinition, DependencyResolver)` | 如果用静态 `switch/new` 硬编码业务类，会导致 `minispring-core` 反向依赖业务模块，彻底破坏框架复用性。 |

---

## 4. 负责的测试用例与单独运行命令

| 用例 | 测试类与方法 | 验证的核心规则 |
| :--- | :--- | :--- |
| **T01** | `MiniSpringCoreTest.t01_registerAndLookupByNameAndType` | 显式注册后按名称与业务接口类型获取同一实例 |
| **T04** | `MiniSpringCoreTest.t04_constructorInjectionAndSingletonReuse` | `A(B)` 构造器自动注入并复用单例 `B` |
| **T05** | `MiniSpringCoreTest.t05_ambiguousCandidatesWithoutQualifier` | 同类型双候选无 `@Qualifier` 抛 `NoUniqueBeanDefinitionException` |
| **T06** | `MiniSpringCoreTest.t06_qualifierSelectionAndFailures` | `@Qualifier` 精确命中；名称不存在与类型不匹配均明确报错 |
| **T07** | `MiniSpringCoreTest.t07_circularDependencyDetectionAndReset` | `A->B->A` 报完整路径；复位后其他 Bean 正常创建且失败 Bean 未缓存 |
| **E01–E03** | `MiniSpringExceptionTest.e01 / e02 / e03` | 重复注册、缺失 Bean、多个 `public` 构造器明确抛异常 |
| **T14** | `MiniSpringIntegrationTest.t14_venueRegistrationIntegration` | 场地登记 V01/V02：回执、记录、仅邮件渠道收到通知、单例代理与 AOP 生效 |

单独运行命令（在仓库根目录执行）：
```powershell
mvn test -pl minispring-tests -Dtest=MiniSpringCoreTest,MiniSpringExceptionTest,MiniSpringIntegrationTest#t14_venueRegistrationIntegration
```

---

## 5. 答辩 5 分钟讲稿大纲与高频追问 Q&A

### 讲解顺序建议
1. **问题模型引入（1 分钟）**：对比传统手工 `new` 装配与 MiniSpring 的职责边界。
2. **图 3 时序图走读（2 分钟）**：以 `VenueService(VenueStore, @Qualifier("emailNotice") NoticeSender)` 为例，串联 `register -> start -> getBean -> 递归解析 -> 构造 -> @Init -> 代理 -> 缓存`。
3. **故障与边界展示（1 分钟）**：展示 `T07` 循环依赖路径与栈复位、`T05/T06` 消歧与失败。
4. **demo-venue 业务落地（1 分钟）**：说明 V01/V02 验收结果。

### 高频追问 Q&A
- **Q1：既然没有做 `@Component` 扫描，那 `ctx.register(...)` 和直接 `new` 有什么区别？**
  - **答**：`register` 只保存类元数据 `BeanDefinition`，不创建对象。对象的按需创建、依赖拓扑解析、循环依赖检测、单例复用、生命周期回调和 JDK 动态代理仍完全由容器接管。
- **Q2：如果某个构造参数对应的类没有调用 `register()` 注册，容器会自动帮它 `new` 吗？**
  - **答**：不会。未注册的类直接抛出 `NoSuchBeanDefinitionException`，容器严禁静默 `new` 未托管对象，也严禁注入 `null`。
- **Q3：如果 `A -> B -> A` 失败后，我再去 `getBean("greeter")` 会受影响吗？**
  - **答**：不会。`createBean` 用 `try/finally` 保证了 `currentlyInCreation` 在异常退出时逐层弹出，且失败对象不会写入 `SingletonScope` 缓存（`T07` 已断言验证）。
- **Q4：如果按具体类 `ctx.getBean(VenueService.class)` 获取场地服务会怎样？**
  - **答**：因为 `VenueService.reserve()` 标了 `@Monitored`，对外缓存的是 JDK 动态代理对象（实现了 `VenueOperations`，不是 `VenueService` 子类），所以会明确抛出 `BeanTypeMismatchException`，提示改用业务接口获取。

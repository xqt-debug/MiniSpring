# MiniSpring 综合大作业项目

一个功能有限、机制清晰的轻量级 Java IoC/AOP 框架（`minispring-core`），并通过校园场地登记（`demo-venue`）和简化图书借阅（`demo-library`）两个内存业务应用及完整 JUnit 5 自动化测试套件（`minispring-tests`）进行验证。

## 1. 环境要求

- **JDK**: JDK 21（实测版本：Oracle JDK `21.0.10 LTS`）
- **Maven**: Apache Maven 3.9+（实测版本：`3.9.13`）
- **测试框架**: JUnit 5 (`5.10.3`)
- **依赖约束**: `minispring-core` 不依赖 Spring、Guice 或任何业务模块

## 2. 项目模块结构

```text
minispring-project/
├── pom.xml                  # Maven 父工程（release=21, JUnit 5 BOM）
├── README.md                # 本说明文档
├── minispring-core/         # IoC 容器、生命周期、JDK 动态代理 AOP 与访问统计装饰器
├── demo-venue/              # 业务案例一：校园场地登记系统
├── demo-library/            # 业务案例二：简化图书借阅系统（含第三方短信适配）
└── minispring-tests/        # 独立框架单元测试、异常测试、业务单元测试及集成测试（共 23 项）
```

## 3. 构建与自动化测试

在项目根目录（`pom.xml` 所在目录）执行：

```bash
mvn clean verify
```

如需在多 JDK 环境下指定 JDK 21（Windows PowerShell 示例）：

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21.0.10"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
mvn clean verify
```

`mvn clean verify` 会自动编译全部 4 个子模块并执行 `minispring-tests` 中的全部 23 项 JUnit 5 测试：

- `MiniSpringCoreTest`（T01–T08）：注册查找、singleton/prototype、构造器 DI、`@Qualifier`、循环依赖检测与状态复位、`@Init`/`@Destroy` 逆序销毁与幂等 `close()`
- `MiniSpringAopAndMetricsTest`（T09–T13）：`@Monitored` 拦截器链顺序、异常原样传播与 `finally` 执行、代理注入与具体类获取失败、`MetricsBeanFactory` 外部统计与内部递归不重复计数
- `MiniSpringExceptionTest`（E01–E05）：重复注册、缺失 Bean、多 public 构造器、容器状态非法调用、无接口类标注 `@Monitored`
- `LibraryBusinessUnitTest`（T15–T17）：学生/教师借期策略、图书状态转换与拒绝不变式、借阅成功事件观察者、`SmsNoticeAdapter` 适配 `LegacySmsClient` 成功与失败映射
- `MiniSpringIntegrationTest`（T14、T18）：场地登记与图书借阅（含短信适配器）在真实 `MiniApplicationContext` 中的端到端集成验证

## 4. 运行业务演示程序

在执行 `mvn clean verify` 或 `mvn test-compile` 编译完成后，可直接运行两个业务演示入口：

### 4.1 场地登记系统演示（demo-venue）

Windows（PowerShell / CMD）：

```powershell
java "-Dfile.encoding=UTF-8" -cp "minispring-core/target/classes;demo-venue/target/classes" edu.whu.minispring.venue.VenueDemoApp
```

Linux / macOS：

```bash
java -Dfile.encoding=UTF-8 -cp "minispring-core/target/classes:demo-venue/target/classes" edu.whu.minispring.venue.VenueDemoApp
```

### 4.2 图书借阅系统演示（demo-library）

Windows（PowerShell / CMD）：

```powershell
java "-Dfile.encoding=UTF-8" -cp "minispring-core/target/classes;demo-library/target/classes" edu.whu.minispring.library.LibraryDemoApp
```

Linux / macOS：

```bash
java -Dfile.encoding=UTF-8 -cp "minispring-core/target/classes:demo-library/target/classes" edu.whu.minispring.library.LibraryDemoApp
```

## 5. 已知限制与设计边界

1. **显式注册模式**：基础交付采用 `ctx.register(name, Class, ScopeType)` 显式注册，未实现 `@Component` 自动包扫描与 JAR 扫描。
2. **单构造器注入**：每个 Bean 必须为具体类且恰好有一个 `public` 构造器；不支持字段注入、Setter 注入、集合注入、基本类型参数或可选依赖。
3. **单线程容器**：容器设计与 `MetricsBeanFactory` 仅保证单线程语义正确性，未做并发锁或多线程统计同步。
4. **仅接口 JDK 动态代理**：`@Monitored` 仅支持实现了至少一个接口的类；不支持类代理（CGLIB）、目标对象内部 `this.method()` 自调用拦截、事务管理或自定义切点表达式。
5. **简化生命周期与内存业务**：不支持 `BeanPostProcessor` 体系；`prototype` Bean 不由容器自动执行 `@Destroy`；两个业务应用全部基于内存存储，不包含前端、数据库、HTTP API 或真实邮件/短信网关。

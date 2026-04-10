# Flow 启动调试日志实施计划

> **对于执行型智能体：** 必选子技能： 使用 superpowers:subagent-driven-development（推荐）或 superpowers:executing-plans 按任务逐步执行本计划。 步骤使用 (`- [ ]`) 语法跟踪.

**目标：** 在应用重启时输出可观测的 Flow 启动日志，明确数据库扫描、运行时注册和启动是否成功。

**架构：** 在启动加载器输出“发现并准备启动”的日志，在运行时注册器输出“已注册并已调用 start”的日志，并通过 Logback 为这两个类开启 DEBUG 级别，保证控制台和滚动文件都能看到启动细节。

**技术栈：** Spring Boot 4, Spring Integration DSL, Logback, JUnit 5, AssertJ

---

## 文件结构

- 新增：`src/test/java/io/github/hsn/turboduck/flow/bootstrap/PublishedFlowStartupLoaderTests.java`
- 修改：`src/test/java/io/github/hsn/turboduck/flow/runtime/IntegrationFlowManagedFlowRegistryTests.java`
- 修改：`src/test/java/io/github/hsn/turboduck/flow/runtime/FlowMessageLoggingTests.java`
- 修改：`src/main/java/io/github/hsn/turboduck/flow/bootstrap/PublishedFlowStartupLoader.java`
- 修改：`src/main/java/io/github/hsn/turboduck/flow/runtime/IntegrationFlowManagedFlowRegistry.java`
- 修改：`src/main/resources/logback.xml`

### 任务 1：先用测试约束启动日志行为

**文件：**
- 新增：`src/test/java/io/github/hsn/turboduck/flow/bootstrap/PublishedFlowStartupLoaderTests.java`
- 修改：`src/test/java/io/github/hsn/turboduck/flow/runtime/IntegrationFlowManagedFlowRegistryTests.java`
- 修改：`src/test/java/io/github/hsn/turboduck/flow/runtime/FlowMessageLoggingTests.java`

- [ ] **步骤 1：编写失败测试，约束启动加载器日志**

- [ ] **步骤 2：运行 `PublishedFlowStartupLoaderTests`，确认当前失败**

- [ ] **步骤 3：扩展 `IntegrationFlowManagedFlowRegistryTests`，约束注册后会输出启动日志**

- [ ] **步骤 4：运行 `IntegrationFlowManagedFlowRegistryTests`，确认当前失败**

- [ ] **步骤 5：扩展 `FlowMessageLoggingTests`，约束两个启动类开启 DEBUG**

### 任务 2：最小化补齐生产日志与配置

**文件：**
- 修改：`src/main/java/io/github/hsn/turboduck/flow/bootstrap/PublishedFlowStartupLoader.java`
- 修改：`src/main/java/io/github/hsn/turboduck/flow/runtime/IntegrationFlowManagedFlowRegistry.java`
- 修改：`src/main/resources/logback.xml`

- [ ] **步骤 1：在启动加载器补充扫描数量、准备启动、启动完成日志**

- [ ] **步骤 2：在运行时注册器补充注册与启动结果日志**

- [ ] **步骤 3：在 `logback.xml` 为上述两个类开启 DEBUG，沿用控制台和文件输出**

- [ ] **步骤 4：运行相关测试并确认全部通过**

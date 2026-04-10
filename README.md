# TurboDuck

TurboDuck 是一个可配置的 Spring Integration Flow 运行时平台，用于管理消息驱动的集成流程。它提供结构化的流程治理能力（草稿、发布、版本管理、回滚），支持 AMQP（RabbitMQ）消息源和基于 Groovy 的脚本节点。

核心能力：
- **流程生命周期管理**：草稿 → 发布 → 版本 → 运行时（启动/停止/回滚）
- **YAML 声明式配置**：通过 YAML 定义流程，无需编写代码
- **AMQP 协议支持**：从 RabbitMQ 队列消费消息，支持并发和确认模式配置
- **脚本化节点**：使用内联 Groovy 脚本实现过滤、转换、路由
- **版本控制**：不可变的版本快照，支持校验和验证和回滚

---

## 技术栈

| 组件 | 技术 |
|------|------|
| 框架 | Spring Boot 4.0.5 |
| 语言 | Java 25 |
| 集成运行时 | Spring Integration + IntegrationFlowContext |
| 消息 | Spring AMQP (RabbitMQ) |
| 持久化 | MyBatis Plus 3.5.16 + MySQL 8.4 |
| 数据库迁移 | Flyway |
| 脚本引擎 | Groovy |
| 构建工具 | Maven |
| 开发环境 | Docker Compose |

---

## 项目结构

```
src/main/java/io/github/hsn/turboduck/
└── flow/
    ├── api/                 # REST API 接口层
    ├── application/         # 应用服务（发布、生命周期管理）
    ├── bootstrap/           # 启动加载器（自动启动已发布流程）
    ├── definition/          # 领域模型（FlowDocument、节点定义）
    ├── importing/            # YAML 导入服务
    ├── persistence/         # MyBatis Plus 实体、Mapper、枚举
    └── runtime/             # IntegrationFlow 编译、注册、协议支持
```

### 核心模块

| 模块 | 路径 | 职责 |
|------|------|------|
| `api` | `flow/api/` | REST 接口：导入、发布、启动、停止、回滚 |
| `application` | `flow/application/` | FlowPublishService、FlowLifecycleService |
| `bootstrap` | `flow/bootstrap/` | PublishedFlowStartupLoader — 启动时自动加载流程 |
| `definition` | `flow/definition/` | FlowDocument、NodeDefinition、SourceDefinition、FlowNodeTypes |
| `importing` | `flow/importing/` | FlowImportService、YamlFlowImportReader |
| `persistence` | `flow/persistence/` | 实体、Mapper、枚举（RuntimeState、VersionState 等） |
| `runtime` | `flow/runtime/` | PublishedFlowCompiler、ManagedFlowRegistry、SourceRuntimeFactory |

---

## 快速开始

### 前置要求

- Java 25
- Maven 3.9+
- Docker 和 Docker Compose

### 启动服务

```bash
# 启动 MySQL 和 RabbitMQ
docker compose up -d

# 运行应用
mvn spring-boot:run
```

应用启动后运行在 `http://localhost:8080`。启动时，所有已发布的流程会自动加载运行。

### 验证运行

查看日志确认流程启动成功：

```bash
tail -f logs/turboduck.log
```

应看到类似日志：

```
INFO  --- [pool-2-thread-1] .b.PublishedFlowStartupLoader : Starting published flow: my-flow
INFO  --- [pool-2-thread-1] .r.IntegrationFlowManagedFlowRegistry : Flow my-flow started successfully
```

---

## 核心概念

### 流程生命周期

```
YAML 导入 → FlowDraft（可编辑）
                   ↓
             FlowVersion（不可变，带校验和）
                   ↓
             IntegrationFlow（Spring Integration 运行时）
                   ↓
             Runtime（启动 / 停止 / 回滚）
```

| 阶段 | 说明 |
|------|------|
| **Draft** | 可编辑的草稿，从 YAML 导入，可随时修改 |
| **Version** | 发布后的不可变快照，包含校验和用于完整性验证 |
| **Runtime** | 已注册到 Spring Integration 上下文的活动 IntegrationFlow 实例 |

### 节点类型

流程中的节点按顺序处理消息：

| 类型 | 用途 | 脚本支持 | 说明 |
|------|------|---------|------|
| `filter` | 消息过滤 | 是 | 返回 boolean — `true` 放行，`false` 丢弃 |
| `transform` | 消息转换 | 是 | 返回转换后的 payload |
| `router` | 基于内容的路由 | 是 | 返回路由 key（未来：路由到特定通道） |
| `handler` | Bean 处理 | 否 | 委托给命名的 Spring Bean |

所有脚本节点使用 **内联 Groovy** 通过 `GroovyShell` 执行。脚本可访问：
- `payload` — 消息载荷
- `headers` — 消息头 Map
- `beans` — Spring Bean 注册表（用于 `handler` 的 Bean 查找）

### 协议支持

目前支持：**AMQP**（RabbitMQ）

`SourceRuntimeFactory` 接口支持扩展新协议（如 HTTP、Kafka 等）。

### YAML 格式

```yaml
code: my-flow              # 流程唯一标识（必填）
name: 我的第一个流程        # 显示名称（可选）
source:
  type: amqp               # 协议类型（必填）
  connection:
    host: localhost        # RabbitMQ 主机
    port: 5672             # RabbitMQ 端口
    vhost: /               # 虚拟主机
    username: guest        # 认证信息
    password: guest
  consume:
    queue: test-queue      # 消费的队列
    concurrency: 1         # 消费者线程数
    acknowledgeMode: AUTO   # 确认模式：AUTO / MANUAL / NONE
nodes:
  - type: filter
    script: |
      payload.toString().contains('valid')
  - type: transform
    script: |
      payload.toUpperCase()
  - type: handler
    bean: myService        # 必须是 Spring 容器中的 Bean
error:
  strategy: log            # 错误处理策略：log / deadLetter / stop
```

### API 调用示例

```bash
# 导入 YAML 为草稿
curl -X POST http://localhost:8080/api/flows/import \
  -H "Content-Type: application/x-yaml" \
  -d @my-flow.yaml

# 发布草稿（创建版本，启动运行时）
curl -X POST http://localhost:8080/api/flows/my-flow/publish

# 停止运行时
curl -X POST http://localhost:8080/api/flows/my-flow/stop

# 启动运行时
curl -X POST http://localhost:8080/api/flows/my-flow/start

# 回滚到指定版本
curl -X POST http://localhost:8080/api/flows/my-flow/rollback/{version}
```

---

## 开发指南

### 数据访问规范

数据访问优先使用 **Repository**（在 `flow/persistence/repository/`），而非直接使用 Mapper。

### 新增节点类型

1. **在 `FlowNodeTypes.java` 中定义类型常量**

2. **在 `PublishedFlowCompiler.java` 中添加编译逻辑**：
   ```java
   case NEW_TYPE -> flow.newType(genericTransformer(myNewNodeProcessor()));
   ```

3. **如需脚本支持**，扩展 `GroovyNodeScriptEvaluator.java` 处理新节点类型的脚本求值

### 新增协议支持

1. **在 `flow/runtime/protocol/` 下创建 SourceRuntimeFactory 实现**：
   ```java
   @Component
   public class MyProtocolSourceRuntimeFactory implements SourceRuntimeFactory {
       @Override
       public SourceRuntime createSourceRuntime(SourceDefinition source) {
           // 构建并返回协议的入站适配器
       }
   }
   ```

2. **将工厂注册到 Spring 组件扫描中**

3. **在 `PublishedFlowCompiler.compileSource()` 中添加协议路由**

### 调试方法

- **日志**：滚动日志位于 `logs/turboduck.log`，配置见 `src/main/resources/logback.xml`
- **日志级别**：Flow 相关类默认为 DEBUG 级别，可在 `logback.xml` 中调整
- **RabbitMQ 管理界面**：http://localhost:15672（guest/guest）
- **MySQL**：连接 `localhost:3306`，数据库名 `turboduck`

---

## 测试

```bash
# 运行所有测试
mvn test

# 运行指定测试类
mvn test -Dtest=PublishedFlowCompilerTests
```

测试使用 H2 内存数据库（test scope），无需外部依赖。

核心测试类：
- `PublishedFlowCompilerTests` — 流程编译逻辑
- `FlowMessageLoggingTests` — 消息日志行为
- `IntegrationFlowManagedFlowRegistryTests` — 注册操作

---

## 数据库

数据库 schema 由 **Flyway** 管理，迁移脚本位于 `src/main/resources/db/migration/`。

| 表名 | 用途 |
|------|------|
| `flow_definition` | 流程标识，当前发布版本指针 |
| `flow_draft` | 最新可编辑草稿（JSON 列） |
| `flow_version` | 不可变的发布版本快照，带校验和 |
| `flow_runtime_record` | 运行时状态、注册 ID、最近操作 |

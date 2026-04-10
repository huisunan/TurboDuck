## 构建与测试命令

```bash
# 启动 MySQL 和 RabbitMQ
docker compose up -d

# 运行应用
mvn spring-boot:run

# 运行所有测试（使用 H2 内存数据库，无需外部依赖）
mvn test

# 运行单个测试类
mvn test -Dtest=PublishedFlowCompilerTests
```

## 架构概览

TurboDuck 是一个可配置的 Spring Integration Flow 运行时平台，用于管理消息驱动的集成流程。

### 核心流程：YAML → 草稿 → 版本 → 运行时

```
YAML 导入 → FlowDraft（可编辑）
                    ↓
              FlowVersion（不可变快照，含校验和）
                    ↓
              IntegrationFlow（Spring Integration 运行时）
                    ↓
              Runtime（启动 / 停止 / 回滚）
```

### 核心组件

| 层级 | 组件 | 职责 |
|------|------|------|
| API | `FlowController` | REST 接口：导入、发布、启动、停止、回滚 |
| 应用层 | `FlowPublishService` | 将草稿发布为不可变版本，触发运行时注册 |
| 应用层 | `FlowLifecycleService` | 启动/停止/回滚运行时操作 |
| 启动层 | `PublishedFlowStartupLoader` | 应用启动时自动加载所有已发布流程 |
| 运行时 | `PublishedFlowCompiler` | 将 `FlowDocument` 编译为 Spring Integration `IntegrationFlow` |
| 运行时 | `IntegrationFlowManagedFlowRegistry` | 通过 `IntegrationFlowContext` 实现 `ManagedFlowRegistry` 接口 |
| 定义层 | `FlowDocument` | 领域模型：code, name, source, nodes[], error |
| 持久层 | `FlowDefinitionEntity`, `FlowVersionEntity`, `FlowDraftEntity`, `FlowRuntimeRecordEntity` | MyBatis Plus 实体 |

### 数据模型

- **flow_definition**：流程标识 + 当前发布版本指针
- **flow_draft**：最新可编辑草稿（JSON 列）
- **flow_version**：不可变的发布版本快照，带校验和
- **flow_runtime_record**：运行时状态跟踪

### 脚本执行

所有脚本节点使用 `GroovyShell` 内联执行 Groovy 脚本。可用绑定：
- `payload` — 消息载荷
- `headers` — 消息头 Map
- `beans` — Spring Bean 注册表（用于 handler 节点）

### 协议扩展模式

新增协议（如 Kafka、HTTP）：

1. 在 `flow/runtime/protocol/` 下实现 `SourceRuntimeFactory`
2. 注册为 Spring 组件
3. 在 `PublishedFlowCompiler.compileSource()` 中添加协议路由

### 节点类型扩展模式

1. 在 `FlowNodeTypes` 中添加类型常量
2. 在 `PublishedFlowCompiler.compile()` 中添加编译分支
3. 如需脚本支持，扩展 `GroovyNodeScriptEvaluator`

## 日志

- 滚动日志：`logs/turboduck.log`
- Flow 相关类默认 DEBUG 级别
- RabbitMQ 管理界面：http://localhost:15672（guest/guest）

## 数据库

Schema 由 Flyway 管理，迁移脚本位于 `src/main/resources/db/migration/`。测试使用 H2 内存数据库。

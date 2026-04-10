# 可配置 Spring Integration 设计说明

日期：2026-04-06

## 目标

构建一个可配置的 Spring Integration 后端运行时。第一版需要支持多 Flow 管理、草稿与发布版本、运行时启动/停止/发布/回滚/热更新，并且暂时不引入前端管理台。

## 背景

当前项目已经证明了一件事：应用启动时可以加载一段 Groovy DSL，并动态注册一条 `IntegrationFlow`。但它仍然只是一个 demo：

- 只支持单条 Flow
- 更偏向启动期注册，而不是运行时治理
- 连接信息直接写在脚本里
- 平台本身并不理解 Flow 的结构
- 没有草稿、发布、回滚、多 Flow 生命周期管理

这次设计的目标，是把项目从“脚本 demo”收敛成“受管控的 Flow Runtime”。

## 范围

### 一期包含

- 只做后端能力
- 支持多条 Flow 定义
- 数据库作为运行态事实来源
- 支持从本地文件导入到数据库草稿或版本
- 草稿与已发布版本生命周期
- 基于 `IntegrationFlowContext` 的运行时注册
- 启动、停止、校验、发布、回滚
- 对主要节点类型的结构化建模
- 节点级 Groovy 脚本扩展
- REST API 与对应的内部服务层
- 按 Flow 类型选择运行时切换策略

### 一期不包含

- 前端管理台
- 可视化编排器
- 复杂权限模型
- 多实例分布式协同发布
- 独立密钥管理系统
- 完整低代码编排平台

## 开发环境与依赖服务

### 开发期依赖

本地开发期统一使用 Spring Boot Docker Compose dev services 管理依赖容器。

一期提供两个本地依赖服务：

- `mysql`
- `rabbitmq`

其中：

- `mysql` 作为应用默认数据源，应用启动时应自动感知并连接。
- `rabbitmq` 只作为本地可选依赖服务，方便验证 AMQP Flow，但不是应用默认自动连接目标。

### 数据库切换策略

当前运行期数据库从 H2 切换为 MySQL。

约束如下：

- 应用主配置默认连接 MySQL
- Flyway 迁移脚本以 MySQL 为目标方言
- `pom.xml` 中 `mysql-connector-j` 作为运行期数据库驱动
- `h2` 只保留 `test` scope，用于测试阶段的轻量数据源

### 测试期策略

为了保证测试执行不依赖本地容器环境，测试阶段不连接 Docker Compose 提供的 MySQL。

一期测试策略如下：

- `src/main/resources/application.yaml` 面向运行期 MySQL
- `src/test/resources/application.yaml` 覆盖为 H2 MySQL 模式
- `./mvnw test` 不依赖本地容器即可执行

这样可以同时满足：

- 本地运行期尽量贴近真实环境
- 测试保持快速、稳定、无容器依赖

### RabbitMQ 连接策略

RabbitMQ 容器会放入 `compose.yaml`，用于本地开发期统一拉起，但不作为应用主配置中的默认连接目标。

平台约束如下：

- 不在应用主配置中写死默认 AMQP 服务器地址
- 不在启动期自动建立 RabbitMQ 业务连接
- 只有当 Flow 被编译并运行，且 `source.config.connection` 显式提供了连接信息时，运行时才按定义中的主机、端口、账号和密码建立连接

这意味着 Docker Compose 中的 `rabbitmq` 更像开发机上的可用服务，而不是平台的隐式全局依赖。

## 架构

系统拆分为五层。

### 1. 定义层

负责平台自己的数据模型。平台持久化的是“平台定义”，不是完整的 `IntegrationFlow` 对象。

核心对象：

- `FlowDefinition`：一条逻辑 Flow 的稳定身份
- `FlowVersion`：某个已冻结版本的不可变快照
- `FlowDraft`：发布前可编辑的工作副本

### 2. 运行时层

负责把已发布版本编译为真正的 Spring `IntegrationFlow`，通过 `IntegrationFlowContext` 注册，并维护运行时状态变化。

职责包括：

- 根据结构化定义构建运行时 Flow
- 注册和卸载运行时实例
- 跟踪运行状态
- 执行启动、停止、发布、回滚动作

### 3. 协议扩展层

通过轻量级注册扩展支持不同入口协议。这里不是重量级插件平台，而是平台内部的扩展点，用于协议配置解析、校验和入口适配器创建。

一期示例：

- `amqp`
- `http-inbound`

### 4. 校验与发布层

负责草稿校验、脚本编译检查、Bean 引用检查，以及发布和回滚流程控制。

### 5. 管理接口层

通过 REST API 暴露能力，并保留对应的应用服务层。后续无论是启动导入任务还是管理台，都复用同一套服务逻辑。

## 数据模型

### FlowDefinition

表示一条 Flow 的稳定身份与当前生命周期指针。

建议字段：

- `id`
- `code`
- `name`
- `description`
- `sourceType`
- `status`
- `runtimeState`
- `currentPublishedVersionId`
- `createdAt`
- `updatedAt`

说明：

- Java 时间类型一期统一使用 `java.util.Date` 承接。

### FlowVersion

表示一个可发布、可运行、可回滚的不可变版本快照。

建议字段：

- `id`
- `flowDefinitionId`
- `version`
- `state`
- `definitionJson`
- `checksum`
- `createdAt`
- `publishedAt`

说明：

- `definitionJson` 保存完整结构化定义，其中包含节点内联的 Groovy 脚本文本；落地到 MySQL 时建议使用原生 `json` 列类型。
- 运行时只消费不可变的版本快照。
- 一期暂不引入账户体系，因此不保存 `createdBy` 一类字段。
- Java 时间类型一期统一使用 `java.util.Date` 承接。

### FlowDraft

表示发布前可编辑的工作副本。

建议字段：

- `id`
- `flowDefinitionId`
- `definitionJson`
- `checksum`
- `updatedAt`

说明：

- 保存草稿不会影响当前运行版本。
- 发布时，草稿会被冻结成一个新的 `FlowVersion`。
- 落地到 MySQL 时，`definitionJson` 建议使用原生 `json` 列类型。
- 一期暂不引入账户体系，因此不保存 `updatedBy` 一类字段。
- Java 时间类型一期统一使用 `java.util.Date` 承接。

### FlowRuntimeRecord

记录运行态注册信息和运维历史。

建议字段：

- `id`
- `flowDefinitionId`
- `activeVersionId`
- `registrationId`
- `runtimeState`
- `lastOperation`
- `lastError`
- `startedAt`
- `updatedAt`

说明：

- Java 时间类型一期统一使用 `java.util.Date` 承接。

## Flow 定义格式

平台负责理解 Flow 的主体结构；Groovy 只用于节点内部那些不适合用纯配置表达的逻辑。

### 支持的节点模型

一期支持以下主节点类型：

- `source`
- `filter`
- `transform`
- `router`
- `handler`

平台需要理解节点顺序、节点类型、节点配置以及拓扑关系。

### 脚本模型

运行态模型里不再存在外部脚本引用。

- 脚本文本直接内联在 Flow 定义快照中
- 脚本与 Flow 其他结构一起进入草稿或版本
- 脚本只属于节点本地逻辑
- 脚本不能定义整条 `integrationFlow`

推荐形态如下：

```yaml
code: order-sync
name: Order Sync
source:
  type: amqp
  config:
    connection:
      host: 10.0.0.12
      port: 5672
      virtualHost: /
      username: app_user
      password: plain-text-password
    consume:
      queue: order.created
      concurrency: 4
      acknowledgeMode: auto
nodes:
  - id: filter-valid
    type: filter
    script:
      language: groovy
      content: |
        payload != null && payload.status == 'NEW'

  - id: transform-order
    type: transform
    script:
      language: groovy
      content: |
        return [
          orderId: payload.id,
          region: payload.region
        ]

  - id: route-by-region
    type: router
    script:
      language: groovy
      content: |
        return payload.region

  - id: persist-cn
    type: handler
    config:
      beanName: cnOrderHandler

error:
  channel: order-sync.error
  policy: stop_on_fatal
```

### 脚本约束

- 脚本只允许实现节点内逻辑
- 脚本不允许直接声明整条 Flow，也不允许自行注册 adapter
- 脚本执行上下文要受控且最小化，例如只暴露 `payload`、`headers` 和少量辅助 Bean

## 运行时生命周期

### 草稿与发布模型

- 草稿可编辑，但不参与运行
- 已发布版本是不可变的
- 运行时永远只指向一个已发布版本
- 回滚永远回到历史已发布版本，不回到草稿

### 运行时状态

- `STOPPED`
- `STARTING`
- `RUNNING`
- `STOPPING`
- `FAILED`

### 版本状态

- `PUBLISHED`
- `ROLLED_BACK`
- `ARCHIVED`

草稿状态和校验状态属于 `FlowDraft`，不属于不可变的已发布版本。

### 发布流程

1. 更新草稿定义
2. 校验结构、协议配置、脚本和 Bean 引用
3. 将草稿冻结为新的已发布版本
4. 按 Flow 类型执行运行时切换
5. 记录运行结果和操作历史

### 切换策略

切换策略取决于入口类型。

- 消费型 Flow，例如 `amqp`：默认“停旧再启新”
- 请求入口型 Flow，例如 `http-inbound`：允许“先注册新版本，再切换映射，最后卸载旧版本”

如果新版本启动失败，运行态必须保持在旧版本，或者自动回退到旧版本。

## 校验

校验分成四层。

### 1. 结构校验

- 必填字段
- 合法节点类型
- 合法节点顺序或拓扑
- 合法脚本位置

### 2. 协议校验

以 AMQP 为例：

- host 和 port 必须存在
- 认证字段必须完整
- queue 或 exchange 绑定字段必须合法
- concurrency 必须在允许范围内

### 3. 脚本校验

- Groovy 语法检查
- 按节点类型检查脚本返回契约

### 4. 运行依赖校验

- `beanName` 对应的 Bean 必须存在
- 所需协议运行时组件必须可用

## API 范围

一期至少暴露以下 REST 接口：

- `POST /api/flows/import`
- `GET /api/flows`
- `GET /api/flows/{code}`
- `PUT /api/flows/{code}/draft`
- `POST /api/flows/{code}/validate`
- `POST /api/flows/{code}/publish`
- `POST /api/flows/{code}/start`
- `POST /api/flows/{code}/stop`
- `POST /api/flows/{code}/rollback`
- `GET /api/flows/{code}/versions`

REST 层应委托给共享的应用服务层，这样启动导入任务和未来的管理工具可以复用同一套核心逻辑。

## 导入策略

运行态事实来源是数据库，但仍然保留文件导入能力。

- 本地 YAML 定义可以导入为草稿或新版本
- 文件是变更来源，不是运行时事实来源

## 安全与阶段性简化

一期允许在 Flow 定义中保存明文密码。

约束：

- 明文密码不能通过 API 回显
- 明文密码不能写入日志或校验错误信息
- 配置模型需要为后续切换到密钥引用预留兼容空间

## 一期推荐方向

采用“结构化主干 + 节点内 Groovy 扩展”的方案。

这样做的结果是：

- 平台能理解并治理主要结构
- 仍保留 Spring Integration 的表达能力
- 项目不会退化成通用脚本托管器
- 也不会一开始就膨胀成低代码编排平台

最终产物应当是一个“受管控的 Spring Integration Flow Runtime”：
它支持版本、生命周期、导入、发布与回滚，同时通过受控脚本扩展处理复杂节点逻辑。

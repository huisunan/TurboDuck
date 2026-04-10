# FlowController 响应包装设计说明

日期：2026-04-07

## 目标

为项目引入统一的 REST 响应包装 `R<T>`，并首先应用到 `FlowController`。同时增加全局异常兜底处理，保证未捕获异常也输出统一结构，便于前端按单一协议解析响应。

## 背景

当前 `FlowController` 的响应结构不统一：

- `import` 返回 `ImportResponse`
- `publish` 返回 `PublishResponse`
- `start`、`stop`、`rollback` 返回空响应
- 未捕获异常会落回 Spring 默认错误结构

这会导致调用方需要同时兼容多种成功和失败返回格式，增加接口接入成本。

## 设计目标

- 引入项目级通用响应模型 `R<T>`
- `FlowController` 所有接口都使用 `R<T>` 返回
- 未捕获异常通过 `@RestControllerAdvice` 统一转换为 `R<Void>`
- 先提供最小可用的错误语义，不在本次范围内引入完整业务错误码体系

## 范围

### 本次包含

- 新增 `R<T>` 基础响应类
- 修改 `FlowController` 返回类型
- 新增全局 `RestControllerAdvice`
- 为控制器层补充和更新测试

### 本次不包含

- 业务异常基类设计
- 错误码枚举或分层错误码规范
- 其他 controller 的批量改造
- 自定义 HTTP 状态码策略

## 响应协议

新增统一响应模型：

- 类名：`R`
- 字段：`code`、`msg`、`data`
- `data` 为泛型 `T`

### 成功响应

成功时统一返回：

- `code = 0`
- `msg = "success"`
- `data = 实际业务数据`

对于没有业务数据的接口，返回 `R<Void>`，其中：

- `code = 0`
- `msg = "success"`
- `data = null`

### 失败响应

未捕获异常统一返回 `R<Void>`，其中：

- `code = 500`
- `msg = 异常消息`
- `data = null`

当异常消息为空时，回退为固定文案：

- `msg = "internal server error"`

## 控制器改造方案

`FlowController` 按以下方式统一响应：

- `POST /api/flows/import` 返回 `R<ImportResponse>`
- `POST /api/flows/{code}/publish` 返回 `R<PublishResponse>`
- `POST /api/flows/{code}/start` 返回 `R<Void>`
- `POST /api/flows/{code}/stop` 返回 `R<Void>`
- `POST /api/flows/{code}/rollback/{version}` 返回 `R<Void>`

控制器层只负责包装成功响应，不在此处处理异常分支。异常统一交给全局 advice 处理，避免每个接口重复写 `try/catch`。

## 异常处理方案

新增全局异常处理类，使用：

- `@RestControllerAdvice`
- `@ExceptionHandler(Exception.class)`

用途：

- 捕获未在上层处理的异常
- 返回统一结构的 `R<Void>`

本次先实现一个兜底处理器，不提前引入多层异常映射。这样改动面小，且为后续扩展业务异常保留空间。

## HTTP 语义

本次失败响应保持 `200 OK`，通过响应体中的 `code` 表达失败语义。

选择这个策略的原因：

- 与“前端只解析一种响应结构”的目标一致
- 改动最小，不需要同时调整调用方对 HTTP 状态和业务状态的双重处理

已知代价：

- 不符合严格 REST 风格
- 如果未来需要更细的网关或监控语义，可能需要逐步演进到业务码加 HTTP 状态码并存

本次以统一返回结构为优先。

## 测试设计

控制器测试覆盖以下场景：

### 成功响应包装

- `publish` 返回 `R<PublishResponse>`
- `import` 返回 `R<ImportResponse>`
- 校验字段：
  - `code = 0`
  - `msg = "success"`
  - `data` 下包含原有业务字段

### 空数据响应包装

- `start`
- `stop`
- `rollback`

校验字段：

- `code = 0`
- `msg = "success"`
- `data = null`

### 未捕获异常兜底

- 模拟控制器调用过程中抛出 `Exception`
- 校验返回：
  - `code = 500`
  - `msg = 异常消息`
  - `data = null`

## 实现边界

本次工作仅修改 API 层契约，不改变 service、领域对象和持久化模型。`R<T>` 作为后续其他 controller 可复用的基础设施引入，但本次只在 `FlowController` 上完成落地验证。

## 后续演进方向

如果后续需要进一步增强，可以在当前设计基础上继续扩展：

- 增加业务异常类型到业务码的映射
- 为常见参数校验异常增加单独处理器
- 评估是否将失败时的 HTTP 状态调整为 4xx/5xx
- 逐步将其他 controller 收敛到同一响应模型

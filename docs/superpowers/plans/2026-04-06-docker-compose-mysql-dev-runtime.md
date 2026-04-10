# Docker Compose MySQL 开发环境 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将应用默认运行环境切换到 Spring Boot Docker Compose 管理的 MySQL，保留 RabbitMQ 容器作为本地可选依赖，并让测试继续使用 H2 轻量运行。

**Architecture:** 运行期通过 `spring-boot-docker-compose` 自动发现根目录 `compose.yaml`，只为 `mysql` 建立默认服务连接；`rabbitmq` 在 `compose.yaml` 中提供本地可用容器，但通过 Spring Boot ignore label 阻止默认服务连接注入。主配置切到 MySQL，测试配置通过 `src/test/resources/application.yaml` 覆盖回 H2 MySQL 模式，保证 `./mvnw test` 不依赖容器。

**Tech Stack:** Spring Boot 4.0.5, Spring Boot Docker Compose, MySQL 8.4, RabbitMQ 4 Management, Flyway, MyBatis-Plus, H2(test scope), JUnit 5

---

## 文件结构

- 修改：`pom.xml`
- 新增：`compose.yaml`
- 修改：`src/main/resources/application.yaml`
- 新增：`src/test/resources/application.yaml`
- 修改：`src/test/java/io/github/hsn/turboduck/TurboDuckApplicationTests.java`

### 任务 1：接入 Docker Compose 开发期依赖与容器定义

**文件：**
- 修改：`pom.xml`
- 新增：`compose.yaml`

- [ ] **步骤 1：先补运行期依赖声明**

```xml
<!-- pom.xml -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-docker-compose</artifactId>
    <optional>true</optional>
</dependency>
<dependency>
    <groupId>com.mysql</groupId>
    <artifactId>mysql-connector-j</artifactId>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>
    <scope>test</scope>
</dependency>
```

说明：

- `spring-boot-docker-compose` 只用于开发期，因此使用 `optional=true`。
- `mysql-connector-j` 替代运行期 `h2`。
- `h2` 降为 `test` scope，只服务测试。

- [ ] **步骤 2：新增根目录 `compose.yaml`**

```yaml
services:
  mysql:
    image: mysql:8.4
    environment:
      MYSQL_DATABASE: turboduck
      MYSQL_USER: turboduck
      MYSQL_PASSWORD: turboduck
      MYSQL_ROOT_PASSWORD: root
    ports:
      - "3306"
    healthcheck:
      test: ["CMD", "mysqladmin", "ping", "-h", "127.0.0.1", "-uroot", "-proot"]
      interval: 5s
      timeout: 5s
      retries: 20
      start_period: 10s

  rabbitmq:
    image: rabbitmq:4-management
    environment:
      RABBITMQ_DEFAULT_USER: guest
      RABBITMQ_DEFAULT_PASS: guest
    ports:
      - "5672"
      - "15672"
    labels:
      org.springframework.boot.ignore: true
```

说明：

- `mysql` 使用 Spring Boot 支持的标准镜像名，自动建立 `JdbcConnectionDetails`。
- `rabbitmq` 通过 `org.springframework.boot.ignore: true` 阻止 Spring Boot 自动建立默认服务连接。
- 端口使用 Compose 短格式映射，交由 Docker 分配可用宿主端口，避免和本机已有服务冲突。

- [ ] **步骤 3：执行 Compose 语法校验**

运行：`docker compose config`

预期：PASS，输出规范化后的 `mysql` / `rabbitmq` 服务定义，没有 YAML 语法错误。

- [ ] **步骤 4：提交**

```bash
git add pom.xml compose.yaml
git commit -m "build: add docker compose dev services for mysql and rabbitmq"
```

### 任务 2：将主运行配置切到 MySQL，并把测试环境隔离回 H2

**文件：**
- 修改：`src/main/resources/application.yaml`
- 新增：`src/test/resources/application.yaml`

- [ ] **步骤 1：先修改主配置为 MySQL 运行期配置**

```yaml
# src/main/resources/application.yaml
spring:
  application:
    name: TurboDuck
  threads:
    virtual:
      enabled: true
  docker:
    compose:
      enabled: true
      lifecycle-management: start-and-stop
      file: compose.yaml
  datasource:
    hikari:
      pool-name: TurboDuckHikariPool
      maximum-pool-size: 10
      minimum-idle: 2
      auto-commit: false
  flyway:
    enabled: true
    locations: classpath:db/migration
    baseline-on-migrate: true
  jackson:
    deserialization:
      fail-on-unknown-properties: false

mybatis-plus:
  mapper-locations: classpath*:/mapper/**/*.xml
  configuration:
    map-underscore-to-camel-case: true
```

说明：

- 删除 `spring.datasource.url`、`driver-class-name`、`username`、`password` 中的 H2 配置。
- 删除 `spring.h2.console`，因为运行期不再使用 H2。
- 保留 Hikari 参数，交由 MySQL 的 Docker Compose service connection 提供真实连接详情。

- [ ] **步骤 2：先运行一次测试，确认当前状态会失败**

运行：`JAVA_HOME=/Users/huisunan/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home PATH=/Users/huisunan/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home/bin:$PATH ./mvnw -Dtest=TurboDuckApplicationTests test`

预期：FAIL，因为测试阶段还没有覆盖回 H2，本地测试上下文无法从 Docker Compose 获得 MySQL 数据源。

- [ ] **步骤 3：新增测试专用 H2 配置覆盖**

```yaml
# src/test/resources/application.yaml
spring:
  docker:
    compose:
      enabled: false
  datasource:
    driver-class-name: org.h2.Driver
    url: jdbc:h2:mem:turbo-duck;MODE=MySQL;DB_CLOSE_DELAY=-1
    username: sa
    password:
    hikari:
      pool-name: TurboDuckTestHikariPool
      maximum-pool-size: 4
      minimum-idle: 1
      auto-commit: false
  flyway:
    enabled: true
    locations: classpath:db/migration
    baseline-on-migrate: true
  jackson:
    deserialization:
      fail-on-unknown-properties: false

mybatis-plus:
  mapper-locations: classpath*:/mapper/**/*.xml
  configuration:
    map-underscore-to-camel-case: true
```

说明：

- 测试显式关闭 `spring.docker.compose.enabled`，彻底断开和本地容器的耦合。
- 数据源回到 H2 MySQL 模式，保持现有 Flyway + MyBatis-Plus 测试路径不变。

- [ ] **步骤 4：重新运行基础上下文测试**

运行：`JAVA_HOME=/Users/huisunan/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home PATH=/Users/huisunan/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home/bin:$PATH ./mvnw -Dtest=TurboDuckApplicationTests,FlowSchemaSmokeTests test`

预期：PASS，说明主配置已切到 MySQL，测试环境已成功被 H2 覆盖。

- [ ] **步骤 5：提交**

```bash
git add src/main/resources/application.yaml src/test/resources/application.yaml
git commit -m "config: switch runtime datasource to mysql and keep tests on h2"
```

### 任务 3：校正运行期边界，确保 RabbitMQ 不做默认连接

**文件：**
- 修改：`compose.yaml`
- 修改：`src/test/java/io/github/hsn/turboduck/TurboDuckApplicationTests.java`

- [ ] **步骤 1：收紧应用烟雾测试命名，显式表达边界**

```java
package io.github.hsn.turboduck;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class TurboDuckApplicationTests {

    @Test
    void contextLoadsWithoutDefaultRabbitConnection() {
    }

}
```

- [ ] **步骤 2：核对 `compose.yaml` 中 RabbitMQ 的 ignore label**

```yaml
  rabbitmq:
    image: rabbitmq:4-management
    environment:
      RABBITMQ_DEFAULT_USER: guest
      RABBITMQ_DEFAULT_PASS: guest
    ports:
      - "5672"
      - "15672"
    labels:
      org.springframework.boot.ignore: true
```

说明：

- 这一段必须保留，避免 Spring Boot 基于镜像名自动推导并装配 RabbitMQ 默认服务连接。

- [ ] **步骤 3：执行应用启动验证**

运行：`JAVA_HOME=/Users/huisunan/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home PATH=/Users/huisunan/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home/bin:$PATH ./mvnw -DskipTests spring-boot:run`

预期：

- Spring Boot 发现 `compose.yaml`
- 自动拉起 `mysql`
- Flyway 成功迁移
- 应用正常启动
- 日志中不出现默认 RabbitMQ 自动连接行为，例如旧版 demo 中那类 `Attempting to connect to` 的 RabbitMQ 连接日志

- [ ] **步骤 4：停止应用后确认容器生命周期**

操作：停止 `spring-boot:run`

预期：Spring Boot 触发 `docker compose stop`，`mysql` 与 `rabbitmq` 容器被停止但不删除。

- [ ] **步骤 5：提交**

```bash
git add compose.yaml src/test/java/io/github/hsn/turboduck/TurboDuckApplicationTests.java
git commit -m "test: verify mysql dev service and no default rabbit connection"
```

### 任务 4：执行全量回归并清理依赖切换后的残留

**文件：**
- 修改：`pom.xml`
- 修改：`src/main/resources/application.yaml`
- 新增：`src/test/resources/application.yaml`
- 新增：`compose.yaml`
- 修改：`src/test/java/io/github/hsn/turboduck/TurboDuckApplicationTests.java`

- [ ] **步骤 1：检查运行期不再残留 H2 控制台与 H2 运行期依赖**

运行：`rg -n "spring\\.h2|org\\.h2\\.Driver|jdbc:h2:mem:turbo-duck" pom.xml src/main/resources/application.yaml`

预期：

- `pom.xml` 中只保留 `h2` 的 `test` scope
- `src/main/resources/application.yaml` 中不再出现 H2 连接配置

- [ ] **步骤 2：执行全量测试**

运行：`JAVA_HOME=/Users/huisunan/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home PATH=/Users/huisunan/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home/bin:$PATH ./mvnw test`

预期：PASS，现有持久化、校验、运行时编译、发布、导入和 API 测试全部通过，且不依赖 Docker Compose。

- [ ] **步骤 3：执行最终差异检查**

运行：`git diff -- pom.xml compose.yaml src/main/resources/application.yaml src/test/resources/application.yaml src/test/java/io/github/hsn/turboduck/TurboDuckApplicationTests.java`

预期：差异只包含 Docker Compose 开发依赖、MySQL 主配置、测试 H2 覆盖与烟雾测试命名调整，没有混入业务语义变更。

- [ ] **步骤 4：提交**

```bash
git add pom.xml compose.yaml src/main/resources/application.yaml src/test/resources/application.yaml src/test/java/io/github/hsn/turboduck/TurboDuckApplicationTests.java
git commit -m "feat: switch dev runtime to docker compose mysql"
```

## 自检

### 规格覆盖

- 开发期统一通过 Spring Boot Docker Compose 管理 `mysql` 与 `rabbitmq`：由任务 1 覆盖。
- 应用默认连接 MySQL：由任务 1、2、3 覆盖。
- RabbitMQ 不做默认自动连接：由任务 1、3 覆盖。
- `h2` 降为 `test` scope：由任务 1 覆盖。
- 测试继续使用 H2 轻量数据源：由任务 2、4 覆盖。

### 占位符检查

- 文档中不包含 `TODO`、`TBD`、`implement later` 一类占位语句。
- 每个任务都包含明确文件路径、执行命令与预期结果。
- 每个配置变更步骤都给出了可直接参考的完整代码块。

### 类型与配置一致性

- 主运行期配置统一以 MySQL 为目标，不再残留 H2 控制台与 H2 URL。
- 测试配置统一以 H2 MySQL 模式覆盖。
- `rabbitmq` 在 `compose.yaml` 中存在，但通过 `org.springframework.boot.ignore: true` 明确声明为非默认服务连接。

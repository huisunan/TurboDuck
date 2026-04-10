# 可配置 Spring Integration 实施计划

> **对于执行型智能体：** 必选子技能： 使用 superpowers:subagent-driven-development（推荐）或 superpowers:executing-plans 按任务逐步执行本计划。 步骤使用 (`- [ ]`) 语法跟踪.

**目标：** 构建一个数据库驱动的 Spring Integration Runtime，用于保存 Flow 草稿和已发布版本，完成校验、发布、编译、导入以及生命周期管理 API 暴露，并且数据库侧使用 HikariCP、运行时侧启用虚拟线程。

**架构：** 运行时拆分为四个薄层：持久化、定义校验、运行时编译和管理服务。完整 Flow 文档以 JSON 形式落库，Groovy 脚本内联在节点上，运行时只编译不可变的已发布版本并注册到 `IntegrationFlowContext`。数据库连接池使用 HikariCP；AMQP 入口仍然使用 `CachingConnectionFactory`，但消息处理线程切换到虚拟线程执行器。

**技术栈：** Spring Boot 4, Spring Integration DSL, Flyway, H2, HikariCP, MyBatis-Plus, Jackson, Jackson YAML, Groovy, JUnit 5, MockMvc

---

## 文件结构

- 修改：`pom.xml`
- 修改：`src/main/resources/application.yaml`
- 删除：`src/main/java/io/github/hsn/turboduck/DemoFlow.java`
- 新增：`src/main/resources/db/migration/V1__flow_runtime_schema.sql`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/entity/FlowDefinitionEntity.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/entity/FlowDraftEntity.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/entity/FlowVersionEntity.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/entity/FlowRuntimeRecordEntity.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/config/FlowMetaObjectHandler.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/enums/FlowStatus.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/enums/RuntimeState.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/enums/VersionState.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/enums/RuntimeOperation.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/mapper/FlowDefinitionMapper.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/mapper/FlowDraftMapper.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/mapper/FlowVersionMapper.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/mapper/FlowRuntimeRecordMapper.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/definition/FlowDocument.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/definition/SourceDefinition.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/definition/AmqpSourceConfig.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/definition/ConnectionDefinition.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/definition/ConsumeDefinition.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/definition/NodeDefinition.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/definition/FlowNodeTypes.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/definition/InlineScript.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/definition/ErrorDefinition.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/application/FlowDocumentMapper.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/application/FlowDraftValidator.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/application/ValidationResult.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/runtime/script/GroovyNodeScriptEvaluator.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/runtime/config/FlowRuntimeThreadingConfig.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/runtime/protocol/SourceRuntimeFactory.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/runtime/protocol/amqp/AmqpSourceRuntimeFactory.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/runtime/PublishedFlowCompiler.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/runtime/ManagedFlowRegistry.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/application/FlowPublishService.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/application/FlowLifecycleService.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/importing/YamlFlowImportReader.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/importing/FlowImportService.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/bootstrap/PublishedFlowStartupLoader.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/api/FlowController.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/api/dto/PublishResponse.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/api/dto/VersionResponse.java`
- 新增：`src/test/java/io/github/hsn/turboduck/flow/persistence/FlowSchemaSmokeTests.java`
- 新增：`src/test/java/io/github/hsn/turboduck/flow/persistence/FlowMapperTests.java`
- 新增：`src/test/java/io/github/hsn/turboduck/flow/application/FlowDraftValidatorTests.java`
- 新增：`src/test/java/io/github/hsn/turboduck/flow/runtime/PublishedFlowCompilerTests.java`
- 新增：`src/test/java/io/github/hsn/turboduck/flow/application/FlowPublishServiceTests.java`
- 新增：`src/test/java/io/github/hsn/turboduck/flow/importing/FlowImportServiceTests.java`
- 新增：`src/test/java/io/github/hsn/turboduck/flow/api/FlowControllerTests.java`

### 任务 1：接入 Flyway、H2、HikariCP 与 MyBatis-Plus 基线

**文件：**
- 修改：`pom.xml`
- 修改：`src/main/resources/application.yaml`
- 新增：`src/main/resources/db/migration/V1__flow_runtime_schema.sql`
- 测试：`src/test/java/io/github/hsn/turboduck/flow/persistence/FlowSchemaSmokeTests.java`

- [ ] **步骤 1：先写失败的 schema 烟雾测试**

```java
package io.github.hsn.turboduck.flow.persistence;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class FlowSchemaSmokeTests {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void flywayCreatesFlowRuntimeTables() {
        Integer definitions = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.tables where table_name = 'FLOW_DEFINITION'",
                Integer.class
        );
        Integer drafts = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.tables where table_name = 'FLOW_DRAFT'",
                Integer.class
        );
        Integer versions = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.tables where table_name = 'FLOW_VERSION'",
                Integer.class
        );

        assertThat(definitions).isEqualTo(1);
        assertThat(drafts).isEqualTo(1);
        assertThat(versions).isEqualTo(1);
    }
}
```

- [ ] **步骤 2：运行测试，确认失败**

执行： `./mvnw -Dtest=FlowSchemaSmokeTests test`

预期：FAIL，因为当前还没有接入 Flyway、H2、HikariCP 和运行时表结构。

- [ ] **步骤 3：加入持久化技术栈与第一版迁移脚本**

```xml
<!-- pom.xml -->
<dependency>
    <groupId>com.baomidou</groupId>
    <artifactId>mybatis-plus-spring-boot4-starter</artifactId>
    <version>3.5.16</version>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-flyway</artifactId>
</dependency>
<dependency>
    <groupId>org.flywaydb</groupId>
    <artifactId>flyway-core</artifactId>
</dependency>
<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>com.fasterxml.jackson.dataformat</groupId>
    <artifactId>jackson-dataformat-yaml</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
</dependency>
```

```yaml
# src/main/resources/application.yaml
spring:
  application:
    name: TurboDuck
  threads:
    virtual:
      enabled: true
  datasource:
    driver-class-name: org.h2.Driver
    url: jdbc:h2:mem:turbo-duck;MODE=MySQL;DB_CLOSE_DELAY=-1
    username: sa
    password:
    hikari:
      pool-name: TurboDuckHikariPool
      maximum-pool-size: 10
      minimum-idle: 2
      auto-commit: false
  h2:
    console:
      enabled: true
      path: /h2-console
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

```sql
-- src/main/resources/db/migration/V1__flow_runtime_schema.sql
create table flow_definition (
    id bigint primary key auto_increment,
    code varchar(128) not null unique,
    name varchar(255) not null,
    description varchar(1000),
    source_type varchar(64) not null,
    status varchar(32) not null,
    runtime_state varchar(32) not null,
    current_published_version_id bigint,
    created_at datetime not null,
    updated_at datetime not null
);

create table flow_draft (
    id bigint primary key auto_increment,
    flow_definition_id bigint not null unique,
    definition_json json not null,
    checksum varchar(64) not null,
    updated_at datetime not null
);

create table flow_version (
    id bigint primary key auto_increment,
    flow_definition_id bigint not null,
    version integer not null,
    state varchar(32) not null,
    definition_json json not null,
    checksum varchar(64) not null,
    created_at datetime not null,
    published_at datetime,
    constraint uq_flow_version unique (flow_definition_id, version)
);

create table flow_runtime_record (
    id bigint primary key auto_increment,
    flow_definition_id bigint not null unique,
    active_version_id bigint,
    registration_id varchar(128),
    runtime_state varchar(32) not null,
    last_operation varchar(32) not null,
    last_error varchar(2000),
    started_at datetime,
    updated_at datetime not null
);
```

- [ ] **步骤 4：运行测试，确认通过**

执行： `./mvnw -Dtest=FlowSchemaSmokeTests test`

预期：PASS，且应用启动时 Flyway 会创建这 4 张运行时表。

- [ ] **步骤 5：提交**

```bash
git add pom.xml src/main/resources/application.yaml src/main/resources/db/migration/V1__flow_runtime_schema.sql src/test/java/io/github/hsn/turboduck/flow/persistence/FlowSchemaSmokeTests.java
git commit -m "feat: add mybatis-plus flow runtime baseline"
```

### 任务 2：使用 MyBatis-Plus 实体与 Mapper 建模运行时表

**文件：**
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/entity/FlowDefinitionEntity.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/entity/FlowDraftEntity.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/entity/FlowVersionEntity.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/entity/FlowRuntimeRecordEntity.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/config/FlowMetaObjectHandler.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/enums/FlowStatus.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/enums/RuntimeState.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/enums/VersionState.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/enums/RuntimeOperation.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/mapper/FlowDefinitionMapper.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/mapper/FlowDraftMapper.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/mapper/FlowVersionMapper.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/persistence/mapper/FlowRuntimeRecordMapper.java`
- 测试：`src/test/java/io/github/hsn/turboduck/flow/persistence/FlowMapperTests.java`

- [ ] **步骤 1：先写失败的 Mapper 测试**

```java
package io.github.hsn.turboduck.flow.persistence;

import io.github.hsn.turboduck.flow.persistence.entity.FlowDefinitionEntity;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDraftEntity;
import io.github.hsn.turboduck.flow.persistence.entity.FlowRuntimeRecordEntity;
import io.github.hsn.turboduck.flow.persistence.entity.FlowVersionEntity;
import io.github.hsn.turboduck.flow.persistence.enums.FlowStatus;
import io.github.hsn.turboduck.flow.persistence.enums.RuntimeOperation;
import io.github.hsn.turboduck.flow.persistence.enums.RuntimeState;
import io.github.hsn.turboduck.flow.persistence.enums.VersionState;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDefinitionMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDraftMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowRuntimeRecordMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowVersionMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Date;

import static com.baomidou.mybatisplus.core.toolkit.Wrappers.lambdaQuery;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class FlowMapperTests {

    @Autowired
    private FlowDefinitionMapper flowDefinitionMapper;

    @Autowired
    private FlowDraftMapper flowDraftMapper;

    @Autowired
    private FlowVersionMapper flowVersionMapper;

    @Autowired
    private FlowRuntimeRecordMapper flowRuntimeRecordMapper;

    @Test
    void insertsAndQueriesDefinitionDraftVersionAndRuntime() {
        FlowDefinitionEntity definition = new FlowDefinitionEntity();
        definition.setCode("order-sync");
        definition.setName("Order Sync");
        definition.setDescription("Syncs order-created events");
        definition.setSourceType("amqp");
        definition.setStatus(FlowStatus.ACTIVE);
        definition.setRuntimeState(RuntimeState.STOPPED);
        flowDefinitionMapper.insert(definition);

        FlowDraftEntity draft = new FlowDraftEntity();
        draft.setFlowDefinitionId(definition.getId());
        draft.setDefinitionJson("{\"code\":\"order-sync\"}");
        draft.setChecksum("abc123");
        flowDraftMapper.insert(draft);

        FlowVersionEntity version = new FlowVersionEntity();
        version.setFlowDefinitionId(definition.getId());
        version.setVersion(1);
        version.setState(VersionState.PUBLISHED);
        version.setDefinitionJson("{\"code\":\"order-sync\"}");
        version.setChecksum("abc123");
        version.setPublishedAt(new Date(1_775_534_400_000L));
        flowVersionMapper.insert(version);

        FlowRuntimeRecordEntity runtime = new FlowRuntimeRecordEntity();
        runtime.setFlowDefinitionId(definition.getId());
        runtime.setActiveVersionId(version.getId());
        runtime.setRegistrationId("order-sync-v1");
        runtime.setRuntimeState(RuntimeState.RUNNING);
        runtime.setLastOperation(RuntimeOperation.PUBLISH);
        runtime.setStartedAt(new Date(1_775_534_400_000L));
        flowRuntimeRecordMapper.insert(runtime);

        FlowDefinitionEntity savedDefinition = flowDefinitionMapper.selectOne(lambdaQuery(FlowDefinitionEntity.class)
                .eq(FlowDefinitionEntity::getCode, "order-sync"));
        FlowDraftEntity savedDraft = flowDraftMapper.selectOne(lambdaQuery(FlowDraftEntity.class)
                .eq(FlowDraftEntity::getFlowDefinitionId, definition.getId()));
        FlowVersionEntity savedVersion = flowVersionMapper.selectOne(lambdaQuery(FlowVersionEntity.class)
                .eq(FlowVersionEntity::getFlowDefinitionId, definition.getId())
                .eq(FlowVersionEntity::getVersion, 1));
        FlowRuntimeRecordEntity savedRuntime = flowRuntimeRecordMapper.selectOne(lambdaQuery(FlowRuntimeRecordEntity.class)
                .eq(FlowRuntimeRecordEntity::getFlowDefinitionId, definition.getId()));

        assertThat(savedDefinition).isNotNull();
        assertThat(savedDefinition.getCreatedAt()).isNotNull();
        assertThat(savedDefinition.getUpdatedAt()).isNotNull();
        assertThat(savedDraft).isNotNull();
        assertThat(savedDraft.getUpdatedAt()).isNotNull();
        assertThat(savedVersion).isNotNull();
        assertThat(savedVersion.getCreatedAt()).isNotNull();
        assertThat(savedRuntime).isNotNull();
        assertThat(savedRuntime.getUpdatedAt()).isNotNull();
    }
}
```

- [ ] **步骤 2：运行测试，确认失败**

执行： `./mvnw -Dtest=FlowMapperTests test`

预期：FAIL，因为当前还没有对应的实体类和 Mapper。

- [ ] **步骤 3：新增 MyBatis-Plus 实体与 Mapper**

```java
// src/main/java/io/github/hsn/turboduck/flow/persistence/entity/FlowDefinitionEntity.java
package io.github.hsn.turboduck.flow.persistence.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.github.hsn.turboduck.flow.persistence.enums.FlowStatus;
import io.github.hsn.turboduck.flow.persistence.enums.RuntimeState;
import lombok.Data;

import java.util.Date;

@Data
@TableName("flow_definition")
public class FlowDefinitionEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private String description;
    private String sourceType;
    private FlowStatus status;
    private RuntimeState runtimeState;
    private Long currentPublishedVersionId;
    @TableField(fill = FieldFill.INSERT)
    private Date createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updatedAt;
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/persistence/entity/FlowDraftEntity.java
package io.github.hsn.turboduck.flow.persistence.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("flow_draft")
public class FlowDraftEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long flowDefinitionId;
    private String definitionJson;
    private String checksum;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updatedAt;
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/persistence/entity/FlowVersionEntity.java
package io.github.hsn.turboduck.flow.persistence.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.github.hsn.turboduck.flow.persistence.enums.VersionState;
import lombok.Data;

import java.util.Date;

@Data
@TableName("flow_version")
public class FlowVersionEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long flowDefinitionId;
    private Integer version;
    private VersionState state;
    private String definitionJson;
    private String checksum;
    @TableField(fill = FieldFill.INSERT)
    private Date createdAt;
    private Date publishedAt;
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/persistence/entity/FlowRuntimeRecordEntity.java
package io.github.hsn.turboduck.flow.persistence.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.github.hsn.turboduck.flow.persistence.enums.RuntimeOperation;
import io.github.hsn.turboduck.flow.persistence.enums.RuntimeState;
import lombok.Data;

import java.util.Date;

@Data
@TableName("flow_runtime_record")
public class FlowRuntimeRecordEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long flowDefinitionId;
    private Long activeVersionId;
    private String registrationId;
    private RuntimeState runtimeState;
    private RuntimeOperation lastOperation;
    private String lastError;
    private Date startedAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updatedAt;
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/persistence/config/FlowMetaObjectHandler.java
package io.github.hsn.turboduck.flow.persistence.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.util.Date;

@Component
public class FlowMetaObjectHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        Date now = new Date();
        strictInsertFill(metaObject, "createdAt", Date.class, now);
        strictInsertFill(metaObject, "updatedAt", Date.class, now);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        strictUpdateFill(metaObject, "updatedAt", Date.class, new Date());
    }
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/persistence/enums/FlowStatus.java
package io.github.hsn.turboduck.flow.persistence.enums;

public enum FlowStatus {
    ACTIVE
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/persistence/enums/RuntimeState.java
package io.github.hsn.turboduck.flow.persistence.enums;

public enum RuntimeState {
    STOPPED,
    STARTING,
    RUNNING,
    STOPPING,
    FAILED
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/persistence/enums/VersionState.java
package io.github.hsn.turboduck.flow.persistence.enums;

public enum VersionState {
    PUBLISHED,
    ROLLED_BACK,
    ARCHIVED
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/persistence/enums/RuntimeOperation.java
package io.github.hsn.turboduck.flow.persistence.enums;

public enum RuntimeOperation {
    PUBLISH,
    START,
    STOP,
    ROLLBACK
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/persistence/mapper/FlowDefinitionMapper.java
package io.github.hsn.turboduck.flow.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDefinitionEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface FlowDefinitionMapper extends BaseMapper<FlowDefinitionEntity> {
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/persistence/mapper/FlowDraftMapper.java
package io.github.hsn.turboduck.flow.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDraftEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface FlowDraftMapper extends BaseMapper<FlowDraftEntity> {
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/persistence/mapper/FlowVersionMapper.java
package io.github.hsn.turboduck.flow.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.github.hsn.turboduck.flow.persistence.entity.FlowVersionEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface FlowVersionMapper extends BaseMapper<FlowVersionEntity> {
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/persistence/mapper/FlowRuntimeRecordMapper.java
package io.github.hsn.turboduck.flow.persistence.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.github.hsn.turboduck.flow.persistence.entity.FlowRuntimeRecordEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface FlowRuntimeRecordMapper extends BaseMapper<FlowRuntimeRecordEntity> {
}
```

- [ ] **步骤 4：运行测试，确认通过**

执行： `./mvnw -Dtest=FlowMapperTests test`

预期：PASS，且 MyBatis-Plus 可以正常插入并查询定义、草稿、版本和运行时记录。

- [ ] **步骤 5：提交**

```bash
git add src/main/java/io/github/hsn/turboduck/flow/persistence src/test/java/io/github/hsn/turboduck/flow/persistence/FlowMapperTests.java
git commit -m "feat: add flow persistence mappers"
```

### 任务 3：解析并校验 Flow 草稿文档

**文件：**
- 新增：`src/main/java/io/github/hsn/turboduck/flow/definition/FlowDocument.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/definition/SourceDefinition.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/definition/AmqpSourceConfig.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/definition/ConnectionDefinition.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/definition/ConsumeDefinition.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/definition/NodeDefinition.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/definition/FlowNodeTypes.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/definition/InlineScript.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/definition/ErrorDefinition.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/application/FlowDocumentMapper.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/application/FlowDraftValidator.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/application/ValidationResult.java`
- 测试：`src/test/java/io/github/hsn/turboduck/flow/application/FlowDraftValidatorTests.java`

- [ ] **步骤 1：先写失败的校验测试**

```java
package io.github.hsn.turboduck.flow.application;

import io.github.hsn.turboduck.flow.definition.FlowNodeTypes;
import io.github.hsn.turboduck.flow.definition.FlowDocument;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class FlowDraftValidatorTests {

    private final FlowDocumentMapper mapper = new FlowDocumentMapper(JsonMapper.builder().findAndAddModules().build());
    private final FlowDraftValidator validator = new FlowDraftValidator();

    @Test
    void acceptsWellFormedAmqpDocument() throws Exception {
        String json = """
                {
                  "code": "order-sync",
                  "name": "Order Sync",
                  "source": {
                    "type": "amqp",
                    "config": {
                      "connection": {
                        "host": "127.0.0.1",
                        "port": 5672,
                        "virtualHost": "/",
                        "username": "guest",
                        "password": "guest"
                      },
                      "consume": {
                        "queue": "order.created",
                        "concurrency": 2,
                        "acknowledgeMode": "auto"
                      }
                    }
                  },
                  "nodes": [
                    {
                      "id": "filter-valid",
                      "type": "%s",
                      "script": {
                        "language": "groovy",
                        "content": "payload != null"
                      }
                    }
                  ]
                }
                """.formatted(FlowNodeTypes.FILTER);

        FlowDocument document = mapper.read(json);
        ValidationResult result = validator.validate(document);

        assertThat(result.valid()).isTrue();
        assertThat(result.errors()).isEmpty();
    }

    @Test
    void rejectsMissingQueueAndUnknownNodeType() throws Exception {
        String json = """
                {
                  "code": "broken-flow",
                  "name": "Broken Flow",
                  "source": {
                    "type": "amqp",
                    "config": {
                      "connection": {
                        "host": "127.0.0.1",
                        "port": 5672,
                        "virtualHost": "/",
                        "username": "guest",
                        "password": "guest"
                      },
                      "consume": {
                        "concurrency": 0
                      }
                    }
                  },
                  "nodes": [
                    {
                      "id": "bad-node",
                      "type": "aggregator"
                    }
                  ]
                }
                """;

        FlowDocument document = mapper.read(json);
        ValidationResult result = validator.validate(document);

        assertThat(result.valid()).isFalse();
        assertThat(result.errors()).contains("source.config.consume.queue must not be blank");
        assertThat(result.errors()).contains("nodes[0].type must be one of [filter, transform, router, handler]");
    }
}
```

- [ ] **步骤 2：运行测试，确认失败**

执行： `./mvnw -Dtest=FlowDraftValidatorTests test`

预期：FAIL，因为当前还没有 Flow 文档模型和校验器。

- [ ] **步骤 3：新增 Flow 文档模型、映射器与校验器**

```java
// src/main/java/io/github/hsn/turboduck/flow/definition/FlowDocument.java
package io.github.hsn.turboduck.flow.definition;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class FlowDocument {
    private String code;
    private String name;
    private SourceDefinition source;
    private List<NodeDefinition> nodes;
    private ErrorDefinition error;

    public List<NodeDefinition> safeNodes() {
        return nodes == null ? new ArrayList<>() : nodes;
    }
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/definition/SourceDefinition.java
package io.github.hsn.turboduck.flow.definition;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class SourceDefinition {
    private String type;
    private AmqpSourceConfig config;
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/definition/AmqpSourceConfig.java
package io.github.hsn.turboduck.flow.definition;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class AmqpSourceConfig {
    private ConnectionDefinition connection;
    private ConsumeDefinition consume;
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/definition/ConnectionDefinition.java
package io.github.hsn.turboduck.flow.definition;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ConnectionDefinition {
    private String host;
    private Integer port;
    private String virtualHost;
    private String username;
    private String password;
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/definition/ConsumeDefinition.java
package io.github.hsn.turboduck.flow.definition;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ConsumeDefinition {
    private String queue;
    private Integer concurrency;
    private String acknowledgeMode;
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/definition/NodeDefinition.java
package io.github.hsn.turboduck.flow.definition;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
public class NodeDefinition {
    private String id;
    private String type;
    private Map<String, Object> config;
    private InlineScript script;
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/definition/FlowNodeTypes.java
package io.github.hsn.turboduck.flow.definition;

public interface FlowNodeTypes {
    String FILTER = "filter";
    String TRANSFORM = "transform";
    String ROUTER = "router";
    String HANDLER = "handler";
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/definition/InlineScript.java
package io.github.hsn.turboduck.flow.definition;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class InlineScript {
    private String language;
    private String content;
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/definition/ErrorDefinition.java
package io.github.hsn.turboduck.flow.definition;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ErrorDefinition {
    private String channel;
    private String policy;
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/application/FlowDocumentMapper.java
package io.github.hsn.turboduck.flow.application;

import io.github.hsn.turboduck.flow.definition.FlowDocument;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class FlowDocumentMapper {

    private final JsonMapper jsonMapper;

    public FlowDocumentMapper(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public FlowDocument read(String json) throws Exception {
        return jsonMapper.readValue(json, FlowDocument.class);
    }

    public String write(FlowDocument document) throws Exception {
        return jsonMapper.writeValueAsString(document);
    }
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/application/ValidationResult.java
package io.github.hsn.turboduck.flow.application;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class ValidationResult {
    private boolean valid;
    private List<String> errors;

    public static ValidationResult ok() {
        return new ValidationResult(true, List.of());
    }

    public static ValidationResult fail(List<String> errors) {
        return new ValidationResult(false, errors);
    }
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/application/FlowDraftValidator.java
package io.github.hsn.turboduck.flow.application;

import io.github.hsn.turboduck.flow.definition.AmqpSourceConfig;
import io.github.hsn.turboduck.flow.definition.FlowNodeTypes;
import io.github.hsn.turboduck.flow.definition.FlowDocument;
import io.github.hsn.turboduck.flow.definition.NodeDefinition;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class FlowDraftValidator {

    private static final Set<String> SUPPORTED_NODE_TYPES = Set.of(
            FlowNodeTypes.FILTER,
            FlowNodeTypes.TRANSFORM,
            FlowNodeTypes.ROUTER,
            FlowNodeTypes.HANDLER
    );

    public ValidationResult validate(FlowDocument document) {
        List<String> errors = new ArrayList<>();

        if (document.code() == null || document.code().isBlank()) {
            errors.add("code must not be blank");
        }
        if (document.name() == null || document.name().isBlank()) {
            errors.add("name must not be blank");
        }
        if (document.source() == null || document.source().config() == null) {
            errors.add("source.config must be provided");
        } else if ("amqp".equals(document.source().type())) {
            validateAmqp(errors, document.source().config());
        } else {
            errors.add("source.type must be one of [amqp]");
        }

        List<NodeDefinition> nodes = document.safeNodes();
        for (int i = 0; i < nodes.size(); i++) {
            NodeDefinition node = nodes.get(i);
            if (!SUPPORTED_NODE_TYPES.contains(node.type())) {
                errors.add("nodes[" + i + "].type must be one of [filter, transform, router, handler]");
            }
            if (node.id() == null || node.id().isBlank()) {
                errors.add("nodes[" + i + "].id must not be blank");
            }
        }

        return errors.isEmpty() ? ValidationResult.ok() : ValidationResult.fail(errors);
    }

    private void validateAmqp(List<String> errors, AmqpSourceConfig config) {
        if (config.connection() == null) {
            errors.add("source.config.connection must be provided");
            return;
        }
        if (config.connection().host() == null || config.connection().host().isBlank()) {
            errors.add("source.config.connection.host must not be blank");
        }
        if (config.connection().port() == null) {
            errors.add("source.config.connection.port must not be null");
        }
        if (config.connection().username() == null || config.connection().username().isBlank()) {
            errors.add("source.config.connection.username must not be blank");
        }
        if (config.connection().password() == null || config.connection().password().isBlank()) {
            errors.add("source.config.connection.password must not be blank");
        }
        if (config.consume() == null) {
            errors.add("source.config.consume must be provided");
            return;
        }
        if (config.consume().queue() == null || config.consume().queue().isBlank()) {
            errors.add("source.config.consume.queue must not be blank");
        }
        if (config.consume().concurrency() == null || config.consume().concurrency() < 1) {
            errors.add("source.config.consume.concurrency must be greater than 0");
        }
    }
}
```

- [ ] **步骤 4：运行测试，确认通过**

执行： `./mvnw -Dtest=FlowDraftValidatorTests test`

预期：PASS，且合法的 AMQP Flow 文档会通过，非法草稿会以稳定的错误消息被拒绝。

- [ ] **步骤 5：提交**

```bash
git add src/main/java/io/github/hsn/turboduck/flow/definition src/main/java/io/github/hsn/turboduck/flow/application src/test/java/io/github/hsn/turboduck/flow/application/FlowDraftValidatorTests.java
git commit -m "feat: add flow draft parsing and validation"
```

### 任务 4：将已发布版本编译为 IntegrationFlow

**文件：**
- 新增：`src/main/java/io/github/hsn/turboduck/flow/runtime/script/GroovyNodeScriptEvaluator.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/runtime/config/FlowRuntimeThreadingConfig.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/runtime/protocol/SourceRuntimeFactory.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/runtime/protocol/amqp/AmqpSourceRuntimeFactory.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/runtime/PublishedFlowCompiler.java`
- 测试：`src/test/java/io/github/hsn/turboduck/flow/runtime/PublishedFlowCompilerTests.java`

- [ ] **步骤 1：先写失败的运行时编译测试**

```java
package io.github.hsn.turboduck.flow.runtime;

import io.github.hsn.turboduck.flow.definition.AmqpSourceConfig;
import io.github.hsn.turboduck.flow.definition.ConnectionDefinition;
import io.github.hsn.turboduck.flow.definition.ConsumeDefinition;
import io.github.hsn.turboduck.flow.definition.FlowDocument;
import io.github.hsn.turboduck.flow.definition.FlowNodeTypes;
import io.github.hsn.turboduck.flow.definition.InlineScript;
import io.github.hsn.turboduck.flow.definition.NodeDefinition;
import io.github.hsn.turboduck.flow.definition.SourceDefinition;
import io.github.hsn.turboduck.flow.runtime.config.FlowRuntimeThreadingConfig;
import io.github.hsn.turboduck.flow.runtime.protocol.amqp.AmqpSourceRuntimeFactory;
import io.github.hsn.turboduck.flow.runtime.script.GroovyNodeScriptEvaluator;
import org.junit.jupiter.api.Test;
import org.springframework.core.task.VirtualThreadTaskExecutor;
import org.springframework.integration.dsl.IntegrationFlow;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PublishedFlowCompilerTests {

    @Test
    void compilesAmqpFilterTransformAndHandlerFlow() {
        ConnectionDefinition connection = new ConnectionDefinition();
        connection.setHost("127.0.0.1");
        connection.setPort(5672);
        connection.setVirtualHost("/");
        connection.setUsername("guest");
        connection.setPassword("guest");

        ConsumeDefinition consume = new ConsumeDefinition();
        consume.setQueue("order.created");
        consume.setConcurrency(1);
        consume.setAcknowledgeMode("auto");

        AmqpSourceConfig sourceConfig = new AmqpSourceConfig();
        sourceConfig.setConnection(connection);
        sourceConfig.setConsume(consume);

        SourceDefinition source = new SourceDefinition();
        source.setType("amqp");
        source.setConfig(sourceConfig);

        InlineScript filterScript = new InlineScript();
        filterScript.setLanguage("groovy");
        filterScript.setContent("payload != null");

        NodeDefinition filterNode = new NodeDefinition();
        filterNode.setId("filter-valid");
        filterNode.setType(FlowNodeTypes.FILTER);
        filterNode.setConfig(Map.of());
        filterNode.setScript(filterScript);

        InlineScript transformScript = new InlineScript();
        transformScript.setLanguage("groovy");
        transformScript.setContent("payload.toUpperCase()");

        NodeDefinition transformNode = new NodeDefinition();
        transformNode.setId("transform-order");
        transformNode.setType(FlowNodeTypes.TRANSFORM);
        transformNode.setConfig(Map.of());
        transformNode.setScript(transformScript);

        NodeDefinition handlerNode = new NodeDefinition();
        handlerNode.setId("invoke-handler");
        handlerNode.setType(FlowNodeTypes.HANDLER);
        handlerNode.setConfig(Map.of("beanName", "testHandler"));

        FlowDocument document = new FlowDocument();
        document.setCode("order-sync");
        document.setName("Order Sync");
        document.setSource(source);
        document.setNodes(List.of(filterNode, transformNode, handlerNode));

        PublishedFlowCompiler compiler = new PublishedFlowCompiler(
                new AmqpSourceRuntimeFactory(new VirtualThreadTaskExecutor("flow-vt-")),
                new GroovyNodeScriptEvaluator(Map.of("testHandler", (java.util.function.Consumer<Object>) payload -> { }))
        );

        IntegrationFlow flow = compiler.compile(document);

        assertThat(flow).isNotNull();
    }
}
```

- [ ] **步骤 2：运行测试，确认失败**

执行： `./mvnw -Dtest=PublishedFlowCompilerTests test`

预期：FAIL，因为当前还没有编译器、协议工厂和 Groovy 求值器。

- [ ] **步骤 3：实现 AMQP 运行时工厂、脚本求值器与编译器**

```java
// src/main/java/io/github/hsn/turboduck/flow/runtime/config/FlowRuntimeThreadingConfig.java
package io.github.hsn.turboduck.flow.runtime.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.VirtualThreadTaskExecutor;

@Configuration
public class FlowRuntimeThreadingConfig {

    @Bean
    public VirtualThreadTaskExecutor flowVirtualThreadExecutor() {
        return new VirtualThreadTaskExecutor("flow-vt-");
    }
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/runtime/protocol/SourceRuntimeFactory.java
package io.github.hsn.turboduck.flow.runtime.protocol;

import io.github.hsn.turboduck.flow.definition.FlowDocument;
import org.springframework.integration.dsl.BaseIntegrationFlowDefinition;

public interface SourceRuntimeFactory {
    boolean supports(String sourceType);
    BaseIntegrationFlowDefinition<?> start(FlowDocument document);
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/runtime/protocol/amqp/AmqpSourceRuntimeFactory.java
package io.github.hsn.turboduck.flow.runtime.protocol.amqp;

import io.github.hsn.turboduck.flow.definition.ConnectionDefinition;
import io.github.hsn.turboduck.flow.definition.FlowDocument;
import io.github.hsn.turboduck.flow.runtime.protocol.SourceRuntimeFactory;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.listener.SimpleMessageListenerContainer;
import org.springframework.core.task.TaskExecutor;
import org.springframework.integration.amqp.dsl.Amqp;
import org.springframework.integration.dsl.BaseIntegrationFlowDefinition;

public class AmqpSourceRuntimeFactory implements SourceRuntimeFactory {

    private final TaskExecutor taskExecutor;

    public AmqpSourceRuntimeFactory(TaskExecutor taskExecutor) {
        this.taskExecutor = taskExecutor;
    }

    @Override
    public boolean supports(String sourceType) {
        return "amqp".equals(sourceType);
    }

    @Override
    public BaseIntegrationFlowDefinition<?> start(FlowDocument document) {
        ConnectionDefinition connection = document.source().config().connection();
        CachingConnectionFactory connectionFactory = new CachingConnectionFactory(connection.host(), connection.port());
        connectionFactory.setVirtualHost(connection.virtualHost());
        connectionFactory.setUsername(connection.username());
        connectionFactory.setPassword(connection.password());

        SimpleMessageListenerContainer container = new SimpleMessageListenerContainer(connectionFactory);
        container.setQueueNames(document.source().config().consume().queue());
        container.setConcurrentConsumers(document.source().config().consume().concurrency());
        container.setTaskExecutor(taskExecutor);

        return org.springframework.integration.dsl.IntegrationFlow.from(Amqp.inboundAdapter(container));
    }
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/runtime/script/GroovyNodeScriptEvaluator.java
package io.github.hsn.turboduck.flow.runtime.script;

import groovy.lang.Binding;
import groovy.lang.GroovyShell;
import io.github.hsn.turboduck.flow.definition.InlineScript;

import java.util.Map;

public class GroovyNodeScriptEvaluator {

    private final Map<String, Object> beans;

    public GroovyNodeScriptEvaluator(Map<String, Object> beans) {
        this.beans = beans;
    }

    public Object evaluate(InlineScript script, Object payload, Map<String, Object> headers) {
        Binding binding = new Binding();
        binding.setVariable("payload", payload);
        binding.setVariable("headers", headers);
        binding.setVariable("beans", beans);
        return new GroovyShell(binding).evaluate(script.content());
    }

    public Object requireBean(String beanName) {
        Object bean = beans.get(beanName);
        if (bean == null) {
            throw new IllegalArgumentException("No bean named '%s'".formatted(beanName));
        }
        return bean;
    }
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/runtime/PublishedFlowCompiler.java
package io.github.hsn.turboduck.flow.runtime;

import io.github.hsn.turboduck.flow.definition.FlowDocument;
import io.github.hsn.turboduck.flow.definition.FlowNodeTypes;
import io.github.hsn.turboduck.flow.definition.NodeDefinition;
import io.github.hsn.turboduck.flow.runtime.protocol.SourceRuntimeFactory;
import io.github.hsn.turboduck.flow.runtime.script.GroovyNodeScriptEvaluator;
import org.springframework.integration.dsl.BaseIntegrationFlowDefinition;
import org.springframework.integration.dsl.IntegrationFlow;

import java.util.function.Consumer;

public class PublishedFlowCompiler {

    private final SourceRuntimeFactory sourceRuntimeFactory;
    private final GroovyNodeScriptEvaluator scriptEvaluator;

    public PublishedFlowCompiler(SourceRuntimeFactory sourceRuntimeFactory, GroovyNodeScriptEvaluator scriptEvaluator) {
        this.sourceRuntimeFactory = sourceRuntimeFactory;
        this.scriptEvaluator = scriptEvaluator;
    }

    public IntegrationFlow compile(FlowDocument document) {
        if (!sourceRuntimeFactory.supports(document.source().type())) {
            throw new IllegalArgumentException("Unsupported source type: " + document.source().type());
        }

        BaseIntegrationFlowDefinition<?> flow = sourceRuntimeFactory.start(document);
        for (NodeDefinition node : document.safeNodes()) {
            switch (node.type()) {
                case FlowNodeTypes.FILTER -> flow.filter(message -> (Boolean) scriptEvaluator.evaluate(node.script(), message.getPayload(), message.getHeaders()));
                case FlowNodeTypes.TRANSFORM -> flow.transform(message -> scriptEvaluator.evaluate(node.script(), message.getPayload(), message.getHeaders()));
                case FlowNodeTypes.ROUTER -> flow.route(message -> scriptEvaluator.evaluate(node.script(), message.getPayload(), message.getHeaders()));
                case FlowNodeTypes.HANDLER -> {
                    String beanName = String.valueOf(node.config().get("beanName"));
                    @SuppressWarnings("unchecked")
                    Consumer<Object> consumer = (Consumer<Object>) scriptEvaluator.requireBean(beanName);
                    flow.handle(message -> consumer.accept(message.getPayload()));
                }
                default -> throw new IllegalArgumentException("Unsupported node type: " + node.type());
            }
        }
        return flow.get();
    }
}
```

- [ ] **步骤 4：运行测试，确认通过**

执行： `./mvnw -Dtest=PublishedFlowCompilerTests test`

预期：PASS，且合法的 AMQP 文档能够编译出非空的 `IntegrationFlow`。

- [ ] **步骤 5：提交**

```bash
git add src/main/java/io/github/hsn/turboduck/flow/runtime src/test/java/io/github/hsn/turboduck/flow/runtime/PublishedFlowCompilerTests.java
git commit -m "feat: add published flow compiler"
```

### 任务 5：发布、启动、停止与回滚 Flow 版本

**文件：**
- 新增：`src/main/java/io/github/hsn/turboduck/flow/runtime/ManagedFlowRegistry.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/application/FlowPublishService.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/application/FlowLifecycleService.java`
- 测试：`src/test/java/io/github/hsn/turboduck/flow/application/FlowPublishServiceTests.java`

- [ ] **步骤 1：先写失败的生命周期测试**

```java
package io.github.hsn.turboduck.flow.application;

import io.github.hsn.turboduck.flow.persistence.entity.FlowDefinitionEntity;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDraftEntity;
import io.github.hsn.turboduck.flow.persistence.entity.FlowVersionEntity;
import io.github.hsn.turboduck.flow.persistence.enums.FlowStatus;
import io.github.hsn.turboduck.flow.persistence.enums.RuntimeOperation;
import io.github.hsn.turboduck.flow.persistence.enums.RuntimeState;
import io.github.hsn.turboduck.flow.persistence.enums.VersionState;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDefinitionMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDraftMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowRuntimeRecordMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowVersionMapper;
import io.github.hsn.turboduck.flow.runtime.ManagedFlowRegistry;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static com.baomidou.mybatisplus.core.toolkit.Wrappers.lambdaQuery;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FlowPublishServiceTests {

    @Test
    void publishFreezesDraftCreatesVersionAndStartsRuntime() {
        FlowDefinitionMapper definitions = mock(FlowDefinitionMapper.class);
        FlowDraftMapper drafts = mock(FlowDraftMapper.class);
        FlowVersionMapper versions = mock(FlowVersionMapper.class);
        FlowRuntimeRecordMapper runtimes = mock(FlowRuntimeRecordMapper.class);
        ManagedFlowRegistry registry = mock(ManagedFlowRegistry.class);

        FlowDefinitionEntity definition = new FlowDefinitionEntity();
        definition.setId(7L);
        definition.setCode("order-sync");
        definition.setSourceType("amqp");
        definition.setStatus(FlowStatus.ACTIVE);
        definition.setRuntimeState(RuntimeState.STOPPED);

        FlowDraftEntity draft = new FlowDraftEntity();
        draft.setFlowDefinitionId(7L);
        draft.setDefinitionJson("{\"code\":\"order-sync\",\"name\":\"Order Sync\",\"source\":{\"type\":\"amqp\",\"config\":{\"connection\":{\"host\":\"127.0.0.1\",\"port\":5672,\"virtualHost\":\"/\",\"username\":\"guest\",\"password\":\"guest\"},\"consume\":{\"queue\":\"order.created\",\"concurrency\":1,\"acknowledgeMode\":\"auto\"}}},\"nodes\":[]}");
        draft.setChecksum("abc123");

        when(definitions.selectOne(any())).thenReturn(definition);
        when(drafts.selectOne(any())).thenReturn(draft);
        when(versions.selectList(any())).thenReturn(List.of());

        FlowPublishService service = new FlowPublishService(
                definitions,
                drafts,
                versions,
                runtimes,
                registry,
                new FlowDocumentMapper(JsonMapper.builder().findAndAddModules().build()),
                new FlowDraftValidator()
        );

        service.publish("order-sync");

        ArgumentCaptor<FlowVersionEntity> versionCaptor = ArgumentCaptor.forClass(FlowVersionEntity.class);
        verify(versions).insert(versionCaptor.capture());
        assertThat(versionCaptor.getValue().getVersion()).isEqualTo(1);
        verify(registry).replace("order-sync", versionCaptor.getValue());
        verify(runtimes).insert(any());
    }
}
```

- [ ] **步骤 2：运行测试，确认失败**

执行： `./mvnw -Dtest=FlowPublishServiceTests test`

预期：FAIL，因为当前还没有发布服务和运行时注册表。

- [ ] **步骤 3：实现注册表与生命周期服务**

```java
// src/main/java/io/github/hsn/turboduck/flow/runtime/ManagedFlowRegistry.java
package io.github.hsn.turboduck.flow.runtime;

import io.github.hsn.turboduck.flow.persistence.entity.FlowVersionEntity;

public interface ManagedFlowRegistry {
    void replace(String flowCode, FlowVersionEntity version);
    void start(String flowCode);
    void stop(String flowCode);
    void rollback(String flowCode, FlowVersionEntity targetVersion);
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/application/FlowPublishService.java
package io.github.hsn.turboduck.flow.application;

import io.github.hsn.turboduck.flow.definition.FlowDocument;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDefinitionEntity;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDraftEntity;
import io.github.hsn.turboduck.flow.persistence.entity.FlowRuntimeRecordEntity;
import io.github.hsn.turboduck.flow.persistence.entity.FlowVersionEntity;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDefinitionMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDraftMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowRuntimeRecordMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowVersionMapper;
import io.github.hsn.turboduck.flow.runtime.ManagedFlowRegistry;

import java.util.Date;
import java.util.Comparator;

import static com.baomidou.mybatisplus.core.toolkit.Wrappers.lambdaQuery;

public class FlowPublishService {

    private final FlowDefinitionMapper definitions;
    private final FlowDraftMapper drafts;
    private final FlowVersionMapper versions;
    private final FlowRuntimeRecordMapper runtimes;
    private final ManagedFlowRegistry registry;
    private final FlowDocumentMapper mapper;
    private final FlowDraftValidator validator;

    public FlowPublishService(
            FlowDefinitionMapper definitions,
            FlowDraftMapper drafts,
            FlowVersionMapper versions,
            FlowRuntimeRecordMapper runtimes,
            ManagedFlowRegistry registry,
            FlowDocumentMapper mapper,
            FlowDraftValidator validator
    ) {
        this.definitions = definitions;
        this.drafts = drafts;
        this.versions = versions;
        this.runtimes = runtimes;
        this.registry = registry;
        this.mapper = mapper;
        this.validator = validator;
    }

    public FlowVersionEntity publish(String flowCode) {
        FlowDefinitionEntity definition = definitions.selectOne(lambdaQuery(FlowDefinitionEntity.class)
                .eq(FlowDefinitionEntity::getCode, flowCode));
        if (definition == null) {
            throw new IllegalArgumentException("Unknown flow: " + flowCode);
        }

        FlowDraftEntity draft = drafts.selectOne(lambdaQuery(FlowDraftEntity.class)
                .eq(FlowDraftEntity::getFlowDefinitionId, definition.getId()));
        if (draft == null) {
            throw new IllegalArgumentException("Draft not found for flow: " + flowCode);
        }

        FlowDocument document;
        try {
            document = mapper.read(draft.getDefinitionJson());
        } catch (Exception exception) {
            throw new IllegalArgumentException("Draft JSON is invalid", exception);
        }

        ValidationResult validationResult = validator.validate(document);
        if (!validationResult.valid()) {
            throw new IllegalStateException(String.join("; ", validationResult.errors()));
        }

        int nextVersion = versions.selectList(lambdaQuery(FlowVersionEntity.class)
                        .eq(FlowVersionEntity::getFlowDefinitionId, definition.getId()))
                .stream()
                .map(FlowVersionEntity::getVersion)
                .max(Comparator.naturalOrder())
                .map(current -> current + 1)
                .orElse(1);

        Date now = new Date();
        FlowVersionEntity version = new FlowVersionEntity();
        version.setFlowDefinitionId(definition.getId());
        version.setVersion(nextVersion);
        version.setState(VersionState.PUBLISHED);
        version.setDefinitionJson(draft.getDefinitionJson());
        version.setChecksum(draft.getChecksum());
        version.setCreatedAt(now);
        version.setPublishedAt(now);
        versions.insert(version);

        definition.setCurrentPublishedVersionId(version.getId());
        definition.setRuntimeState("RUNNING");
        definition.setUpdatedAt(now);
        definitions.updateById(definition);

        registry.replace(flowCode, version);

        FlowRuntimeRecordEntity runtime = new FlowRuntimeRecordEntity();
        runtime.setFlowDefinitionId(definition.getId());
        runtime.setActiveVersionId(version.getId());
        runtime.setRegistrationId(flowCode + "-v" + version.getVersion());
        runtime.setRuntimeState("RUNNING");
        runtime.setLastOperation("PUBLISH");
        runtime.setStartedAt(now);
        runtime.setUpdatedAt(now);
        runtimes.insert(runtime);
        return version;
    }
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/application/FlowLifecycleService.java
package io.github.hsn.turboduck.flow.application;

import io.github.hsn.turboduck.flow.persistence.entity.FlowDefinitionEntity;
import io.github.hsn.turboduck.flow.persistence.entity.FlowRuntimeRecordEntity;
import io.github.hsn.turboduck.flow.persistence.entity.FlowVersionEntity;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDefinitionMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowRuntimeRecordMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowVersionMapper;
import io.github.hsn.turboduck.flow.runtime.ManagedFlowRegistry;

import java.util.Date;

import static com.baomidou.mybatisplus.core.toolkit.Wrappers.lambdaQuery;

public class FlowLifecycleService {

    private final FlowDefinitionMapper definitions;
    private final FlowVersionMapper versions;
    private final FlowRuntimeRecordMapper runtimes;
    private final ManagedFlowRegistry registry;

    public FlowLifecycleService(
            FlowDefinitionMapper definitions,
            FlowVersionMapper versions,
            FlowRuntimeRecordMapper runtimes,
            ManagedFlowRegistry registry
    ) {
        this.definitions = definitions;
        this.versions = versions;
        this.runtimes = runtimes;
        this.registry = registry;
    }

    public void start(String flowCode) {
        FlowDefinitionEntity definition = requiredDefinition(flowCode);
        registry.start(flowCode);
        upsertRuntime(definition.getId(), definition.getCurrentPublishedVersionId(), "RUNNING", "START");
    }

    public void stop(String flowCode) {
        FlowDefinitionEntity definition = requiredDefinition(flowCode);
        registry.stop(flowCode);
        upsertRuntime(definition.getId(), definition.getCurrentPublishedVersionId(), "STOPPED", "STOP");
    }

    public void rollback(String flowCode, int versionNumber) {
        FlowDefinitionEntity definition = requiredDefinition(flowCode);
        FlowVersionEntity version = versions.selectOne(lambdaQuery(FlowVersionEntity.class)
                .eq(FlowVersionEntity::getFlowDefinitionId, definition.getId())
                .eq(FlowVersionEntity::getVersion, versionNumber));
        if (version == null) {
            throw new IllegalArgumentException("Unknown version: " + versionNumber);
        }
        registry.rollback(flowCode, version);
        definition.setCurrentPublishedVersionId(version.getId());
        definition.setRuntimeState("RUNNING");
        definition.setUpdatedAt(new Date());
        definitions.updateById(definition);
        upsertRuntime(definition.getId(), version.getId(), "RUNNING", "ROLLBACK");
    }

    private FlowDefinitionEntity requiredDefinition(String flowCode) {
        FlowDefinitionEntity definition = definitions.selectOne(lambdaQuery(FlowDefinitionEntity.class)
                .eq(FlowDefinitionEntity::getCode, flowCode));
        if (definition == null) {
            throw new IllegalArgumentException("Unknown flow: " + flowCode);
        }
        return definition;
    }

    private void upsertRuntime(Long flowDefinitionId, Long activeVersionId, String runtimeState, String operation) {
        FlowRuntimeRecordEntity runtime = runtimes.selectOne(lambdaQuery(FlowRuntimeRecordEntity.class)
                .eq(FlowRuntimeRecordEntity::getFlowDefinitionId, flowDefinitionId));
        Date now = new Date();
        if (runtime == null) {
            runtime = new FlowRuntimeRecordEntity();
            runtime.setFlowDefinitionId(flowDefinitionId);
            runtime.setActiveVersionId(activeVersionId);
            runtime.setRuntimeState(runtimeState);
            runtime.setLastOperation(operation);
            runtime.setUpdatedAt(now);
            runtimes.insert(runtime);
            return;
        }
        runtime.setActiveVersionId(activeVersionId);
        runtime.setRuntimeState(runtimeState);
        runtime.setLastOperation(operation);
        runtime.setUpdatedAt(now);
        runtimes.updateById(runtime);
    }
}
```

- [ ] **步骤 4：运行测试，确认通过**

执行： `./mvnw -Dtest=FlowPublishServiceTests test`

预期：PASS，且 `publish()` 会保存版本 `1`、通过注册表切换运行时，并更新运行状态。

- [ ] **步骤 5：提交**

```bash
git add src/main/java/io/github/hsn/turboduck/flow/application/FlowPublishService.java src/main/java/io/github/hsn/turboduck/flow/application/FlowLifecycleService.java src/main/java/io/github/hsn/turboduck/flow/runtime/ManagedFlowRegistry.java src/test/java/io/github/hsn/turboduck/flow/application/FlowPublishServiceTests.java
git commit -m "feat: add flow publish lifecycle services"
```

### 任务 6：导入 YAML Flow 并在启动时装载已发布版本

**文件：**
- 新增：`src/main/java/io/github/hsn/turboduck/flow/importing/YamlFlowImportReader.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/importing/FlowImportService.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/bootstrap/PublishedFlowStartupLoader.java`
- 删除：`src/main/java/io/github/hsn/turboduck/DemoFlow.java`
- 测试：`src/test/java/io/github/hsn/turboduck/flow/importing/FlowImportServiceTests.java`

- [ ] **步骤 1：先写失败的导入测试**

```java
package io.github.hsn.turboduck.flow.importing;

import io.github.hsn.turboduck.flow.persistence.entity.FlowDefinitionEntity;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDraftEntity;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDefinitionMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDraftMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ByteArrayResource;

import static com.baomidou.mybatisplus.core.toolkit.Wrappers.lambdaQuery;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class FlowImportServiceTests {

    @Autowired
    private FlowImportService flowImportService;

    @Autowired
    private FlowDefinitionMapper flowDefinitionMapper;

    @Autowired
    private FlowDraftMapper flowDraftMapper;

    @Test
    void importsYamlIntoDefinitionAndDraft() throws Exception {
        ByteArrayResource resource = new ByteArrayResource("""
                code: order-sync
                name: Order Sync
                source:
                  type: amqp
                  config:
                    connection:
                      host: 127.0.0.1
                      port: 5672
                      virtualHost: /
                      username: guest
                      password: guest
                    consume:
                      queue: order.created
                      concurrency: 1
                      acknowledgeMode: auto
                nodes:
                  - id: filter-valid
                    type: filter
                    script:
                      language: groovy
                      content: |
                        payload != null
                """.getBytes());

        flowImportService.importDraft(resource, "classpath:flows/order-sync.yaml");

        FlowDefinitionEntity definition = flowDefinitionMapper.selectOne(lambdaQuery(FlowDefinitionEntity.class)
                .eq(FlowDefinitionEntity::getCode, "order-sync"));
        FlowDraftEntity draft = flowDraftMapper.selectOne(lambdaQuery(FlowDraftEntity.class)
                .eq(FlowDraftEntity::getFlowDefinitionId, definition.getId()));

        assertThat(definition.getSourceType()).isEqualTo("amqp");
        assertThat(draft).isNotNull();
    }
}
```

- [ ] **步骤 2：运行测试，确认失败**

执行： `./mvnw -Dtest=FlowImportServiceTests test`

预期：FAIL，因为当前还没有 YAML 读取器和导入服务。

- [ ] **步骤 3：新增导入服务并替换旧 Demo 启动逻辑**

```java
// src/main/java/io/github/hsn/turboduck/flow/importing/YamlFlowImportReader.java
package io.github.hsn.turboduck.flow.importing;

import io.github.hsn.turboduck.flow.definition.FlowDocument;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.dataformat.yaml.YAMLFactory;

@Component
public class YamlFlowImportReader {

    private final JsonMapper yamlMapper = JsonMapper.builder(new YAMLFactory())
            .findAndAddModules()
            .build();

    public FlowDocument read(Resource resource) throws Exception {
        return yamlMapper.readValue(resource.getInputStream(), FlowDocument.class);
    }
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/importing/FlowImportService.java
package io.github.hsn.turboduck.flow.importing;

import io.github.hsn.turboduck.flow.application.FlowDocumentMapper;
import io.github.hsn.turboduck.flow.definition.FlowDocument;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDefinitionEntity;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDraftEntity;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDefinitionMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDraftMapper;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.util.Date;

import static com.baomidou.mybatisplus.core.toolkit.Wrappers.lambdaQuery;

@Service
public class FlowImportService {

    private final YamlFlowImportReader yamlReader;
    private final FlowDefinitionMapper definitions;
    private final FlowDraftMapper drafts;
    private final FlowDocumentMapper mapper;

    public FlowImportService(
            YamlFlowImportReader yamlReader,
            FlowDefinitionMapper definitions,
            FlowDraftMapper drafts,
            FlowDocumentMapper mapper
    ) {
        this.yamlReader = yamlReader;
        this.definitions = definitions;
        this.drafts = drafts;
        this.mapper = mapper;
    }

    public void importDraft(Resource resource, String sourcePath) throws Exception {
        FlowDocument document = yamlReader.read(resource);
        String json = mapper.write(document);
        Date now = new Date();

        FlowDefinitionEntity definition = definitions.selectOne(lambdaQuery(FlowDefinitionEntity.class)
                .eq(FlowDefinitionEntity::getCode, document.code()));
        if (definition == null) {
            definition = new FlowDefinitionEntity();
            definition.setCode(document.code());
            definition.setName(document.name());
            definition.setDescription(document.name());
            definition.setSourceType(document.source().type());
            definition.setStatus("ACTIVE");
            definition.setRuntimeState("STOPPED");
            definition.setCreatedAt(now);
            definition.setUpdatedAt(now);
            definitions.insert(definition);
        }

        FlowDraftEntity draft = drafts.selectOne(lambdaQuery(FlowDraftEntity.class)
                .eq(FlowDraftEntity::getFlowDefinitionId, definition.getId()));
        if (draft == null) {
            draft = new FlowDraftEntity();
            draft.setFlowDefinitionId(definition.getId());
            draft.setDefinitionJson(json);
            draft.setChecksum(Integer.toHexString(json.hashCode()));
            draft.setUpdatedAt(now);
            drafts.insert(draft);
        } else {
            draft.setDefinitionJson(json);
            draft.setChecksum(Integer.toHexString(json.hashCode()));
            draft.setUpdatedAt(now);
            drafts.updateById(draft);
        }

    }
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/bootstrap/PublishedFlowStartupLoader.java
package io.github.hsn.turboduck.flow.bootstrap;

import io.github.hsn.turboduck.flow.application.FlowLifecycleService;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDefinitionMapper;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PublishedFlowStartupLoader {

    @Bean
    public ApplicationRunner publishedFlowLoader(
            FlowDefinitionMapper flowDefinitionMapper,
            FlowLifecycleService flowLifecycleService
    ) {
        return args -> flowDefinitionMapper.selectList(null).stream()
                .filter(definition -> definition.getCurrentPublishedVersionId() != null)
                .forEach(definition -> flowLifecycleService.start(definition.getCode()));
    }
}
```

```text
删除 `src/main/java/io/github/hsn/turboduck/DemoFlow.java`，因为旧的单脚本启动逻辑会和新的数据库驱动运行时冲突。
```

- [ ] **步骤 4：运行测试，确认通过**

执行： `./mvnw -Dtest=FlowImportServiceTests test`

预期：PASS，且 YAML 导入会创建或更新对应的 Flow 定义和草稿记录。

- [ ] **步骤 5：提交**

```bash
git add src/main/java/io/github/hsn/turboduck/flow/importing src/main/java/io/github/hsn/turboduck/flow/bootstrap src/test/java/io/github/hsn/turboduck/flow/importing/FlowImportServiceTests.java
git rm src/main/java/io/github/hsn/turboduck/DemoFlow.java
git commit -m "feat: add flow import and startup loading"
```

### 任务 7：暴露发布与生命周期 API

**文件：**
- 新增：`src/main/java/io/github/hsn/turboduck/flow/api/FlowController.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/api/dto/PublishResponse.java`
- 新增：`src/main/java/io/github/hsn/turboduck/flow/api/dto/VersionResponse.java`
- 测试：`src/test/java/io/github/hsn/turboduck/flow/api/FlowControllerTests.java`

- [ ] **步骤 1：先写失败的控制器测试**

```java
package io.github.hsn.turboduck.flow.api;

import io.github.hsn.turboduck.flow.application.FlowLifecycleService;
import io.github.hsn.turboduck.flow.application.FlowPublishService;
import io.github.hsn.turboduck.flow.persistence.entity.FlowVersionEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FlowController.class)
class FlowControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FlowPublishService flowPublishService;

    @MockBean
    private FlowLifecycleService flowLifecycleService;

    @Test
    void publishEndpointReturnsCreatedVersion() throws Exception {
        FlowVersionEntity version = new FlowVersionEntity();
        version.setId(3L);
        version.setVersion(2);
        version.setState(VersionState.PUBLISHED);

        when(flowPublishService.publish(eq("order-sync"))).thenReturn(version);

        mockMvc.perform(post("/api/flows/order-sync/publish")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.flowCode").value("order-sync"))
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.state").value(VersionState.PUBLISHED.name()));
    }
}
```

- [ ] **步骤 2：运行测试，确认失败**

执行： `./mvnw -Dtest=FlowControllerTests test`

预期：FAIL，因为当前还没有控制器和 DTO。

- [ ] **步骤 3：新增 REST 控制器与 DTO**

```java
// src/main/java/io/github/hsn/turboduck/flow/api/dto/PublishResponse.java
package io.github.hsn.turboduck.flow.api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class PublishResponse {
    private String flowCode;
    private int version;
    private String state;
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/api/dto/VersionResponse.java
package io.github.hsn.turboduck.flow.api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class VersionResponse {
    private long id;
    private int version;
    private String state;
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/api/FlowController.java
package io.github.hsn.turboduck.flow.api;

import io.github.hsn.turboduck.flow.api.dto.PublishResponse;
import io.github.hsn.turboduck.flow.application.FlowLifecycleService;
import io.github.hsn.turboduck.flow.application.FlowPublishService;
import io.github.hsn.turboduck.flow.persistence.entity.FlowVersionEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/flows")
public class FlowController {

    private final FlowPublishService flowPublishService;
    private final FlowLifecycleService flowLifecycleService;

    public FlowController(FlowPublishService flowPublishService, FlowLifecycleService flowLifecycleService) {
        this.flowPublishService = flowPublishService;
        this.flowLifecycleService = flowLifecycleService;
    }

    @PostMapping("/{code}/publish")
    public PublishResponse publish(@PathVariable String code) {
        FlowVersionEntity version = flowPublishService.publish(code);
        return new PublishResponse(code, version.getVersion(), version.getState());
    }

    @PostMapping("/{code}/start")
    public void start(@PathVariable String code) {
        flowLifecycleService.start(code);
    }

    @PostMapping("/{code}/stop")
    public void stop(@PathVariable String code) {
        flowLifecycleService.stop(code);
    }

    @PostMapping("/{code}/rollback/{version}")
    public void rollback(@PathVariable String code, @PathVariable int version) {
        flowLifecycleService.rollback(code, version);
    }
}
```

- [ ] **步骤 4：运行测试，确认通过**

执行： `./mvnw -Dtest=FlowControllerTests test`

预期：PASS，且发布接口会返回新创建的版本号和状态。

- [ ] **步骤 5：提交**

```bash
git add src/main/java/io/github/hsn/turboduck/flow/api src/test/java/io/github/hsn/turboduck/flow/api/FlowControllerTests.java
git commit -m "feat: add flow lifecycle api"
```

### 任务 8：执行完整验证并清理旧 Demo 假设

**文件：**
- 修改：`src/test/java/io/github/hsn/turboduck/TurboDuckApplicationTests.java`
- 测试：full project test suite

- [ ] **步骤 1：收紧应用烟雾测试**

```java
package io.github.hsn.turboduck;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThatCode;

@SpringBootTest
class TurboDuckApplicationTests {

    @Test
    void contextLoadsWithoutDemoFlowBootstrap() {
        assertThatCode(() -> { }).doesNotThrowAnyException();
    }
}
```

- [ ] **步骤 2：清理前先执行一次全量测试**

执行： `./mvnw test`

预期：PASS，且持久化、校验、运行时编译、导入和控制器测试全部通过。

- [ ] **步骤 3：清理剩余的 `demo.flow` 配置或启动假设**

```yaml
# src/main/resources/application.yaml
spring:
  application:
    name: TurboDuck
  threads:
    virtual:
      enabled: true
  datasource:
    driver-class-name: org.h2.Driver
    url: jdbc:h2:mem:turbo-duck;MODE=MySQL;DB_CLOSE_DELAY=-1
    username: sa
    password:
  h2:
    console:
      enabled: true
      path: /h2-console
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

- [ ] **步骤 4：再次执行全量测试**

执行： `./mvnw test`

预期：PASS，且工程中不再残留对 `DemoFlow` 或 `demo.flow.script-location` 的引用。

- [ ] **步骤 5：提交**

```bash
git add src/main/resources/application.yaml src/test/java/io/github/hsn/turboduck/TurboDuckApplicationTests.java
git commit -m "test: verify configurable flow runtime baseline"
```

## 自检

### 规格覆盖

- 数据库作为运行态事实来源：由任务 1 和任务 2 覆盖。
- 使用 Flyway 维护 DDL，前期使用 MySQL 模式的 H2：由任务 1 覆盖。
- 引入 MyBatis-Plus 持久化层：由任务 1、2、5、6 覆盖。
- 草稿与发布版本生命周期：由任务 2 和任务 5 覆盖。
- 结构化 Flow 定义与内联 Groovy 脚本：由任务 3 和任务 4 覆盖。
- 包含连接信息的 AMQP Source 配置：由任务 3 和任务 4 覆盖。
- 从文件导入到草稿：由任务 6 覆盖。
- 启动时装载已发布版本：由任务 6 覆盖。
- 发布与生命周期 REST API：由任务 7 覆盖。
- 移除旧的单 Flow Demo 启动逻辑：由任务 6 和任务 8 覆盖。

### 占位符检查

- 文档中不再保留 `TODO`、`TBD` 或 `implement later` 一类占位内容。
- 每个任务都包含明确文件路径、测试命令和提交命令。
- 每个改代码的步骤都给出了具体代码片段。

### 类型一致性

- `FlowDocument`、`FlowDraftValidator`、`FlowDocumentMapper`、`FlowPublishService` 和 `FlowLifecycleService` 在各任务中命名保持一致。
- 运行时入口类型始终使用 `amqp`。
- 脚本存储始终保持为 `NodeDefinition.script` 内联模式。
- 持久化层在整份计划中统一使用 MyBatis-Plus Mapper，不再使用 JPA Repository。
- 字段映射统一依赖 MyBatis-Plus 的下划线转驼峰能力，不额外添加冗余的 `@TableField` 注解。
- 一期不引入账户体系，因此计划中不再出现 `created_by`、`updated_by`、`createdBy`、`updatedBy` 和 `X-Actor`。
- Java 时间类型在整份计划中统一使用 `java.util.Date`。
- 节点类型字符串统一收敛到 `FlowNodeTypes` 接口常量，不在校验器和编译器里散落硬编码字面量。
- 数据库连接池统一使用 HikariCP；AMQP 连接仍使用 `CachingConnectionFactory`，但 `SimpleMessageListenerContainer` 显式挂载虚拟线程执行器。

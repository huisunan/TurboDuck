package io.github.hsn.turboduck.flow.application;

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
import io.github.hsn.turboduck.flow.runtime.ManagedFlowRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import static com.baomidou.mybatisplus.core.toolkit.Wrappers.lambdaQuery;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class FlowPublishServiceTests {

    private static final String FLOW_CODE = "order-publish";
    private static final String DRAFT_JSON = """
            {
              "code": "order-publish",
              "name": "Order Publish",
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
                    "concurrency": 1,
                    "acknowledgeMode": "auto"
                  }
                }
              },
              "nodes": []
            }
            """;

    @Autowired
    private FlowPublishService flowPublishService;

    @Autowired
    private FlowDefinitionMapper flowDefinitionMapper;

    @Autowired
    private FlowDraftMapper flowDraftMapper;

    @Autowired
    private FlowVersionMapper flowVersionMapper;

    @Autowired
    private FlowRuntimeRecordMapper flowRuntimeRecordMapper;

    @Autowired
    private TestManagedFlowRegistry managedFlowRegistry;

    @Test
    void publishFreezesDraftCreatesVersionAndStartsRuntime() {
        FlowDefinitionEntity definition = new FlowDefinitionEntity();
        definition.setCode(FLOW_CODE);
        definition.setName("Order Sync");
        definition.setDescription("Syncs order-created events");
        definition.setSourceType("amqp");
        definition.setStatus(FlowStatus.ACTIVE);
        definition.setRuntimeState(RuntimeState.STOPPED);
        flowDefinitionMapper.insert(definition);

        FlowDraftEntity draft = new FlowDraftEntity();
        draft.setFlowDefinitionId(definition.getId());
        draft.setDefinitionJson(DRAFT_JSON);
        draft.setChecksum("abc123");
        flowDraftMapper.insert(draft);

        FlowVersionEntity published = flowPublishService.publish(FLOW_CODE);

        FlowVersionEntity savedVersion = flowVersionMapper.selectOne(lambdaQuery(FlowVersionEntity.class)
                .eq(FlowVersionEntity::getFlowDefinitionId, definition.getId())
                .eq(FlowVersionEntity::getVersion, 1));
        FlowRuntimeRecordEntity savedRuntime = flowRuntimeRecordMapper.selectOne(lambdaQuery(FlowRuntimeRecordEntity.class)
                .eq(FlowRuntimeRecordEntity::getFlowDefinitionId, definition.getId()));
        FlowDefinitionEntity savedDefinition = flowDefinitionMapper.selectById(definition.getId());

        assertThat(published.getVersion()).isEqualTo(1);
        assertThat(savedVersion).isNotNull();
        assertThat(savedVersion.getState()).isEqualTo(VersionState.PUBLISHED);
        assertThat(savedRuntime).isNotNull();
        assertThat(savedRuntime.getRuntimeState()).isEqualTo(RuntimeState.RUNNING);
        assertThat(savedRuntime.getLastOperation()).isEqualTo(RuntimeOperation.PUBLISH);
        assertThat(savedDefinition.getCurrentPublishedVersionId()).isEqualTo(savedVersion.getId());
        assertThat(savedDefinition.getRuntimeState()).isEqualTo(RuntimeState.RUNNING);
        assertThat(managedFlowRegistry.getLastReplacedFlowCode()).isEqualTo(FLOW_CODE);
        assertThat(managedFlowRegistry.getLastReplacedVersionId()).isEqualTo(savedVersion.getId());
    }

    @TestConfiguration
    static class FlowPublishServiceTestConfiguration {

        @Bean
        TestManagedFlowRegistry testManagedFlowRegistry() {
            return new TestManagedFlowRegistry();
        }

        @Bean
        @Primary
        ManagedFlowRegistry testManagedFlowRegistryAdapter(TestManagedFlowRegistry registry) {
            return registry;
        }
    }

    static class TestManagedFlowRegistry implements ManagedFlowRegistry {

        private String lastReplacedFlowCode;

        private Long lastReplacedVersionId;

        @Override
        public void replace(String flowCode, FlowVersionEntity version) {
            this.lastReplacedFlowCode = flowCode;
            this.lastReplacedVersionId = version.getId();
        }

        @Override
        public void start(String flowCode) {
        }

        @Override
        public void stop(String flowCode) {
        }

        @Override
        public void rollback(String flowCode, FlowVersionEntity targetVersion) {
        }

        String getLastReplacedFlowCode() {
            return lastReplacedFlowCode;
        }

        Long getLastReplacedVersionId() {
            return lastReplacedVersionId;
        }
    }
}

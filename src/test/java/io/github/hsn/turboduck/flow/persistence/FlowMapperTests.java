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

    private static final String FLOW_CODE = "order-sync";
    private static final String FLOW_NAME = "Order Sync";
    private static final String FLOW_DESCRIPTION = "Syncs order-created events";
    private static final String SOURCE_TYPE = "amqp";
    private static final String DEFINITION_JSON = "{\"code\":\"order-sync\"}";
    private static final String CHECKSUM = "abc123";
    private static final String REGISTRATION_ID = "order-sync-v1";
    private static final int VERSION_NUMBER = 1;
    private static final Date PUBLISHED_AT = new Date(1_775_534_400_000L);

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
        definition.setCode(FLOW_CODE);
        definition.setName(FLOW_NAME);
        definition.setDescription(FLOW_DESCRIPTION);
        definition.setSourceType(SOURCE_TYPE);
        definition.setStatus(FlowStatus.ACTIVE);
        definition.setRuntimeState(RuntimeState.STOPPED);
        flowDefinitionMapper.insert(definition);

        FlowDraftEntity draft = new FlowDraftEntity();
        draft.setFlowDefinitionId(definition.getId());
        draft.setDefinitionJson(DEFINITION_JSON);
        draft.setChecksum(CHECKSUM);
        flowDraftMapper.insert(draft);

        FlowVersionEntity version = new FlowVersionEntity();
        version.setFlowDefinitionId(definition.getId());
        version.setVersion(VERSION_NUMBER);
        version.setState(VersionState.PUBLISHED);
        version.setDefinitionJson(DEFINITION_JSON);
        version.setChecksum(CHECKSUM);
        version.setPublishedAt(PUBLISHED_AT);
        flowVersionMapper.insert(version);

        FlowRuntimeRecordEntity runtime = new FlowRuntimeRecordEntity();
        runtime.setFlowDefinitionId(definition.getId());
        runtime.setActiveVersionId(version.getId());
        runtime.setRegistrationId(REGISTRATION_ID);
        runtime.setRuntimeState(RuntimeState.RUNNING);
        runtime.setLastOperation(RuntimeOperation.PUBLISH);
        runtime.setStartedAt(PUBLISHED_AT);
        flowRuntimeRecordMapper.insert(runtime);

        FlowDefinitionEntity savedDefinition = flowDefinitionMapper.selectOne(lambdaQuery(FlowDefinitionEntity.class)
                .eq(FlowDefinitionEntity::getCode, FLOW_CODE));
        FlowDraftEntity savedDraft = flowDraftMapper.selectOne(lambdaQuery(FlowDraftEntity.class)
                .eq(FlowDraftEntity::getFlowDefinitionId, definition.getId()));
        FlowVersionEntity savedVersion = flowVersionMapper.selectOne(lambdaQuery(FlowVersionEntity.class)
                .eq(FlowVersionEntity::getFlowDefinitionId, definition.getId())
                .eq(FlowVersionEntity::getVersion, VERSION_NUMBER));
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

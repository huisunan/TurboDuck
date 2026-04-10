package io.github.hsn.turboduck.flow.application;

import io.github.hsn.turboduck.flow.definition.FlowDocument;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDefinitionEntity;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDraftEntity;
import io.github.hsn.turboduck.flow.persistence.entity.FlowRuntimeRecordEntity;
import io.github.hsn.turboduck.flow.persistence.entity.FlowVersionEntity;
import io.github.hsn.turboduck.flow.persistence.enums.RuntimeOperation;
import io.github.hsn.turboduck.flow.persistence.enums.RuntimeState;
import io.github.hsn.turboduck.flow.persistence.enums.VersionState;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDefinitionMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDraftMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowRuntimeRecordMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowVersionMapper;
import io.github.hsn.turboduck.flow.runtime.ManagedFlowRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.Date;

import static com.baomidou.mybatisplus.core.toolkit.Wrappers.lambdaQuery;

@Slf4j
@Service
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
        log.debug("publishing flow, flowCode={}", flowCode);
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
        if (!validationResult.isValid()) {
            throw new IllegalStateException(String.join("; ", validationResult.getErrors()));
        }
        log.debug("flow draft validation passed, flowCode={}", flowCode);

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
        log.info(
                "published flow version created, flowCode={}, version={}, versionId={}",
                flowCode,
                version.getVersion(),
                version.getId()
        );

        definition.setCurrentPublishedVersionId(version.getId());
        definition.setRuntimeState(RuntimeState.RUNNING);
        definition.setUpdatedAt(now);
        definitions.updateById(definition);

        registry.replace(flowCode, version);
        upsertRuntime(definition, version, now, flowCode);
        log.info(
                "flow publish completed, flowCode={}, version={}, registrationId={}",
                flowCode,
                version.getVersion(),
                flowCode + "-v" + version.getVersion()
        );
        return version;
    }

    private void upsertRuntime(FlowDefinitionEntity definition, FlowVersionEntity version, Date now, String flowCode) {
        FlowRuntimeRecordEntity runtime = runtimes.selectOne(lambdaQuery(FlowRuntimeRecordEntity.class)
                .eq(FlowRuntimeRecordEntity::getFlowDefinitionId, definition.getId()));
        if (runtime == null) {
            runtime = new FlowRuntimeRecordEntity();
            runtime.setFlowDefinitionId(definition.getId());
            runtime.setActiveVersionId(version.getId());
            runtime.setRegistrationId(flowCode + "-v" + version.getVersion());
            runtime.setRuntimeState(RuntimeState.RUNNING);
            runtime.setLastOperation(RuntimeOperation.PUBLISH);
            runtime.setStartedAt(now);
            runtime.setUpdatedAt(now);
            runtimes.insert(runtime);
            return;
        }

        runtime.setActiveVersionId(version.getId());
        runtime.setRegistrationId(flowCode + "-v" + version.getVersion());
        runtime.setRuntimeState(RuntimeState.RUNNING);
        runtime.setLastOperation(RuntimeOperation.PUBLISH);
        runtime.setStartedAt(now);
        runtime.setUpdatedAt(now);
        runtimes.updateById(runtime);
    }
}

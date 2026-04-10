package io.github.hsn.turboduck.flow.application;

import io.github.hsn.turboduck.flow.persistence.entity.FlowDefinitionEntity;
import io.github.hsn.turboduck.flow.persistence.entity.FlowRuntimeRecordEntity;
import io.github.hsn.turboduck.flow.persistence.entity.FlowVersionEntity;
import io.github.hsn.turboduck.flow.persistence.enums.RuntimeOperation;
import io.github.hsn.turboduck.flow.persistence.enums.RuntimeState;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDefinitionMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowRuntimeRecordMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowVersionMapper;
import io.github.hsn.turboduck.flow.persistence.repository.FlowDefinitionRepository;
import io.github.hsn.turboduck.flow.runtime.ManagedFlowRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Date;

import static com.baomidou.mybatisplus.core.toolkit.Wrappers.lambdaQuery;

@Slf4j
@Service
@RequiredArgsConstructor
public class FlowLifecycleService {


    private final FlowDefinitionRepository flowDefinitionRepository;

    private final FlowVersionMapper versions;

    private final FlowRuntimeRecordMapper runtimes;

    private final ManagedFlowRegistry registry;


    /**
     * 启动指定流程当前已发布的版本，并持久化对应的运行时状态。
     */
    public void start(String flowCode) {
        log.debug("starting flow, flowCode={}", flowCode);
        FlowDefinitionEntity definition = requiredDefinition(flowCode);
        registry.start(flowCode);
        updateDefinitionState(definition, RuntimeState.RUNNING);
        upsertRuntime(definition.getId(), definition.getCurrentPublishedVersionId(), RuntimeState.RUNNING, RuntimeOperation.START);
        log.info("flow started, flowCode={}, publishedVersionId={}", flowCode, definition.getCurrentPublishedVersionId());
    }

    /**
     * 停止正在运行的流程实例，并持久化对应的运行时状态。
     */
    public void stop(String flowCode) {
        log.debug("stopping flow, flowCode={}", flowCode);
        FlowDefinitionEntity definition = requiredDefinition(flowCode);
        registry.stop(flowCode);
        updateDefinitionState(definition, RuntimeState.STOPPED);
        upsertRuntime(definition.getId(), definition.getCurrentPublishedVersionId(), RuntimeState.STOPPED, RuntimeOperation.STOP);
        log.info("flow stopped, flowCode={}, publishedVersionId={}", flowCode, definition.getCurrentPublishedVersionId());
    }

    /**
     * 将当前生效的已发布版本切换到指定历史版本，并以该版本恢复运行时状态。
     */
    public void rollback(String flowCode, int versionNumber) {
        log.debug("rolling back flow, flowCode={}, targetVersion={}", flowCode, versionNumber);
        FlowDefinitionEntity definition = requiredDefinition(flowCode);
        FlowVersionEntity version = versions.selectOne(lambdaQuery(FlowVersionEntity.class)
                .eq(FlowVersionEntity::getFlowDefinitionId, definition.getId())
                .eq(FlowVersionEntity::getVersion, versionNumber));
        if (version == null) {
            throw new IllegalArgumentException("Unknown version: " + versionNumber);
        }

        registry.rollback(flowCode, version);
        definition.setCurrentPublishedVersionId(version.getId());
        updateDefinitionState(definition, RuntimeState.RUNNING);
        upsertRuntime(definition.getId(), version.getId(), RuntimeState.RUNNING, RuntimeOperation.ROLLBACK);
        log.info("flow rolled back, flowCode={}, version={}, versionId={}", flowCode, versionNumber, version.getId());
    }

    /**
     * 按 flowCode 加载流程定义；如果流程不存在则立即失败。
     */
    private FlowDefinitionEntity requiredDefinition(String flowCode) {
        FlowDefinitionEntity definition = flowDefinitionRepository.lambdaQuery()
                .eq(FlowDefinitionEntity::getCode, flowCode)
                .one();
        if (definition == null) {
            throw new IllegalArgumentException("Unknown flow: " + flowCode);
        }
        return definition;
    }

    /**
     * 将最新的运行时状态回写到流程定义记录。
     */
    private void updateDefinitionState(FlowDefinitionEntity definition, RuntimeState runtimeState) {
        definition.setRuntimeState(runtimeState);
        definition.setUpdatedAt(new Date());

        flowDefinitionRepository.updateById(definition);
    }

    /**
     * 在生命周期操作完成后创建或更新该流程的运行时快照记录。
     */
    private void upsertRuntime(
            Long flowDefinitionId,
            Long activeVersionId,
            RuntimeState runtimeState,
            RuntimeOperation operation
    ) {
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
            if (RuntimeState.RUNNING.equals(runtimeState)) {
                runtime.setStartedAt(now);
            }
            runtimes.insert(runtime);
            return;
        }

        runtime.setActiveVersionId(activeVersionId);
        runtime.setRuntimeState(runtimeState);
        runtime.setLastOperation(operation);
        runtime.setUpdatedAt(now);
        if (RuntimeState.RUNNING.equals(runtimeState)) {
            runtime.setStartedAt(now);
        }
        runtimes.updateById(runtime);
    }
}

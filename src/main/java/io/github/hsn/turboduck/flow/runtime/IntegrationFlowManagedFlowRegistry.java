package io.github.hsn.turboduck.flow.runtime;

import io.github.hsn.turboduck.flow.application.FlowDocumentMapper;
import io.github.hsn.turboduck.flow.definition.FlowDocument;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDefinitionEntity;
import io.github.hsn.turboduck.flow.persistence.entity.FlowVersionEntity;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDefinitionMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowVersionMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.integration.dsl.IntegrationFlow;
import org.springframework.integration.dsl.context.IntegrationFlowContext;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.baomidou.mybatisplus.core.toolkit.Wrappers.lambdaQuery;

@Slf4j
public class IntegrationFlowManagedFlowRegistry implements ManagedFlowRegistry {

    private final IntegrationFlowContext integrationFlowContext;

    private final FlowDefinitionMapper flowDefinitionMapper;

    private final FlowVersionMapper flowVersionMapper;

    private final FlowDocumentMapper flowDocumentMapper;

    private final PublishedFlowCompiler publishedFlowCompiler;

    private final Map<String, String> registrationIds = new ConcurrentHashMap<>();

    public IntegrationFlowManagedFlowRegistry(
            IntegrationFlowContext integrationFlowContext,
            FlowDefinitionMapper flowDefinitionMapper,
            FlowVersionMapper flowVersionMapper,
            FlowDocumentMapper flowDocumentMapper,
            PublishedFlowCompiler publishedFlowCompiler
    ) {
        this.integrationFlowContext = integrationFlowContext;
        this.flowDefinitionMapper = flowDefinitionMapper;
        this.flowVersionMapper = flowVersionMapper;
        this.flowDocumentMapper = flowDocumentMapper;
        this.publishedFlowCompiler = publishedFlowCompiler;
    }

    @Override
    public synchronized void replace(String flowCode, FlowVersionEntity version) {
        registerAndStart(flowCode, version);
    }

    @Override
    public synchronized void start(String flowCode) {
        IntegrationFlowContext.IntegrationFlowRegistration existing = currentRegistration(flowCode);
        if (existing != null) {
            existing.start();
            return;
        }
        registerAndStart(flowCode, requiredPublishedVersion(flowCode));
    }

    @Override
    public synchronized void stop(String flowCode) {
        IntegrationFlowContext.IntegrationFlowRegistration existing = currentRegistration(flowCode);
        if (existing != null) {
            existing.stop();
        }
    }

    @Override
    public synchronized void rollback(String flowCode, FlowVersionEntity targetVersion) {
        registerAndStart(flowCode, targetVersion);
    }

    private void registerAndStart(String flowCode, FlowVersionEntity version) {
        removeExisting(flowCode);

        FlowDocument document = readDocument(version.getDefinitionJson());
        IntegrationFlow integrationFlow = publishedFlowCompiler.compile(document);
        String registrationId = registrationId(flowCode, version.getVersion());
        log.debug(
                "registering integration flow, flowCode={}, version={}, registrationId={}",
                flowCode,
                version.getVersion(),
                registrationId
        );
        IntegrationFlowContext.IntegrationFlowRegistration registration = integrationFlowContext.registration(integrationFlow)
                .id(registrationId)
                .autoStartup(false)
                .register();

        registrationIds.put(flowCode, registrationId);
        registration.start();
        log.info(
                "integration flow started, flowCode={}, version={}, registrationId={}",
                flowCode,
                version.getVersion(),
                registrationId
        );
    }

    private FlowVersionEntity requiredPublishedVersion(String flowCode) {
        FlowDefinitionEntity definition = flowDefinitionMapper.selectOne(lambdaQuery(FlowDefinitionEntity.class)
                .eq(FlowDefinitionEntity::getCode, flowCode));
        if (definition == null) {
            throw new IllegalArgumentException("Unknown flow: " + flowCode);
        }
        if (definition.getCurrentPublishedVersionId() == null) {
            throw new IllegalStateException("No published version for flow: " + flowCode);
        }

        FlowVersionEntity version = flowVersionMapper.selectById(definition.getCurrentPublishedVersionId());
        if (version == null) {
            throw new IllegalStateException("Published version missing for flow: " + flowCode);
        }
        return version;
    }

    private FlowDocument readDocument(String definitionJson) {
        try {
            return flowDocumentMapper.read(definitionJson);
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to read published flow document", exception);
        }
    }

    private void removeExisting(String flowCode) {
        String registrationId = findRegistrationId(flowCode);
        if (registrationId == null) {
            return;
        }
        integrationFlowContext.remove(registrationId);
        registrationIds.remove(flowCode);
    }

    private IntegrationFlowContext.IntegrationFlowRegistration currentRegistration(String flowCode) {
        String registrationId = findRegistrationId(flowCode);
        return registrationId == null ? null : integrationFlowContext.getRegistrationById(registrationId);
    }

    private String findRegistrationId(String flowCode) {
        String registrationId = registrationIds.get(flowCode);
        if (registrationId != null) {
            return registrationId;
        }

        String prefix = flowCode + "-v";
        return integrationFlowContext.getRegistry().keySet().stream()
                .filter(candidate -> candidate.startsWith(prefix))
                .findFirst()
                .map(found -> {
                    registrationIds.put(flowCode, found);
                    return found;
                })
                .orElse(null);
    }

    private String registrationId(String flowCode, Integer version) {
        return flowCode + "-v" + version;
    }
}

package io.github.hsn.turboduck.flow.runtime.config;

import io.github.hsn.turboduck.flow.application.FlowDocumentMapper;
import io.github.hsn.turboduck.flow.runtime.ManagedFlowRegistry;
import io.github.hsn.turboduck.flow.runtime.IntegrationFlowManagedFlowRegistry;
import io.github.hsn.turboduck.flow.runtime.PublishedFlowCompiler;
import io.github.hsn.turboduck.flow.runtime.protocol.SourceRuntimeFactory;
import io.github.hsn.turboduck.flow.runtime.protocol.amqp.AmqpSourceRuntimeFactory;
import io.github.hsn.turboduck.flow.runtime.script.GroovyNodeScriptEvaluator;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDefinitionMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowVersionMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.integration.dsl.context.IntegrationFlowContext;

@Configuration
public class ManagedFlowRegistryConfiguration {

    @Bean
    SourceRuntimeFactory sourceRuntimeFactory(TaskExecutor flowVirtualThreadExecutor) {
        return new AmqpSourceRuntimeFactory(flowVirtualThreadExecutor);
    }

    @Bean
    GroovyNodeScriptEvaluator groovyNodeScriptEvaluator() {
        return new GroovyNodeScriptEvaluator();
    }

    @Bean
    PublishedFlowCompiler publishedFlowCompiler(
            SourceRuntimeFactory sourceRuntimeFactory,
            GroovyNodeScriptEvaluator groovyNodeScriptEvaluator
    ) {
        return new PublishedFlowCompiler(sourceRuntimeFactory, groovyNodeScriptEvaluator);
    }

    @Bean
    @ConditionalOnMissingBean(ManagedFlowRegistry.class)
    public ManagedFlowRegistry managedFlowRegistry(
            IntegrationFlowContext integrationFlowContext,
            FlowDefinitionMapper flowDefinitionMapper,
            FlowVersionMapper flowVersionMapper,
            FlowDocumentMapper flowDocumentMapper,
            PublishedFlowCompiler publishedFlowCompiler
    ) {
        return new IntegrationFlowManagedFlowRegistry(
                integrationFlowContext,
                flowDefinitionMapper,
                flowVersionMapper,
                flowDocumentMapper,
                publishedFlowCompiler
        );
    }
}

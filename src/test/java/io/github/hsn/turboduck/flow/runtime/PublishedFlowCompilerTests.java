package io.github.hsn.turboduck.flow.runtime;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.github.hsn.turboduck.flow.definition.AmqpSourceConfig;
import io.github.hsn.turboduck.flow.definition.ConnectionDefinition;
import io.github.hsn.turboduck.flow.definition.ConsumeDefinition;
import io.github.hsn.turboduck.flow.definition.FlowDocument;
import io.github.hsn.turboduck.flow.definition.FlowNodeTypes;
import io.github.hsn.turboduck.flow.definition.InlineScript;
import io.github.hsn.turboduck.flow.definition.NodeDefinition;
import io.github.hsn.turboduck.flow.definition.SourceDefinition;
import io.github.hsn.turboduck.flow.runtime.protocol.amqp.AmqpSourceRuntimeFactory;
import io.github.hsn.turboduck.flow.runtime.script.GroovyNodeScriptEvaluator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.VirtualThreadTaskExecutor;
import org.springframework.integration.channel.DirectChannel;
import org.springframework.integration.config.EnableIntegration;
import org.springframework.integration.dsl.IntegrationFlow;
import org.springframework.integration.dsl.context.IntegrationFlowContext;
import org.springframework.integration.support.MessageBuilder;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PublishedFlowCompilerTests {

    private final Logger logger = (Logger) LoggerFactory.getLogger(PublishedFlowCompiler.class);

    private final Level originalLevel = logger.getLevel();

    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

    @AfterEach
    void tearDown() {
        logger.detachAppender(appender);
        logger.setLevel(originalLevel);
    }

    @Test
    void compilesAmqpFilterAndTransformFlow() {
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

        FlowDocument document = new FlowDocument();
        document.setCode("order-sync");
        document.setName("Order Sync");
        document.setSource(source);
        document.setNodes(List.of(filterNode, transformNode));

        PublishedFlowCompiler compiler = new PublishedFlowCompiler(
                new AmqpSourceRuntimeFactory(new VirtualThreadTaskExecutor("flow-vt-")),
                new GroovyNodeScriptEvaluator()
        );

        logger.setLevel(Level.DEBUG);
        appender.start();
        logger.addAppender(appender);

        IntegrationFlow flow = compiler.compile(document);

        assertThat(flow).isNotNull();
        assertThat(appender.list)
                .extracting(ILoggingEvent::getFormattedMessage)
                .anyMatch(message -> message.contains("compiling published flow") && message.contains("flowCode=order-sync"))
                .anyMatch(message -> message.contains("compiling flow node") && message.contains("nodeType=filter") && message.contains("nodeId=filter-valid"))
                .anyMatch(message -> message.contains("compiling flow node") && message.contains("nodeType=transform") && message.contains("nodeId=transform-order"))
                .anyMatch(message -> message.contains("published flow compiled") && message.contains("nodeCount=2"));
    }

    @Test
    void compiledTerminalTransformDiscardsOutputWhenNoDownstreamNodeExists() {
        SourceDefinition source = new SourceDefinition();
        source.setType("stub");

        InlineScript transformScript = new InlineScript();
        transformScript.setLanguage("groovy");
        transformScript.setContent("new String(payload, 'UTF-8').toUpperCase()");

        NodeDefinition transformNode = new NodeDefinition();
        transformNode.setId("transform-terminal");
        transformNode.setType(FlowNodeTypes.TRANSFORM);
        transformNode.setConfig(Map.of());
        transformNode.setScript(transformScript);

        FlowDocument document = new FlowDocument();
        document.setCode("terminal-transform");
        document.setName("Terminal Transform");
        document.setSource(source);
        document.setNodes(List.of(transformNode));

        DirectChannel inputChannel = new DirectChannel();
        PublishedFlowCompiler compiler = new PublishedFlowCompiler(
                new StubSourceRuntimeFactory(inputChannel),
                new GroovyNodeScriptEvaluator()
        );

        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext(TestIntegrationConfiguration.class)) {
            IntegrationFlowContext flowContext = context.getBean(IntegrationFlowContext.class);

            flowContext.registration(compiler.compile(document))
                    .id("terminal-transform-flow")
                    .register();

            boolean accepted = inputChannel.send(MessageBuilder.withPayload("hello".getBytes(StandardCharsets.UTF_8)).build());

            assertThat(accepted).isTrue();
        }
    }

    private static final class StubSourceRuntimeFactory implements io.github.hsn.turboduck.flow.runtime.protocol.SourceRuntimeFactory {

        private final DirectChannel inputChannel;

        private StubSourceRuntimeFactory(DirectChannel inputChannel) {
            this.inputChannel = inputChannel;
        }

        @Override
        public boolean supports(String sourceType) {
            return "stub".equals(sourceType);
        }

        @Override
        public org.springframework.integration.dsl.IntegrationFlowBuilder start(FlowDocument document) {
            return IntegrationFlow.from(inputChannel);
        }
    }

    @Configuration
    @EnableIntegration
    static class TestIntegrationConfiguration {
    }
}

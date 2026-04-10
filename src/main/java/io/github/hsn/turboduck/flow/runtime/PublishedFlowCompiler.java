package io.github.hsn.turboduck.flow.runtime;

import io.github.hsn.turboduck.flow.definition.FlowDocument;
import io.github.hsn.turboduck.flow.definition.FlowNodeTypes;
import io.github.hsn.turboduck.flow.definition.NodeDefinition;
import io.github.hsn.turboduck.flow.runtime.protocol.SourceRuntimeFactory;
import io.github.hsn.turboduck.flow.runtime.script.GroovyNodeScriptEvaluator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.integration.dsl.IntegrationFlow;
import org.springframework.integration.dsl.IntegrationFlowBuilder;
import org.springframework.messaging.Message;

@Slf4j
public class PublishedFlowCompiler {

    private final SourceRuntimeFactory sourceRuntimeFactory;

    private final GroovyNodeScriptEvaluator scriptEvaluator;

    public PublishedFlowCompiler(SourceRuntimeFactory sourceRuntimeFactory, GroovyNodeScriptEvaluator scriptEvaluator) {
        this.sourceRuntimeFactory = sourceRuntimeFactory;
        this.scriptEvaluator = scriptEvaluator;
    }

    public IntegrationFlow compile(FlowDocument document) {
        String sourceType = document.getSource().getType();
        log.debug(
                "compiling published flow, flowCode={}, sourceType={}, nodeCount={}",
                document.getCode(),
                sourceType,
                document.safeNodes().size()
        );
        if (!sourceRuntimeFactory.supports(sourceType)) {
            throw new IllegalArgumentException("Unsupported source type: " + sourceType);
        }

        IntegrationFlowBuilder flow = sourceRuntimeFactory.start(document);
        for (NodeDefinition node : document.safeNodes()) {
            log.debug(
                    "compiling flow node, flowCode={}, nodeId={}, nodeType={}",
                    document.getCode(),
                    node.getId(),
                    node.getType()
            );
            switch (node.getType()) {
                case FlowNodeTypes.FILTER -> flow.filter(Message.class, message ->
                        Boolean.TRUE.equals(scriptEvaluator.evaluate(node.getScript(), message.getPayload(), message.getHeaders())));
                case FlowNodeTypes.TRANSFORM -> flow.transform(Message.class, message ->
                        scriptEvaluator.evaluate(node.getScript(), message.getPayload(), message.getHeaders()));
                case FlowNodeTypes.ROUTER -> flow.route(Message.class,
                                message -> scriptEvaluator.evaluate(
                                        node.getScript(),
                                        message.getPayload(),
                                        message.getHeaders()
                                ),
                        spec -> spec.resolutionRequired(false));
                default -> throw new IllegalArgumentException("Unsupported node type: " + node.getType());
            }
        }
        attachTerminalSinkIfNeeded(document, flow);
        log.info(
                "published flow compiled, flowCode={}, sourceType={}, nodeCount={}",
                document.getCode(),
                sourceType,
                document.safeNodes().size()
        );
        return flow.get();
    }

    private void attachTerminalSinkIfNeeded(FlowDocument document, IntegrationFlowBuilder flow) {
        NodeDefinition lastNode = document.safeNodes().isEmpty() ? null : document.safeNodes().get(document.safeNodes().size() - 1);
        if (lastNode == null) {
            return;
        }
        if (FlowNodeTypes.FILTER.equals(lastNode.getType()) || FlowNodeTypes.TRANSFORM.equals(lastNode.getType())) {
            log.debug(
                    "attaching nullChannel terminal sink, flowCode={}, nodeId={}, nodeType={}",
                    document.getCode(),
                    lastNode.getId(),
                    lastNode.getType()
            );
            flow.channel("nullChannel");
        }
    }
}

package io.github.hsn.turboduck.flow.application;

import io.github.hsn.turboduck.flow.definition.AmqpSourceConfig;
import io.github.hsn.turboduck.flow.definition.ConsumeDefinition;
import io.github.hsn.turboduck.flow.definition.FlowDocument;
import io.github.hsn.turboduck.flow.definition.FlowNodeTypes;
import io.github.hsn.turboduck.flow.definition.InlineScript;
import io.github.hsn.turboduck.flow.definition.NodeDefinition;
import io.github.hsn.turboduck.flow.definition.SourceDefinition;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Component
public class FlowDraftValidator {

    private static final Set<String> SUPPORTED_NODE_TYPES = Set.of(
            FlowNodeTypes.FILTER,
            FlowNodeTypes.TRANSFORM,
            FlowNodeTypes.ROUTER
    );

    private static final String SUPPORTED_NODE_TYPES_DISPLAY = "[%s, %s, %s]".formatted(
            FlowNodeTypes.FILTER,
            FlowNodeTypes.TRANSFORM,
            FlowNodeTypes.ROUTER
    );

    public ValidationResult validate(FlowDocument document) {
        List<String> errors = new ArrayList<>();
        if (document == null) {
            errors.add("document must not be null");
            return ValidationResult.fail(errors);
        }

        validateDocument(errors, document);
        validateSource(errors, document.getSource());
        validateNodes(errors, document.safeNodes());
        return errors.isEmpty() ? ValidationResult.ok() : ValidationResult.fail(errors);
    }

    private void validateDocument(List<String> errors, FlowDocument document) {
        if (isBlank(document.getCode())) {
            errors.add("code must not be blank");
        }
        if (isBlank(document.getName())) {
            errors.add("name must not be blank");
        }
    }

    private void validateSource(List<String> errors, SourceDefinition source) {
        if (source == null || source.getConfig() == null) {
            errors.add("source.config must be provided");
            return;
        }
        if (!"amqp".equals(source.getType())) {
            errors.add("source.type must be one of [amqp]");
            return;
        }
        validateAmqp(errors, source.getConfig());
    }

    private void validateAmqp(List<String> errors, AmqpSourceConfig config) {
        if (config.getConnection() == null) {
            errors.add("source.config.connection must be provided");
        } else {
            if (isBlank(config.getConnection().getHost())) {
                errors.add("source.config.connection.host must not be blank");
            }
            if (config.getConnection().getPort() == null) {
                errors.add("source.config.connection.port must not be null");
            }
            if (isBlank(config.getConnection().getUsername())) {
                errors.add("source.config.connection.username must not be blank");
            }
            if (isBlank(config.getConnection().getPassword())) {
                errors.add("source.config.connection.password must not be blank");
            }
        }

        ConsumeDefinition consume = config.getConsume();
        if (consume == null) {
            errors.add("source.config.consume must be provided");
            return;
        }
        if (isBlank(consume.getQueue())) {
            errors.add("source.config.consume.queue must not be blank");
        }
        if (consume.getConcurrency() == null || consume.getConcurrency() < 1) {
            errors.add("source.config.consume.concurrency must be greater than 0");
        }
    }

    private void validateNodes(List<String> errors, List<NodeDefinition> nodes) {
        for (int i = 0; i < nodes.size(); i++) {
            NodeDefinition node = nodes.get(i);
            if (node == null) {
                errors.add("nodes[" + i + "] must not be null");
                continue;
            }
            if (isBlank(node.getId())) {
                errors.add("nodes[" + i + "].id must not be blank");
            }
            if (!SUPPORTED_NODE_TYPES.contains(node.getType())) {
                errors.add("nodes[" + i + "].type must be one of " + SUPPORTED_NODE_TYPES_DISPLAY);
            }
            validateScript(errors, i, node);
        }
    }

    private void validateScript(List<String> errors, int index, NodeDefinition node) {
        if (!node.requiresScript()) {
            return;
        }
        InlineScript script = node.getScript();
        if (script == null) {
            errors.add("nodes[" + index + "].script must be provided");
            return;
        }
        if (isBlank(script.getLanguage())) {
            errors.add("nodes[" + index + "].script.language must not be blank");
        }
        if (isBlank(script.getContent())) {
            errors.add("nodes[" + index + "].script.content must not be blank");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}

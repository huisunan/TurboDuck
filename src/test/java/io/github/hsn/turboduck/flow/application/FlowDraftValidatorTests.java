package io.github.hsn.turboduck.flow.application;

import io.github.hsn.turboduck.flow.definition.FlowDocument;
import io.github.hsn.turboduck.flow.definition.FlowNodeTypes;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class FlowDraftValidatorTests {

    private static final String NODE_TYPES_DISPLAY = "[%s, %s, %s]".formatted(
            FlowNodeTypes.FILTER,
            FlowNodeTypes.TRANSFORM,
            FlowNodeTypes.ROUTER
    );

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

        assertThat(result.isValid()).isTrue();
        assertThat(result.getErrors()).isEmpty();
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

        assertThat(result.isValid()).isFalse();
        assertThat(result.getErrors()).contains("source.config.consume.queue must not be blank");
        assertThat(result.getErrors()).contains("nodes[0].type must be one of " + NODE_TYPES_DISPLAY);
    }

    @Test
    void rejectsHandlerNodeTypeWhileBeansAreDisabled() throws Exception {
        String json = """
                {
                  "code": "handler-flow",
                  "name": "Handler Flow",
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
                  "nodes": [
                    {
                      "id": "invoke-handler",
                      "type": "%s"
                    }
                  ]
                }
                """.formatted(FlowNodeTypes.HANDLER);

        FlowDocument document = mapper.read(json);
        ValidationResult result = validator.validate(document);

        assertThat(result.isValid()).isFalse();
        assertThat(result.getErrors()).contains("nodes[0].type must be one of " + NODE_TYPES_DISPLAY);
    }
}

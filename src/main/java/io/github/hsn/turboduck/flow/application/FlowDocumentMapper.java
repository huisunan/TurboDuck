package io.github.hsn.turboduck.flow.application;

import io.github.hsn.turboduck.flow.definition.FlowDocument;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Component
public class FlowDocumentMapper {

    private final JsonMapper jsonMapper;

    public FlowDocumentMapper(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public FlowDocument read(String json) throws Exception {
        JsonNode root = jsonMapper.readTree(json);
        if (root.isTextual()) {
            return jsonMapper.readValue(root.textValue(), FlowDocument.class);
        }
        return jsonMapper.treeToValue(root, FlowDocument.class);
    }

    public String write(FlowDocument document) throws Exception {
        return jsonMapper.writeValueAsString(document);
    }
}

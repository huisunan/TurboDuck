package io.github.hsn.turboduck.flow.importing;

import io.github.hsn.turboduck.flow.definition.FlowDocument;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.Yaml;
import tools.jackson.databind.json.JsonMapper;

@Component
public class YamlFlowImportReader {

    private final JsonMapper jsonMapper;

    public YamlFlowImportReader(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public FlowDocument read(Resource resource) throws Exception {
        try (var inputStream = resource.getInputStream()) {
            Object yamlObject = new Yaml().load(inputStream);
            String json = jsonMapper.writeValueAsString(yamlObject);
            return jsonMapper.readValue(json, FlowDocument.class);
        }
    }
}

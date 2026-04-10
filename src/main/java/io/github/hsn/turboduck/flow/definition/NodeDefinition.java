package io.github.hsn.turboduck.flow.definition;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
public class NodeDefinition {

    private String id;

    private String type;

    private Map<String, Object> config;

    private InlineScript script;

    public boolean requiresScript() {
        return FlowNodeTypes.FILTER.equals(type)
                || FlowNodeTypes.TRANSFORM.equals(type)
                || FlowNodeTypes.ROUTER.equals(type);
    }
}

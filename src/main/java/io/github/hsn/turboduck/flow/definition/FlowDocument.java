package io.github.hsn.turboduck.flow.definition;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class FlowDocument {

    private String code;

    private String name;

    private SourceDefinition source;

    private List<NodeDefinition> nodes;

    private ErrorDefinition error;

    public List<NodeDefinition> safeNodes() {
        return nodes == null ? new ArrayList<>() : nodes;
    }
}

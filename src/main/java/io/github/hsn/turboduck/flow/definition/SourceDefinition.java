package io.github.hsn.turboduck.flow.definition;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class SourceDefinition {

    private String type;

    private AmqpSourceConfig config;
}

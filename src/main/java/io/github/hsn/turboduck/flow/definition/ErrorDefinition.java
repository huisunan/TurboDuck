package io.github.hsn.turboduck.flow.definition;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ErrorDefinition {

    private String channel;

    private String policy;
}

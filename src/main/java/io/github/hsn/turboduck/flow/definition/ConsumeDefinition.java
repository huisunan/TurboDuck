package io.github.hsn.turboduck.flow.definition;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ConsumeDefinition {

    private String queue;

    private Integer concurrency;

    private String acknowledgeMode;
}

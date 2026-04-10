package io.github.hsn.turboduck.flow.definition;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class AmqpSourceConfig {

    private ConnectionDefinition connection;

    private ConsumeDefinition consume;
}

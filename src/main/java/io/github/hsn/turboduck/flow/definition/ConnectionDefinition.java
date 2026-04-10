package io.github.hsn.turboduck.flow.definition;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ConnectionDefinition {

    private String host;

    private Integer port;

    private String virtualHost;

    private String username;

    private String password;
}

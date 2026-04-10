package io.github.hsn.turboduck.flow.api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class VersionResponse {

    private long id;

    private int version;

    private String state;
}

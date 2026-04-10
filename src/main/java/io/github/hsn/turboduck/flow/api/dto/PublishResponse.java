package io.github.hsn.turboduck.flow.api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class PublishResponse {

    private String flowCode;

    private int version;

    private String state;
}

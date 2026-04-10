package io.github.hsn.turboduck.flow.definition;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class InlineScript {

    private String language;

    private String content;
}

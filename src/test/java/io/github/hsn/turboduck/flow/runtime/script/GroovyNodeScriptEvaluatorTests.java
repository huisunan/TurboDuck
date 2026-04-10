package io.github.hsn.turboduck.flow.runtime.script;

import io.github.hsn.turboduck.flow.definition.InlineScript;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class GroovyNodeScriptEvaluatorTests {

    @Test
    void evaluatesGroovyScriptAgainstByteArrayPayload() {
        InlineScript script = new InlineScript();
        script.setLanguage("groovy");
        script.setContent("new String(payload, 'UTF-8').toUpperCase()");

        GroovyNodeScriptEvaluator evaluator = new GroovyNodeScriptEvaluator();

        Object result = evaluator.evaluate(script, "hello".getBytes(java.nio.charset.StandardCharsets.UTF_8), Map.of());

        assertThat(result).isEqualTo("HELLO");
    }
}

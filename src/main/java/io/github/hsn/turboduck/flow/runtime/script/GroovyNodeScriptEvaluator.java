package io.github.hsn.turboduck.flow.runtime.script;

import groovy.lang.Binding;
import groovy.lang.GroovyShell;
import io.github.hsn.turboduck.flow.definition.InlineScript;

import java.util.Map;

public class GroovyNodeScriptEvaluator {

    public Object evaluate(InlineScript script, Object payload, Map<String, Object> headers) {
        Binding binding = new Binding();
        binding.setVariable("payload", payload);
        binding.setVariable("headers", headers);
        return new GroovyShell(binding).evaluate(script.getContent());
    }
}

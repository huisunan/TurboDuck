package io.github.hsn.turboduck.flow.runtime.protocol.amqp;

import io.github.hsn.turboduck.flow.runtime.protocol.SourceRuntimeFactory;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

import static org.assertj.core.api.Assertions.assertThat;

class AmqpSourceRuntimeFactoryTests {

    @Test
    void declaresAmqpSourceTypeConstantOnInterface() throws Exception {
        Field sourceTypeField = SourceRuntimeFactory.class.getDeclaredField("SOURCE_TYPE_AMQP");

        assertThat(Modifier.isStatic(sourceTypeField.getModifiers())).isTrue();
        assertThat(Modifier.isFinal(sourceTypeField.getModifiers())).isTrue();
        sourceTypeField.setAccessible(true);
        assertThat(sourceTypeField.get(null)).isEqualTo("amqp");
    }
}

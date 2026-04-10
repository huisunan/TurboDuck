package io.github.hsn.turboduck.flow.runtime.log;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.function.Consumer;

@Component
@Slf4j
public class FlowMessageLogHandler implements Consumer<Object> {

    @Override
    public void accept(Object payload) {
        log.info("payload={}", payload);
    }
}

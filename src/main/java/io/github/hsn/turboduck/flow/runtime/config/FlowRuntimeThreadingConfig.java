package io.github.hsn.turboduck.flow.runtime.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.VirtualThreadTaskExecutor;

@Configuration
public class FlowRuntimeThreadingConfig {

    @Bean
    public VirtualThreadTaskExecutor flowVirtualThreadExecutor() {
        return new VirtualThreadTaskExecutor("flow-vt-");
    }
}

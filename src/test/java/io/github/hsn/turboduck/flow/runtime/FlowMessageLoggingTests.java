package io.github.hsn.turboduck.flow.runtime;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.Appender;
import ch.qos.logback.core.rolling.RollingFileAppender;
import io.github.hsn.turboduck.flow.application.FlowLifecycleService;
import io.github.hsn.turboduck.flow.application.FlowPublishService;
import io.github.hsn.turboduck.flow.bootstrap.PublishedFlowStartupLoader;
import io.github.hsn.turboduck.flow.importing.FlowImportService;
import io.github.hsn.turboduck.flow.runtime.protocol.amqp.AmqpSourceRuntimeFactory;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class FlowMessageLoggingTests {

    @Autowired
    private Consumer<Object> flowMessageLogHandler;

    @Test
    void exposesFlowMessageLogHandlerBean() {
        assertThat(flowMessageLogHandler).isNotNull();
    }

    @Test
    void configuresRollingFileAppenderForRootLogger() {
        Logger logger = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);

        Appender<ILoggingEvent> appender = logger.getAppender("FILE");

        assertThat(appender).isInstanceOf(RollingFileAppender.class);
    }

    @Test
    void enablesDebugLoggingForFlowStartupComponents() {
        Logger startupLoaderLogger = (Logger) LoggerFactory.getLogger(PublishedFlowStartupLoader.class);
        Logger managedRegistryLogger = (Logger) LoggerFactory.getLogger(IntegrationFlowManagedFlowRegistry.class);
        Logger compilerLogger = (Logger) LoggerFactory.getLogger(PublishedFlowCompiler.class);
        Logger amqpFactoryLogger = (Logger) LoggerFactory.getLogger(AmqpSourceRuntimeFactory.class);
        Logger importServiceLogger = (Logger) LoggerFactory.getLogger(FlowImportService.class);
        Logger publishServiceLogger = (Logger) LoggerFactory.getLogger(FlowPublishService.class);
        Logger lifecycleServiceLogger = (Logger) LoggerFactory.getLogger(FlowLifecycleService.class);

        assertThat(startupLoaderLogger.isDebugEnabled()).isTrue();
        assertThat(managedRegistryLogger.isDebugEnabled()).isTrue();
        assertThat(compilerLogger.isDebugEnabled()).isTrue();
        assertThat(amqpFactoryLogger.isDebugEnabled()).isTrue();
        assertThat(importServiceLogger.isDebugEnabled()).isTrue();
        assertThat(publishServiceLogger.isDebugEnabled()).isTrue();
        assertThat(lifecycleServiceLogger.isDebugEnabled()).isTrue();
    }
}

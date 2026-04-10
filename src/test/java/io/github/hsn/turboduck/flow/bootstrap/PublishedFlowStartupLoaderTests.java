package io.github.hsn.turboduck.flow.bootstrap;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.github.hsn.turboduck.flow.application.FlowLifecycleService;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDefinitionEntity;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDefinitionMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class PublishedFlowStartupLoaderTests {

    private final Logger logger = (Logger) LoggerFactory.getLogger(PublishedFlowStartupLoader.class);

    private final Level originalLevel = logger.getLevel();

    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

    @AfterEach
    void tearDown() {
        logger.detachAppender(appender);
        logger.setLevel(originalLevel);
    }

    @Test
    void logsPublishedFlowStartupProgress() throws Exception {
        FlowDefinitionEntity published = new FlowDefinitionEntity();
        published.setCode("order-sync");
        published.setCurrentPublishedVersionId(9L);

        FlowDefinitionEntity draftOnly = new FlowDefinitionEntity();
        draftOnly.setCode("draft-only");

        RecordingFlowLifecycleService flowLifecycleService = new RecordingFlowLifecycleService();
        FlowDefinitionMapper flowDefinitionMapper = mapperProxy(List.of(published, draftOnly));

        logger.setLevel(Level.DEBUG);
        appender.start();
        logger.addAppender(appender);

        ApplicationRunner runner = new PublishedFlowStartupLoader().publishedFlowLoader(flowDefinitionMapper, flowLifecycleService);

        runner.run(null);

        assertThat(flowLifecycleService.startedFlowCodes).containsExactly("order-sync");
        assertThat(appender.list)
                .extracting(ILoggingEvent::getFormattedMessage)
                .anyMatch(message -> message.contains("published flow startup scan finished") && message.contains("count=1"))
                .anyMatch(message -> message.contains("starting published flow on application startup") && message.contains("flowCode=order-sync"))
                .anyMatch(message -> message.contains("published flow started on application startup") && message.contains("flowCode=order-sync"));
    }

    @SuppressWarnings("unchecked")
    private static FlowDefinitionMapper mapperProxy(List<FlowDefinitionEntity> definitions) {
        return (FlowDefinitionMapper) Proxy.newProxyInstance(
                FlowDefinitionMapper.class.getClassLoader(),
                new Class<?>[]{FlowDefinitionMapper.class},
                (proxy, method, args) -> {
                    if ("selectList".equals(method.getName())) {
                        return definitions;
                    }
                    Class<?> returnType = method.getReturnType();
                    if (boolean.class.equals(returnType)) {
                        return false;
                    }
                    if (int.class.equals(returnType)
                            || long.class.equals(returnType)
                            || short.class.equals(returnType)
                            || byte.class.equals(returnType)) {
                        return 0;
                    }
                    return null;
                }
        );
    }

    static class RecordingFlowLifecycleService extends FlowLifecycleService {

        private final List<String> startedFlowCodes = new ArrayList<>();

        RecordingFlowLifecycleService() {
            super(null, null, null, null);
        }

        @Override
        public void start(String flowCode) {
            startedFlowCodes.add(flowCode);
        }
    }
}

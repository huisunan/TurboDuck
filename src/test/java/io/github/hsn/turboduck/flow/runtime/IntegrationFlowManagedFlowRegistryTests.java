package io.github.hsn.turboduck.flow.runtime;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.github.hsn.turboduck.flow.application.FlowDocumentMapper;
import io.github.hsn.turboduck.flow.definition.FlowDocument;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDefinitionEntity;
import io.github.hsn.turboduck.flow.persistence.entity.FlowVersionEntity;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDefinitionMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowVersionMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.BeanFactory;
import org.springframework.integration.core.MessagingTemplate;
import org.springframework.integration.dsl.IntegrationFlow;
import org.springframework.integration.dsl.context.IntegrationFlowContext;
import org.springframework.messaging.MessageChannel;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Proxy;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class IntegrationFlowManagedFlowRegistryTests {

    private final Logger logger = (Logger) LoggerFactory.getLogger(IntegrationFlowManagedFlowRegistry.class);

    private final Level originalLevel = logger.getLevel();

    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();

    @AfterEach
    void tearDown() {
        logger.detachAppender(appender);
        logger.setLevel(originalLevel);
    }

    @Test
    void replaceCompilesRegistersAndStartsTargetVersion() {
        StubIntegrationFlowContext integrationFlowContext = new StubIntegrationFlowContext();
        FlowDocument document = new FlowDocument();
        IntegrationFlow integrationFlow = flowDefinition -> {
        };
        FlowVersionEntity version = new FlowVersionEntity();
        version.setId(7L);
        version.setVersion(2);
        version.setDefinitionJson("{\"code\":\"order-sync\"}");

        IntegrationFlowManagedFlowRegistry registry = new IntegrationFlowManagedFlowRegistry(
                integrationFlowContext,
                mapperProxy(FlowDefinitionMapper.class, null),
                mapperProxy(FlowVersionMapper.class, null),
                new StubFlowDocumentMapper(document),
                new StubPublishedFlowCompiler(integrationFlow)
        );

        logger.setLevel(Level.DEBUG);
        appender.start();
        logger.addAppender(appender);

        registry.replace("order-sync", version);

        assertThat(integrationFlowContext.lastRegistrationId).isEqualTo("order-sync-v2");
        assertThat(integrationFlowContext.lastRegistration.started).isTrue();
        assertThat(appender.list)
                .extracting(ILoggingEvent::getFormattedMessage)
                .anyMatch(message -> message.contains("registering integration flow") && message.contains("flowCode=order-sync"))
                .anyMatch(message -> message.contains("integration flow started") && message.contains("registrationId=order-sync-v2"));
    }

    @Test
    void startLoadsCurrentPublishedVersionFromDatabaseWhenRegistrationMissing() {
        StubIntegrationFlowContext integrationFlowContext = new StubIntegrationFlowContext();
        FlowDocument document = new FlowDocument();
        IntegrationFlow integrationFlow = flowDefinition -> {
        };
        FlowDefinitionEntity definition = new FlowDefinitionEntity();
        definition.setCurrentPublishedVersionId(9L);
        FlowVersionEntity version = new FlowVersionEntity();
        version.setId(9L);
        version.setVersion(3);
        version.setDefinitionJson("{\"code\":\"order-sync\"}");

        FlowDefinitionMapper flowDefinitionMapper = mapperProxy(FlowDefinitionMapper.class, new LinkedHashMap<>() {{
            put("selectOne", definition);
        }});
        FlowVersionMapper flowVersionMapper = mapperProxy(FlowVersionMapper.class, new LinkedHashMap<>() {{
            put("selectById", version);
        }});

        IntegrationFlowManagedFlowRegistry registry = new IntegrationFlowManagedFlowRegistry(
                integrationFlowContext,
                flowDefinitionMapper,
                flowVersionMapper,
                new StubFlowDocumentMapper(document),
                new StubPublishedFlowCompiler(integrationFlow)
        );

        registry.start("order-sync");

        assertThat(integrationFlowContext.lastRegistrationId).isEqualTo("order-sync-v3");
        assertThat(integrationFlowContext.lastRegistration.started).isTrue();
    }

    @SuppressWarnings("unchecked")
    private static <T> T mapperProxy(Class<T> type, Map<String, Object> returns) {
        return (T) Proxy.newProxyInstance(
                type.getClassLoader(),
                new Class<?>[]{type},
                (proxy, method, args) -> {
                    if (returns != null && returns.containsKey(method.getName())) {
                        return returns.get(method.getName());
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

    static class StubFlowDocumentMapper extends FlowDocumentMapper {

        private final FlowDocument document;

        StubFlowDocumentMapper(FlowDocument document) {
            super(null);
            this.document = document;
        }

        @Override
        public FlowDocument read(String json) {
            return document;
        }
    }

    static class StubPublishedFlowCompiler extends PublishedFlowCompiler {

        private final IntegrationFlow integrationFlow;

        StubPublishedFlowCompiler(IntegrationFlow integrationFlow) {
            super(null, null);
            this.integrationFlow = integrationFlow;
        }

        @Override
        public IntegrationFlow compile(FlowDocument document) {
            return integrationFlow;
        }
    }

    static class StubIntegrationFlowContext implements IntegrationFlowContext {

        private final Map<String, IntegrationFlowRegistration> registry = new LinkedHashMap<>();

        private String lastRegistrationId;

        private StubRegistration lastRegistration;

        @Override
        public IntegrationFlowRegistrationBuilder registration(IntegrationFlow integrationFlow) {
            return new IntegrationFlowRegistrationBuilder() {

                private String id;

                @Override
                public IntegrationFlowRegistrationBuilder id(String id) {
                    this.id = id;
                    return this;
                }

                @Override
                public IntegrationFlowRegistrationBuilder autoStartup(boolean autoStartup) {
                    return this;
                }

                @Override
                public IntegrationFlowRegistrationBuilder addBean(Object bean) {
                    return this;
                }

                @Override
                public IntegrationFlowRegistrationBuilder addBean(String name, Object bean) {
                    return this;
                }

                @Override
                public IntegrationFlowRegistrationBuilder setSource(Object source) {
                    return this;
                }

                @Override
                public IntegrationFlowRegistrationBuilder setDescription(String description) {
                    return this;
                }

                @Override
                public IntegrationFlowRegistration register() {
                    lastRegistrationId = this.id;
                    lastRegistration = new StubRegistration(this.id, integrationFlow, registry);
                    registry.put(this.id, lastRegistration);
                    return lastRegistration;
                }
            };
        }

        @Override
        public IntegrationFlowRegistration getRegistrationById(String id) {
            return registry.get(id);
        }

        @Override
        public void remove(String id) {
            IntegrationFlowRegistration registration = registry.remove(id);
            if (registration instanceof StubRegistration stubRegistration) {
                stubRegistration.destroy();
            }
        }

        @Override
        public MessagingTemplate messagingTemplateFor(String id) {
            return null;
        }

        @Override
        public Map<String, IntegrationFlowRegistration> getRegistry() {
            return registry;
        }
    }

    static class StubRegistration implements IntegrationFlowContext.IntegrationFlowRegistration {

        private final String id;

        private final IntegrationFlow integrationFlow;

        private final Map<String, IntegrationFlowContext.IntegrationFlowRegistration> registry;

        private boolean started;

        StubRegistration(
                String id,
                IntegrationFlow integrationFlow,
                Map<String, IntegrationFlowContext.IntegrationFlowRegistration> registry
        ) {
            this.id = id;
            this.integrationFlow = integrationFlow;
            this.registry = registry;
        }

        @Override
        public String getId() {
            return id;
        }

        @Override
        public IntegrationFlow getIntegrationFlow() {
            return integrationFlow;
        }

        @Override
        public MessageChannel getInputChannel() {
            return null;
        }

        @Override
        public MessagingTemplate getMessagingTemplate() {
            return null;
        }

        @Override
        public void start() {
            this.started = true;
        }

        @Override
        public void stop() {
            this.started = false;
        }

        @Override
        public void destroy() {
            registry.remove(id);
        }

        @Override
        public void setBeanFactory(BeanFactory beanFactory) throws BeansException {
        }
    }
}

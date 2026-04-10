package io.github.hsn.turboduck.flow.api;

import io.github.hsn.turboduck.flow.application.FlowLifecycleService;
import io.github.hsn.turboduck.flow.application.FlowPublishService;
import io.github.hsn.turboduck.flow.definition.FlowDocument;
import io.github.hsn.turboduck.flow.importing.FlowImportService;
import io.github.hsn.turboduck.flow.persistence.entity.FlowVersionEntity;
import io.github.hsn.turboduck.flow.persistence.enums.VersionState;
import org.junit.jupiter.api.Test;
import org.hamcrest.Matchers;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class FlowControllerTests {

    @Test
    void publishEndpointReturnsWrappedCreatedVersion() throws Exception {
        FlowVersionEntity version = new FlowVersionEntity();
        version.setId(3L);
        version.setVersion(2);
        version.setState(VersionState.PUBLISHED);

        FlowPublishService flowPublishService = new FlowPublishService(null, null, null, null, null, null, null) {
            @Override
            public FlowVersionEntity publish(String flowCode) {
                return version;
            }
        };
        FlowLifecycleService flowLifecycleService = new FlowLifecycleService(null, null, null, null) {
        };
        FlowImportService flowImportService = new FlowImportService(null, null, null, null) {
        };

        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(
                new FlowController(flowPublishService, flowLifecycleService, flowImportService)
        ).build();

        mockMvc.perform(post("/api/flows/order-sync/publish")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.msg").value("success"))
                .andExpect(jsonPath("$.data.flowCode").value("order-sync"))
                .andExpect(jsonPath("$.data.version").value(2))
                .andExpect(jsonPath("$.data.state").value(VersionState.PUBLISHED.name()));
    }

    @Test
    void importEndpointAcceptsYamlTextAndReturnsWrappedPayload() throws Exception {
        AtomicReference<String> importedYaml = new AtomicReference<>();
        AtomicReference<String> importedSourcePath = new AtomicReference<>();
        FlowPublishService flowPublishService = new FlowPublishService(null, null, null, null, null, null, null) {
        };
        FlowLifecycleService flowLifecycleService = new FlowLifecycleService(null, null, null, null) {
        };
        FlowImportService flowImportService = new FlowImportService(null, null, null, null) {
            @Override
            public FlowDocument importDraft(Resource resource, String sourcePath) throws Exception {
                importedYaml.set(new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
                importedSourcePath.set(sourcePath);
                FlowDocument document = new FlowDocument();
                document.setCode("rabbit-console");
                return document;
            }
        };

        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(
                new FlowController(flowPublishService, flowLifecycleService, flowImportService)
        ).build();

        String yaml = """
                code: rabbit-console
                name: Rabbit Console
                """;

        mockMvc.perform(post("/api/flows/import")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content(yaml))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.msg").value("success"))
                .andExpect(jsonPath("$.data.flowCode").value("rabbit-console"));

        org.assertj.core.api.Assertions.assertThat(importedYaml.get()).isEqualTo(yaml);
        org.assertj.core.api.Assertions.assertThat(importedSourcePath.get()).isEqualTo("api:/api/flows/import");
    }

    @Test
    void startStopAndRollbackEndpointsReturnWrappedVoidPayload() throws Exception {
        AtomicReference<String> startedCode = new AtomicReference<>();
        AtomicReference<String> stoppedCode = new AtomicReference<>();
        AtomicReference<String> rollbackCode = new AtomicReference<>();
        AtomicReference<Integer> rollbackVersion = new AtomicReference<>();

        FlowPublishService flowPublishService = new FlowPublishService(null, null, null, null, null, null, null) {
        };
        FlowLifecycleService flowLifecycleService = new FlowLifecycleService(null, null, null, null) {
            @Override
            public void start(String code) {
                startedCode.set(code);
            }

            @Override
            public void stop(String code) {
                stoppedCode.set(code);
            }

            @Override
            public void rollback(String code, int version) {
                rollbackCode.set(code);
                rollbackVersion.set(version);
            }
        };
        FlowImportService flowImportService = new FlowImportService(null, null, null, null) {
        };

        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(
                new FlowController(flowPublishService, flowLifecycleService, flowImportService)
        ).build();

        mockMvc.perform(post("/api/flows/order-sync/start"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.msg").value("success"))
                .andExpect(jsonPath("$.data").value(Matchers.nullValue()));

        mockMvc.perform(post("/api/flows/order-sync/stop"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.msg").value("success"))
                .andExpect(jsonPath("$.data").value(Matchers.nullValue()));

        mockMvc.perform(post("/api/flows/order-sync/rollback/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.msg").value("success"))
                .andExpect(jsonPath("$.data").value(Matchers.nullValue()));

        org.assertj.core.api.Assertions.assertThat(startedCode.get()).isEqualTo("order-sync");
        org.assertj.core.api.Assertions.assertThat(stoppedCode.get()).isEqualTo("order-sync");
        org.assertj.core.api.Assertions.assertThat(rollbackCode.get()).isEqualTo("order-sync");
        org.assertj.core.api.Assertions.assertThat(rollbackVersion.get()).isEqualTo(3);
    }

    @Test
    void publishEndpointReturnsWrappedFailureWhenUnhandledExceptionIsThrown() throws Exception {
        FlowPublishService flowPublishService = new FlowPublishService(null, null, null, null, null, null, null) {
            @Override
            public FlowVersionEntity publish(String flowCode) {
                throw new IllegalStateException("publish failed");
            }
        };
        FlowLifecycleService flowLifecycleService = new FlowLifecycleService(null, null, null, null) {
        };
        FlowImportService flowImportService = new FlowImportService(null, null, null, null) {
        };

        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(
                new FlowController(flowPublishService, flowLifecycleService, flowImportService)
        ).setControllerAdvice(new GlobalExceptionHandler()).build();

        mockMvc.perform(post("/api/flows/order-sync/publish")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.msg").value("publish failed"))
                .andExpect(jsonPath("$.data").value(Matchers.nullValue()));
    }
}

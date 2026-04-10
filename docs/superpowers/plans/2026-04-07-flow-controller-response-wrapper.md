# FlowController Response Wrapper Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Introduce a reusable `R<T>` response wrapper, migrate `FlowController` to return it for all endpoints, and add a global exception advice that converts uncaught exceptions into `R<Void>`.

**Architecture:** Keep the change at the API layer. Add a generic DTO for the response contract, add one `@RestControllerAdvice` with a catch-all `@ExceptionHandler(Exception.class)`, and update `FlowController` plus its MockMvc tests to verify wrapped success, wrapped void responses, and wrapped failure responses.

**Tech Stack:** Java 25, Spring Boot 4 WebMvc, MockMvc standalone tests, JUnit 5, Lombok, Maven Wrapper

---

## File Structure

- Create: `src/main/java/io/github/hsn/turboduck/flow/api/dto/R.java`
- Create: `src/main/java/io/github/hsn/turboduck/flow/api/GlobalExceptionHandler.java`
- Modify: `src/main/java/io/github/hsn/turboduck/flow/api/FlowController.java`
- Modify: `src/test/java/io/github/hsn/turboduck/flow/api/FlowControllerTests.java`

`R.java` owns the shared response contract and static factory methods for success and failure. `GlobalExceptionHandler.java` owns uncaught exception to `R<Void>` mapping. `FlowController.java` owns only success-path wrapping. `FlowControllerTests.java` owns the controller contract checks and wires MockMvc with the advice.

### Task 1: Wrap Existing Success Responses With `R<T>`

**Files:**
- Create: `src/main/java/io/github/hsn/turboduck/flow/api/dto/R.java`
- Modify: `src/main/java/io/github/hsn/turboduck/flow/api/FlowController.java`
- Test: `src/test/java/io/github/hsn/turboduck/flow/api/FlowControllerTests.java`

- [ ] **Step 1: Write the failing tests for wrapped `publish` and `import` responses**

```java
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
```

- [ ] **Step 2: Run the focused controller test to verify it fails for the right reason**

Run:

```bash
JAVA_HOME=/Users/huisunan/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home PATH=/Users/huisunan/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home/bin:$PATH ./mvnw -Dtest=FlowControllerTests test
```

Expected:

```text
Tests fail because the JSON body still exposes `flowCode` and `version` at the top level instead of under `data`, or because `R` does not exist yet.
```

- [ ] **Step 3: Write the minimal `R<T>` implementation and wrap `publish` / `import`**

```java
// src/main/java/io/github/hsn/turboduck/flow/api/dto/R.java
package io.github.hsn.turboduck.flow.api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class R<T> {

    private int code;

    private String msg;

    private T data;

    public static <T> R<T> ok(T data) {
        return new R<>(0, "success", data);
    }

    public static R<Void> ok() {
        return new R<>(0, "success", null);
    }

    public static R<Void> fail(int code, String msg) {
        return new R<>(code, msg, null);
    }
}
```

```java
// src/main/java/io/github/hsn/turboduck/flow/api/FlowController.java
package io.github.hsn.turboduck.flow.api;

import io.github.hsn.turboduck.flow.api.dto.ImportResponse;
import io.github.hsn.turboduck.flow.api.dto.PublishResponse;
import io.github.hsn.turboduck.flow.api.dto.R;

// keep existing imports

@RestController
@RequestMapping("/api/flows")
public class FlowController {

    // keep existing fields and constructor

    @PostMapping(value = "/import", consumes = MediaType.TEXT_PLAIN_VALUE)
    public R<ImportResponse> importDraft(@RequestBody String yamlContent) throws Exception {
        FlowDocument document = flowImportService.importDraft(
                new ByteArrayResource(yamlContent.getBytes(StandardCharsets.UTF_8)),
                API_IMPORT_SOURCE_PATH
        );
        return R.ok(new ImportResponse(document.getCode()));
    }

    @PostMapping("/{code}/publish")
    public R<PublishResponse> publish(@PathVariable String code) {
        FlowVersionEntity version = flowPublishService.publish(code);
        return R.ok(new PublishResponse(code, version.getVersion(), version.getState().name()));
    }
}
```

- [ ] **Step 4: Run the focused controller test to verify wrapped success responses pass**

Run:

```bash
JAVA_HOME=/Users/huisunan/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home PATH=/Users/huisunan/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home/bin:$PATH ./mvnw -Dtest=FlowControllerTests test
```

Expected:

```text
The wrapped `publish` and `import` assertions pass, while the void-response and exception tests are not implemented yet.
```

- [ ] **Step 5: Commit the wrapped success response slice**

```bash
git add src/main/java/io/github/hsn/turboduck/flow/api/dto/R.java src/main/java/io/github/hsn/turboduck/flow/api/FlowController.java src/test/java/io/github/hsn/turboduck/flow/api/FlowControllerTests.java
git commit -m "feat: wrap flow controller success responses"
```

### Task 2: Return `R<Void>` For Void Endpoints

**Files:**
- Modify: `src/main/java/io/github/hsn/turboduck/flow/api/FlowController.java`
- Test: `src/test/java/io/github/hsn/turboduck/flow/api/FlowControllerTests.java`

- [ ] **Step 1: Write the failing tests for `start`, `stop`, and `rollback`**

```java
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
            .andExpect(jsonPath("$.data").value(org.hamcrest.Matchers.nullValue()));

    mockMvc.perform(post("/api/flows/order-sync/stop"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(0))
            .andExpect(jsonPath("$.msg").value("success"))
            .andExpect(jsonPath("$.data").value(org.hamcrest.Matchers.nullValue()));

    mockMvc.perform(post("/api/flows/order-sync/rollback/3"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(0))
            .andExpect(jsonPath("$.msg").value("success"))
            .andExpect(jsonPath("$.data").value(org.hamcrest.Matchers.nullValue()));

    org.assertj.core.api.Assertions.assertThat(startedCode.get()).isEqualTo("order-sync");
    org.assertj.core.api.Assertions.assertThat(stoppedCode.get()).isEqualTo("order-sync");
    org.assertj.core.api.Assertions.assertThat(rollbackCode.get()).isEqualTo("order-sync");
    org.assertj.core.api.Assertions.assertThat(rollbackVersion.get()).isEqualTo(3);
}
```

- [ ] **Step 2: Run the focused controller test to verify the void endpoint assertions fail**

Run:

```bash
JAVA_HOME=/Users/huisunan/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home PATH=/Users/huisunan/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home/bin:$PATH ./mvnw -Dtest=FlowControllerTests test
```

Expected:

```text
The `start`, `stop`, and `rollback` assertions fail because those endpoints still return an empty body.
```

- [ ] **Step 3: Write the minimal implementation for wrapped void responses**

```java
// src/main/java/io/github/hsn/turboduck/flow/api/FlowController.java
@PostMapping("/{code}/start")
public R<Void> start(@PathVariable String code) {
    flowLifecycleService.start(code);
    return R.ok();
}

@PostMapping("/{code}/stop")
public R<Void> stop(@PathVariable String code) {
    flowLifecycleService.stop(code);
    return R.ok();
}

@PostMapping("/{code}/rollback/{version}")
public R<Void> rollback(@PathVariable String code, @PathVariable int version) {
    flowLifecycleService.rollback(code, version);
    return R.ok();
}
```

- [ ] **Step 4: Run the focused controller test to verify the void endpoint assertions pass**

Run:

```bash
JAVA_HOME=/Users/huisunan/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home PATH=/Users/huisunan/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home/bin:$PATH ./mvnw -Dtest=FlowControllerTests test
```

Expected:

```text
The success-response and void-response assertions pass. Only the exception-wrapping test is still missing.
```

- [ ] **Step 5: Commit the wrapped void response slice**

```bash
git add src/main/java/io/github/hsn/turboduck/flow/api/FlowController.java src/test/java/io/github/hsn/turboduck/flow/api/FlowControllerTests.java
git commit -m "feat: wrap flow controller void responses"
```

### Task 3: Add Global Exception Advice Returning `R<Void>`

**Files:**
- Create: `src/main/java/io/github/hsn/turboduck/flow/api/GlobalExceptionHandler.java`
- Modify: `src/test/java/io/github/hsn/turboduck/flow/api/FlowControllerTests.java`
- Test: `src/test/java/io/github/hsn/turboduck/flow/api/FlowControllerTests.java`

- [ ] **Step 1: Write the failing test for uncaught exception wrapping**

```java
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
            .andExpect(jsonPath("$.data").value(org.hamcrest.Matchers.nullValue()));
}
```

- [ ] **Step 2: Run the focused controller test to verify the exception test fails**

Run:

```bash
JAVA_HOME=/Users/huisunan/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home PATH=/Users/huisunan/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home/bin:$PATH ./mvnw -Dtest=FlowControllerTests test
```

Expected:

```text
The exception escapes the controller or no matching advice is found because `GlobalExceptionHandler` is not implemented yet.
```

- [ ] **Step 3: Write the minimal global exception advice**

```java
// src/main/java/io/github/hsn/turboduck/flow/api/GlobalExceptionHandler.java
package io.github.hsn.turboduck.flow.api;

import io.github.hsn.turboduck.flow.api.dto.R;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception.class)
    public R<Void> handleException(Exception exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) {
            message = "internal server error";
        }
        return R.fail(500, message);
    }
}
```

- [ ] **Step 4: Run the focused controller test to verify all controller assertions pass**

Run:

```bash
JAVA_HOME=/Users/huisunan/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home PATH=/Users/huisunan/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home/bin:$PATH ./mvnw -Dtest=FlowControllerTests test
```

Expected:

```text
BUILD SUCCESS
```

- [ ] **Step 5: Run the broader test suite to check for regressions**

Run:

```bash
JAVA_HOME=/Users/huisunan/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home PATH=/Users/huisunan/Library/Java/JavaVirtualMachines/corretto-25.0.2/Contents/Home/bin:$PATH ./mvnw test
```

Expected:

```text
BUILD SUCCESS
```

- [ ] **Step 6: Commit the exception advice slice**

```bash
git add src/main/java/io/github/hsn/turboduck/flow/api/GlobalExceptionHandler.java src/main/java/io/github/hsn/turboduck/flow/api/dto/R.java src/main/java/io/github/hsn/turboduck/flow/api/FlowController.java src/test/java/io/github/hsn/turboduck/flow/api/FlowControllerTests.java
git commit -m "feat: unify flow controller responses"
```

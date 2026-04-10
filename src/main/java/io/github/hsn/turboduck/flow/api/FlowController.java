package io.github.hsn.turboduck.flow.api;

import io.github.hsn.turboduck.flow.api.dto.ImportResponse;
import io.github.hsn.turboduck.flow.api.dto.PublishResponse;
import io.github.hsn.turboduck.flow.api.dto.R;
import io.github.hsn.turboduck.flow.application.FlowLifecycleService;
import io.github.hsn.turboduck.flow.application.FlowPublishService;
import io.github.hsn.turboduck.flow.definition.FlowDocument;
import io.github.hsn.turboduck.flow.importing.FlowImportService;
import io.github.hsn.turboduck.flow.persistence.entity.FlowVersionEntity;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/flows")
public class FlowController {

    private static final String API_IMPORT_SOURCE_PATH = "api:/api/flows/import";

    private final FlowPublishService flowPublishService;

    private final FlowLifecycleService flowLifecycleService;

    private final FlowImportService flowImportService;

    public FlowController(
            FlowPublishService flowPublishService,
            FlowLifecycleService flowLifecycleService,
            FlowImportService flowImportService
    ) {
        this.flowPublishService = flowPublishService;
        this.flowLifecycleService = flowLifecycleService;
        this.flowImportService = flowImportService;
    }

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
}

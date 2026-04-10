package io.github.hsn.turboduck.flow.importing;

import io.github.hsn.turboduck.flow.application.FlowDocumentMapper;
import io.github.hsn.turboduck.flow.definition.FlowDocument;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDefinitionEntity;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDraftEntity;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDefinitionMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDraftMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ByteArrayResource;

import static com.baomidou.mybatisplus.core.toolkit.Wrappers.lambdaQuery;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class FlowImportServiceTests {

    @Autowired
    private FlowImportService flowImportService;

    @Autowired
    private FlowDefinitionMapper flowDefinitionMapper;

    @Autowired
    private FlowDraftMapper flowDraftMapper;

    @Autowired
    private FlowDocumentMapper flowDocumentMapper;

    @Test
    void importsYamlIntoDefinitionAndDraft() throws Exception {
        ByteArrayResource resource = new ByteArrayResource("""
                code: order-import
                name: Order Import
                source:
                  type: amqp
                  config:
                    connection:
                      host: 127.0.0.1
                      port: 5672
                      virtualHost: /
                      username: guest
                      password: guest
                    consume:
                      queue: order.created
                      concurrency: 1
                      acknowledgeMode: auto
                nodes:
                  - id: filter-valid
                    type: filter
                    script:
                      language: groovy
                      content: |
                        payload != null
                """.getBytes());

        flowImportService.importDraft(resource, "classpath:flows/order-import.yaml");

        FlowDefinitionEntity definition = flowDefinitionMapper.selectOne(lambdaQuery(FlowDefinitionEntity.class)
                .eq(FlowDefinitionEntity::getCode, "order-import"));
        FlowDraftEntity draft = flowDraftMapper.selectOne(lambdaQuery(FlowDraftEntity.class)
                .eq(FlowDraftEntity::getFlowDefinitionId, definition.getId()));
        FlowDocument document = flowDocumentMapper.read(draft.getDefinitionJson());

        assertThat(definition).isNotNull();
        assertThat(definition.getSourceType()).isEqualTo("amqp");
        assertThat(draft).isNotNull();
        assertThat(document.getCode()).isEqualTo("order-import");
    }
}

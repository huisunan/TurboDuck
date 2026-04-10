package io.github.hsn.turboduck.flow.importing;

import io.github.hsn.turboduck.flow.application.FlowDocumentMapper;
import io.github.hsn.turboduck.flow.definition.FlowDocument;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDefinitionEntity;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDraftEntity;
import io.github.hsn.turboduck.flow.persistence.enums.FlowStatus;
import io.github.hsn.turboduck.flow.persistence.enums.RuntimeState;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDefinitionMapper;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDraftMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.util.Date;

import static com.baomidou.mybatisplus.core.toolkit.Wrappers.lambdaQuery;

/**
 * 流程导入服务
 *
 * <p>负责将 YAML 格式的流程配置文件导入系统，转换为流程文档并持久化。
 * 导入过程中会创建或更新流程定义（FlowDefinition）和流程草稿（FlowDraft）。</p>
 *
 * @author TurboDuck
 * @see YamlFlowImportReader
 * @see FlowDocumentMapper
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class FlowImportService {

    private final YamlFlowImportReader yamlReader;

    private final FlowDefinitionMapper definitions;

    private final FlowDraftMapper drafts;

    private final FlowDocumentMapper mapper;


    /**
     * 导入流程草稿
     *
     * <p>从指定的 YAML 资源文件中读取流程配置，转换为 FlowDocument 对象，
     * 然后创建或更新对应的流程定义和流程草稿记录。</p>
     *
     * <p>业务逻辑：
     * <ol>
     *   <li>使用 YamlFlowImportReader 解析 YAML 文件为 FlowDocument</li>
     *   <li>将 FlowDocument 序列化为 JSON</li>
     *   <li>根据流程编码查询流程定义，若不存在则创建，否则更新</li>
     *   <li>根据流程定义ID查询草稿，若不存在则创建，否则更新</li>
     * </ol>
     * </p>
     *
     * @param resource   YAML 格式的流程配置文件资源
     * @param sourcePath  流程配置的来源路径（如文件路径或URL）
     * @return 解析后的 FlowDocument 对象
     * @throws Exception 解析或持久化过程中可能抛出的异常
     */
    public FlowDocument importDraft(Resource resource, String sourcePath) throws Exception {
        FlowDocument document = yamlReader.read(resource);
        String json = mapper.write(document);
        Date now = new Date();
        log.debug(
                "importing flow draft, flowCode={}, sourceType={}, sourcePath={}",
                document.getCode(),
                document.getSource().getType(),
                sourcePath
        );
        FlowDefinitionEntity definition = definitions.selectOne(lambdaQuery(FlowDefinitionEntity.class)
                .eq(FlowDefinitionEntity::getCode, document.getCode()));
        if (definition == null) {
            definition = new FlowDefinitionEntity();
            definition.setCode(document.getCode());
            definition.setName(document.getName());
            definition.setDescription(sourcePath);
            definition.setSourceType(document.getSource().getType());
            definition.setStatus(FlowStatus.ACTIVE);
            definition.setRuntimeState(RuntimeState.STOPPED);
            definition.setCreatedAt(now);
            definition.setUpdatedAt(now);
            definitions.insert(definition);
            log.info("created flow definition during import, flowCode={}, definitionId={}", definition.getCode(), definition.getId());
        } else {
            definition.setName(document.getName());
            definition.setDescription(sourcePath);
            definition.setSourceType(document.getSource().getType());
            definition.setUpdatedAt(now);
            definitions.updateById(definition);
            log.debug("updated flow definition during import, flowCode={}, definitionId={}", definition.getCode(), definition.getId());
        }

        FlowDraftEntity draft = drafts.selectOne(lambdaQuery(FlowDraftEntity.class)
                .eq(FlowDraftEntity::getFlowDefinitionId, definition.getId()));
        if (draft == null) {
            draft = new FlowDraftEntity();
            draft.setFlowDefinitionId(definition.getId());
            draft.setDefinitionJson(json);
            draft.setChecksum(Integer.toHexString(json.hashCode()));
            draft.setUpdatedAt(now);
            drafts.insert(draft);
            log.info(
                    "created flow draft, flowCode={}, draftId={}, checksum={}",
                    document.getCode(),
                    draft.getId(),
                    draft.getChecksum()
            );
        } else {
            draft.setDefinitionJson(json);
            draft.setChecksum(Integer.toHexString(json.hashCode()));
            draft.setUpdatedAt(now);
            drafts.updateById(draft);
            log.info(
                    "updated flow draft, flowCode={}, draftId={}, checksum={}",
                    document.getCode(),
                    draft.getId(),
                    draft.getChecksum()
            );
        }
        return document;
    }
}

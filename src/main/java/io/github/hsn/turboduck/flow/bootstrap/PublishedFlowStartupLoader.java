package io.github.hsn.turboduck.flow.bootstrap;

import io.github.hsn.turboduck.flow.application.FlowLifecycleService;
import io.github.hsn.turboduck.flow.persistence.entity.FlowDefinitionEntity;
import io.github.hsn.turboduck.flow.persistence.mapper.FlowDefinitionMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * {@link org.springframework.context.annotation.Configuration Configuration} 配置类，用于在应用启动时自动启动已发布的流程。
 *
 * <p>该加载器扫描数据库中的所有流程定义，并启动所有设置了当前已发布版本的流程。
 * 这确保了已发布的流程在应用启动时立即可用并运行。
 *
 * <p>启动流程：
 * <ol>
 *   <li>从数据库查询所有流程定义</li>
 *   <li>过滤出具有当前已发布版本的流程（即 {@code currentPublishedVersionId} 不为 null）</li>
 *   <li>通过 {@link FlowLifecycleService} 启动每个已发布的流程</li>
 * </ol>
 *
 * @see FlowLifecycleService
 * @see FlowDefinitionMapper
 */
@Configuration
@Slf4j
public class PublishedFlowStartupLoader {

    /**
     * 创建 {@link ApplicationRunner}，用于在应用启动时加载并启动所有已发布的流程。
     *
     * <p>该方法在 Spring Boot 应用上下文完全初始化后自动执行。
     * 它从数据库中检索所有具有已发布版本的流程定义，并按顺序启动它们。
     *
     * <p>日志记录：INFO 级别记录整体扫描结果和每个启动的流程，
     * DEBUG 级别记录详细的流程识别信息。
     *
     * @param flowDefinitionMapper 用于从数据库查询流程定义的 Mapper
     * @param flowLifecycleService 用于管理流程生命周期（启动/停止流程）的服务
     * @return 执行已发布流程启动过程的 {@link ApplicationRunner}
     * @see ApplicationRunner
     * @see FlowLifecycleService#start(String)
     */
    @Bean
    public ApplicationRunner publishedFlowLoader(
            FlowDefinitionMapper flowDefinitionMapper,
            FlowLifecycleService flowLifecycleService
    ) {
        return args -> {
            List<FlowDefinitionEntity> publishedDefinitions = flowDefinitionMapper.selectList(null).stream()
                    .filter(definition -> definition.getCurrentPublishedVersionId() != null)
                    .toList();

            log.info("published flow startup scan finished, count={}", publishedDefinitions.size());

            for (FlowDefinitionEntity definition : publishedDefinitions) {
                log.debug(
                        "starting published flow on application startup, flowCode={}, publishedVersionId={}",
                        definition.getCode(),
                        definition.getCurrentPublishedVersionId()
                );
                flowLifecycleService.start(definition.getCode());
                log.info("published flow started on application startup, flowCode={}", definition.getCode());
            }
        };
    }
}

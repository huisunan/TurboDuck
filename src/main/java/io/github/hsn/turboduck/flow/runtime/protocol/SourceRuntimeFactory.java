package io.github.hsn.turboduck.flow.runtime.protocol;

import io.github.hsn.turboduck.flow.definition.FlowDocument;
import org.springframework.integration.dsl.IntegrationFlowBuilder;

/**
 * 按 source 类型创建入口适配器并启动 Flow 构建链。
 */
public interface SourceRuntimeFactory {

    String SOURCE_TYPE_AMQP = "amqp";

    /**
     * 判断当前工厂是否支持指定入口类型。
     */
    boolean supports(String sourceType);

    /**
     * 基于 Flow 定义创建带有 source 起点的 {@link IntegrationFlowBuilder}。
     */
    IntegrationFlowBuilder start(FlowDocument document);
}

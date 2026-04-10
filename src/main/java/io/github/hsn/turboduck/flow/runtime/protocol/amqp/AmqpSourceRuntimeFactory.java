package io.github.hsn.turboduck.flow.runtime.protocol.amqp;

import io.github.hsn.turboduck.flow.definition.ConnectionDefinition;
import io.github.hsn.turboduck.flow.definition.ConsumeDefinition;
import io.github.hsn.turboduck.flow.definition.FlowDocument;
import io.github.hsn.turboduck.flow.runtime.protocol.SourceRuntimeFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.listener.SimpleMessageListenerContainer;
import org.springframework.core.task.TaskExecutor;
import org.springframework.integration.amqp.dsl.Amqp;
import org.springframework.integration.dsl.IntegrationFlow;
import org.springframework.integration.dsl.IntegrationFlowBuilder;

/**
 * AMQP 协议源码运行时工厂，负责将 FlowDocument 中的 AMQP 配置编译为 Spring Integration 入站适配器。
 *
 * <p>该工厂创建以下组件：
 * <ul>
 *   <li>CachingConnectionFactory - RabbitMQ 连接工厂，用于建立与 RabbitMQ broker 的连接</li>
 *   <li>SimpleMessageListenerContainer - 消息监听容器，负责消费队列中的消息</li>
 *   <li>IntegrationFlow - Spring Integration 流程，通过 Amqp.inboundAdapter() 创建入站通道</li>
 * </ul>
 *
 * @see SourceRuntimeFactory
 * @see SimpleMessageListenerContainer
 * @see CachingConnectionFactory
 */
@Slf4j
public class AmqpSourceRuntimeFactory implements SourceRuntimeFactory {

    /** Spring 任务执行器，用于驱动消息监听容器的线程池 */
    private final TaskExecutor taskExecutor;

    /**
     * 构造一个 AMQP 源码运行时工厂实例。
     *
     * @param taskExecutor Spring 任务执行器，用于驱动消息监听线程
     */
    public AmqpSourceRuntimeFactory(TaskExecutor taskExecutor) {
        this.taskExecutor = taskExecutor;
    }

    /**
     * 判断该工厂是否支持指定的数据源类型。
     *
     * @param sourceType 数据源类型标识
     * @return 如果 sourceType 为 {@code "amqp"} 则返回 true，否则返回 false
     */
    @Override
    public boolean supports(String sourceType) {
        return SOURCE_TYPE_AMQP.equals(sourceType);
    }

    /**
     * 根据 FlowDocument 中的 AMQP 配置创建 Spring Integration 入站流程。
     *
     * <p>该方法执行以下操作：
     * <ol>
     *   <li>从 document 中提取连接配置（host、port、virtualHost、用户名、密码）和消费配置（queue、concurrency）</li>
     *   <li>创建 CachingConnectionFactory 并配置 RabbitMQ 连接参数</li>
     *   <li>创建 SimpleMessageListenerContainer 并配置队列名称、并发消费者数量和任务执行器</li>
     *   <li>通过 Amqp.inboundAdapter() 创建入站适配器，并包装为 IntegrationFlowBuilder 返回</li>
     * </ol>
     *
     * @param document 流程文档对象，包含源码配置信息
     * @return IntegrationFlowBuilder，用于构建 AMQP 入站 IntegrationFlow
     * @throws NullPointerException 如果 document 或其嵌套配置对象为 null
     */
    @Override
    public IntegrationFlowBuilder start(FlowDocument document) {
        // 提取连接配置和消费配置
        ConnectionDefinition connection = document.getSource().getConfig().getConnection();
        ConsumeDefinition consume = document.getSource().getConfig().getConsume();

        // 记录创建 AMQP 入站源码的详细配置信息
        log.debug(
                "creating amqp inbound source, flowCode={}, host={}, port={}, virtualHost={}, queue={}, concurrency={}",
                document.getCode(),
                connection.getHost(),
                connection.getPort(),
                connection.getVirtualHost(),
                consume.getQueue(),
                consume.getConcurrency()
        );

        // 创建 RabbitMQ 连接工厂
        CachingConnectionFactory connectionFactory = new CachingConnectionFactory(connection.getHost(), connection.getPort());
        connectionFactory.setVirtualHost(connection.getVirtualHost());
        connectionFactory.setUsername(connection.getUsername());
        connectionFactory.setPassword(connection.getPassword());

        // 创建消息监听容器，配置队列、并发数和任务执行器
        SimpleMessageListenerContainer container = new SimpleMessageListenerContainer(connectionFactory);
        container.setQueueNames(consume.getQueue());
        container.setConcurrentConsumers(consume.getConcurrency());
        container.setTaskExecutor(taskExecutor);

        // 记录 AMQP 入站源码创建成功
        log.info(
                "amqp inbound source created, flowCode={}, queue={}, concurrency={}",
                document.getCode(),
                consume.getQueue(),
                consume.getConcurrency()
        );

        // 返回 IntegrationFlowBuilder，通过入站适配器创建入站通道
        return IntegrationFlow.from(Amqp.inboundAdapter(container));
    }
}

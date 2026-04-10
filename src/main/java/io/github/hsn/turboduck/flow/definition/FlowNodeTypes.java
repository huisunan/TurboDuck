package io.github.hsn.turboduck.flow.definition;

/**
 * Flow 节点类型常量。
 */
public interface FlowNodeTypes {

    /**
     * 过滤节点。
     */
    String FILTER = "filter";

    /**
     * 转换节点。
     */
    String TRANSFORM = "transform";

    /**
     * 路由节点。
     */
    String ROUTER = "router";

    /**
     * 处理器节点。
     */
    String HANDLER = "handler";
}

package io.github.hsn.turboduck.flow.runtime;

import io.github.hsn.turboduck.flow.persistence.entity.FlowVersionEntity;

/**
 * 抽象运行时 Flow 的注册、启动、停止和版本切换行为。
 */
public interface ManagedFlowRegistry {

    /**
     * 用指定版本替换当前运行中的 Flow，并立即启动新版本。
     */
    void replace(String flowCode, FlowVersionEntity version);

    /**
     * 启动指定编码的已发布 Flow。
     */
    void start(String flowCode);

    /**
     * 停止指定编码的运行中 Flow。
     */
    void stop(String flowCode);

    /**
     * 将指定 Flow 回滚到目标版本并重新启动。
     */
    void rollback(String flowCode, FlowVersionEntity targetVersion);
}

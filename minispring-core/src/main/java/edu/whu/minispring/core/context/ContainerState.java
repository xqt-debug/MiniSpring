package edu.whu.minispring.core.context;

/**
 * 容器生命周期状态：NEW（仅可注册）-> RUNNING（仅可获取）-> CLOSED（已关闭）。
 */
public enum ContainerState {
    NEW,
    RUNNING,
    CLOSED
}

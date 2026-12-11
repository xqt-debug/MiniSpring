package edu.whu.minispring.core.exception;

/**
 * 在非法的容器生命周期状态（NEW / RUNNING / CLOSED）下调用操作时抛出。
 */
public class ContainerStateException extends MiniSpringException {
    public ContainerStateException(String message) {
        super(message);
    }
}

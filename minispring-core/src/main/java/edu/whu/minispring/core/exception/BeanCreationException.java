package edu.whu.minispring.core.exception;

/**
 * Bean 实例化、依赖注入、初始化回调或代理创建失败时抛出。
 */
public class BeanCreationException extends MiniSpringException {
    public BeanCreationException(String message) {
        super(message);
    }

    public BeanCreationException(String message, Throwable cause) {
        super(message, cause);
    }
}

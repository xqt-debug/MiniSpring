package edu.whu.minispring.core.exception;

/**
 * 按名称或类型找不到对应 Bean 定义时抛出。
 */
public class NoSuchBeanDefinitionException extends MiniSpringException {
    public NoSuchBeanDefinitionException(String message) {
        super(message);
    }
}

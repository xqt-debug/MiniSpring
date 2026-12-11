package edu.whu.minispring.core.exception;

/**
 * Bean 定义非法（如重复注册、抽象类/接口、构造器数量不为 1、生命周期方法签名错误）时抛出。
 */
public class BeanDefinitionException extends MiniSpringException {
    public BeanDefinitionException(String message) {
        super(message);
    }

    public BeanDefinitionException(String message, Throwable cause) {
        super(message, cause);
    }
}

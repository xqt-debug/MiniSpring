package edu.whu.minispring.core.exception;

/**
 * Thrown when a bean definition is invalid or duplicated.
 */
public class BeanDefinitionException extends MiniSpringException {
    public BeanDefinitionException(String message) {
        super(message);
    }

    public BeanDefinitionException(String message, Throwable cause) {
        super(message, cause);
    }
}

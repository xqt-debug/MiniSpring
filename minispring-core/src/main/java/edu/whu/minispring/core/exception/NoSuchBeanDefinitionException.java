package edu.whu.minispring.core.exception;

/**
 * Thrown when no matching bean definition is found by name or type.
 */
public class NoSuchBeanDefinitionException extends MiniSpringException {
    public NoSuchBeanDefinitionException(String message) {
        super(message);
    }
}

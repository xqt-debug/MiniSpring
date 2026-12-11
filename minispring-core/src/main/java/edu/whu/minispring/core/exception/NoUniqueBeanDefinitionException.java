package edu.whu.minispring.core.exception;

/**
 * Thrown when multiple bean definitions match a requested type without a @Qualifier.
 */
public class NoUniqueBeanDefinitionException extends MiniSpringException {
    public NoUniqueBeanDefinitionException(String message) {
        super(message);
    }
}

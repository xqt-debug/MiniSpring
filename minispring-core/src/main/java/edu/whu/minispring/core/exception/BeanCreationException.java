package edu.whu.minispring.core.exception;

/**
 * Thrown when instantiating, injecting, initializing, or proxying a bean fails.
 */
public class BeanCreationException extends MiniSpringException {
    public BeanCreationException(String message) {
        super(message);
    }

    public BeanCreationException(String message, Throwable cause) {
        super(message, cause);
    }
}

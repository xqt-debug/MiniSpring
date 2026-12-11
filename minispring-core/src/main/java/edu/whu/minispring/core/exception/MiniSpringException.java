package edu.whu.minispring.core.exception;

/**
 * Base runtime exception for all MiniSpring framework errors.
 */
public class MiniSpringException extends RuntimeException {
    public MiniSpringException(String message) {
        super(message);
    }

    public MiniSpringException(String message, Throwable cause) {
        super(message, cause);
    }
}

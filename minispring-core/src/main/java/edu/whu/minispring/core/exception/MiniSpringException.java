package edu.whu.minispring.core.exception;

/**
 * MiniSpring 框架所有运行时异常的基类。
 */
public class MiniSpringException extends RuntimeException {
    public MiniSpringException(String message) {
        super(message);
    }

    public MiniSpringException(String message, Throwable cause) {
        super(message, cause);
    }
}

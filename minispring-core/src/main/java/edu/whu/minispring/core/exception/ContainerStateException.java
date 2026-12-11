package edu.whu.minispring.core.exception;

/**
 * Thrown when an operation is invoked in an invalid container lifecycle state.
 */
public class ContainerStateException extends MiniSpringException {
    public ContainerStateException(String message) {
        super(message);
    }
}

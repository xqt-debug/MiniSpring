package edu.whu.minispring.core.exception;

/**
 * Thrown when the resolved bean instance cannot be assigned to the requested type
 * (e.g., requesting a JDK-proxied bean by its concrete implementation class).
 */
public class BeanTypeMismatchException extends MiniSpringException {
    public BeanTypeMismatchException(String message) {
        super(message);
    }
}

package edu.whu.minispring.core.exception;

import java.util.List;

/**
 * Thrown when a constructor circular dependency is detected.
 */
public class CircularDependencyException extends BeanCreationException {
    private final List<String> cyclePath;

    public CircularDependencyException(List<String> cyclePath) {
        super("Circular dependency detected: " + String.join(" -> ", cyclePath));
        this.cyclePath = List.copyOf(cyclePath);
    }

    public List<String> getCyclePath() {
        return cyclePath;
    }
}

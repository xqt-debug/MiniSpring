package edu.whu.minispring.core.exception;

import java.util.List;

/**
 * 检测到构造器循环依赖（如 A -> B -> A）时抛出，异常信息包含完整依赖环路。
 */
public class CircularDependencyException extends BeanCreationException {
    private final List<String> cyclePath;

    public CircularDependencyException(List<String> cyclePath) {
        super("检测到循环依赖: " + String.join(" -> ", cyclePath));
        this.cyclePath = List.copyOf(cyclePath);
    }

    public List<String> getCyclePath() {
        return cyclePath;
    }
}

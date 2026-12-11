package edu.whu.minispring.core.exception;

/**
 * 获取到的 Bean 实例无法转换为目标类型时抛出（例如按具体实现类请求已包装的 JDK 动态代理）。
 */
public class BeanTypeMismatchException extends MiniSpringException {
    public BeanTypeMismatchException(String message) {
        super(message);
    }
}

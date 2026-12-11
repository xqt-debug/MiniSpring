package edu.whu.minispring.core.exception;

/**
 * 按类型查找命中多个候选 Bean 且未通过 @Qualifier 指定名称时抛出。
 */
public class NoUniqueBeanDefinitionException extends MiniSpringException {
    public NoUniqueBeanDefinitionException(String message) {
        super(message);
    }
}

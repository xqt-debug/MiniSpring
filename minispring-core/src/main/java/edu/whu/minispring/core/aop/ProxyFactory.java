package edu.whu.minispring.core.aop;

/**
 * Creates a proxy around a bean target when AOP enhancement is required.
 */
public interface ProxyFactory {
    Object wrapIfNecessary(String beanName, Object target);
}

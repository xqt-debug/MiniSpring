package edu.whu.minispring.core.aop;

/**
 * 代理工厂接口（代理模式），在目标 Bean 需要 AOP 增强时生成代理对象。
 */
public interface ProxyFactory {
    Object wrapIfNecessary(String beanName, Object target);
}

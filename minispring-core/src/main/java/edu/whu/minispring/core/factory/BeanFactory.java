package edu.whu.minispring.core.factory;

/**
 * Core bean lookup interface implemented by DefaultBeanFactory and decorated by MetricsBeanFactory.
 */
public interface BeanFactory {
    Object getBean(String name);

    <T> T getBean(Class<T> requiredType);

    <T> T getBean(String name, Class<T> requiredType);
}

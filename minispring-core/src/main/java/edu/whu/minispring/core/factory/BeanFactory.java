package edu.whu.minispring.core.factory;

/**
 * 核心 Bean 查找接口，由 DefaultBeanFactory 实现并由 MetricsBeanFactory 装饰。
 */
public interface BeanFactory {
    Object getBean(String name);

    <T> T getBean(Class<T> requiredType);

    <T> T getBean(String name, Class<T> requiredType);
}

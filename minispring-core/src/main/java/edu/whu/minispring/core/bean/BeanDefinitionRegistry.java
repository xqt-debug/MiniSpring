package edu.whu.minispring.core.bean;

import java.util.Collection;
import java.util.List;

/**
 * Registry storing bean metadata definitions separated from object creation.
 */
public interface BeanDefinitionRegistry {
    void registerBeanDefinition(String name, BeanDefinition definition);

    BeanDefinition getBeanDefinition(String name);

    boolean containsBeanDefinition(String name);

    Collection<BeanDefinition> getAllBeanDefinitions();

    List<String> findBeanNamesForType(Class<?> requiredType);
}

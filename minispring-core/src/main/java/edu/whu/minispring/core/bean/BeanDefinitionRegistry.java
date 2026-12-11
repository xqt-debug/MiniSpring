package edu.whu.minispring.core.bean;

import java.util.Collection;
import java.util.List;

/**
 * Bean 定义注册表接口，将“登记元数据”与“创建/管理对象”职责彻底分离。
 */
public interface BeanDefinitionRegistry {
    void registerBeanDefinition(String name, BeanDefinition definition);

    BeanDefinition getBeanDefinition(String name);

    boolean containsBeanDefinition(String name);

    Collection<BeanDefinition> getAllBeanDefinitions();

    List<String> findBeanNamesForType(Class<?> requiredType);
}

package edu.whu.minispring.core.bean;

import edu.whu.minispring.core.exception.BeanDefinitionException;
import edu.whu.minispring.core.exception.NoSuchBeanDefinitionException;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 默认内存版 BeanDefinition 注册表，按注册顺序保存元数据且禁止重名覆盖。
 */
public class DefaultBeanDefinitionRegistry implements BeanDefinitionRegistry {
    private final Map<String, BeanDefinition> definitions = new LinkedHashMap<>();

    @Override
    public void registerBeanDefinition(String name, BeanDefinition definition) {
        if (name == null || name.isBlank()) {
            throw new BeanDefinitionException("Bean 名称不能为空或空白");
        }
        if (definitions.containsKey(name)) {
            throw new BeanDefinitionException("重复注册 Bean 名称: '" + name + "'");
        }
        definitions.put(name, definition);
    }

    @Override
    public BeanDefinition getBeanDefinition(String name) {
        BeanDefinition definition = definitions.get(name);
        if (definition == null) {
            throw new NoSuchBeanDefinitionException("未找到名为 '" + name + "' 的 Bean 定义");
        }
        return definition;
    }

    @Override
    public boolean containsBeanDefinition(String name) {
        return definitions.containsKey(name);
    }

    @Override
    public Collection<BeanDefinition> getAllBeanDefinitions() {
        return Collections.unmodifiableCollection(definitions.values());
    }

    @Override
    public List<String> findBeanNamesForType(Class<?> requiredType) {
        if (requiredType == null) {
            throw new IllegalArgumentException("目标类型不能为空");
        }
        List<String> matches = new ArrayList<>();
        for (BeanDefinition definition : definitions.values()) {
            if (requiredType.isAssignableFrom(definition.getBeanClass())) {
                matches.add(definition.getName());
            }
        }
        return matches;
    }
}

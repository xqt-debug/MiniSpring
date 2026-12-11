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
 * Default in-memory registry for bean definitions preserving registration order.
 */
public class DefaultBeanDefinitionRegistry implements BeanDefinitionRegistry {
    private final Map<String, BeanDefinition> definitions = new LinkedHashMap<>();

    @Override
    public void registerBeanDefinition(String name, BeanDefinition definition) {
        if (name == null || name.isBlank()) {
            throw new BeanDefinitionException("Bean name must not be null or blank");
        }
        if (definitions.containsKey(name)) {
            throw new BeanDefinitionException("Duplicate bean registration for name: '" + name + "'");
        }
        definitions.put(name, definition);
    }

    @Override
    public BeanDefinition getBeanDefinition(String name) {
        BeanDefinition definition = definitions.get(name);
        if (definition == null) {
            throw new NoSuchBeanDefinitionException("No bean named '" + name + "' is registered");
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
            throw new IllegalArgumentException("Required type must not be null");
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

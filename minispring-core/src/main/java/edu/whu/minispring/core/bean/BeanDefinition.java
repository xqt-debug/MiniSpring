package edu.whu.minispring.core.bean;

import java.util.Objects;

/**
 * Immutable metadata describing a registered bean without instantiating it.
 */
public final class BeanDefinition {
    private final String name;
    private final Class<?> beanClass;
    private final ScopeType scopeType;

    public BeanDefinition(String name, Class<?> beanClass, ScopeType scopeType) {
        this.name = Objects.requireNonNull(name, "Bean name must not be null");
        this.beanClass = Objects.requireNonNull(beanClass, "Bean class must not be null");
        this.scopeType = Objects.requireNonNull(scopeType, "Scope type must not be null");
    }

    public String getName() {
        return name;
    }

    public Class<?> getBeanClass() {
        return beanClass;
    }

    public ScopeType getScopeType() {
        return scopeType;
    }

    @Override
    public String toString() {
        return "BeanDefinition{name='" + name + "', beanClass=" + beanClass.getName() + ", scope=" + scopeType + "}";
    }
}

package edu.whu.minispring.core.bean;

import java.util.Objects;

/**
 * 不可变的 Bean 定义元数据，只描述名称、实现类与作用域，不负责实例化对象。
 */
public final class BeanDefinition {
    private final String name;
    private final Class<?> beanClass;
    private final ScopeType scopeType;

    public BeanDefinition(String name, Class<?> beanClass, ScopeType scopeType) {
        this.name = Objects.requireNonNull(name, "Bean 名称不能为空");
        this.beanClass = Objects.requireNonNull(beanClass, "Bean 类型不能为空");
        this.scopeType = Objects.requireNonNull(scopeType, "Bean 作用域不能为空");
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

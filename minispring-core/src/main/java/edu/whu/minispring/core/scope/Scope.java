package edu.whu.minispring.core.scope;

import java.util.function.Supplier;

/**
 * 作用域策略接口（策略模式），定义不同作用域下获取与缓存 Bean 实例的规则。
 */
public interface Scope {
    Object get(String name, Supplier<Object> objectFactory);

    void clear();
}

package edu.whu.minispring.core.scope;

import java.util.function.Supplier;

/**
 * 原型作用域策略：每次请求均调用工厂创建全新实例，不做缓存。
 */
public class PrototypeScope implements Scope {
    @Override
    public Object get(String name, Supplier<Object> objectFactory) {
        return objectFactory.get();
    }

    @Override
    public void clear() {
        // 原型作用域不持有实例缓存，无需清理
    }
}

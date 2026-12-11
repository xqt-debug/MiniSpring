package edu.whu.minispring.core.scope;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * 单例作用域策略：按名称缓存最终对外对象（若已增强则为 JDK 代理）。
 * 创建过程中抛出异常的对象不会写入缓存。
 */
public class SingletonScope implements Scope {
    private final Map<String, Object> singletonCache = new LinkedHashMap<>();

    @Override
    public Object get(String name, Supplier<Object> objectFactory) {
        Object existing = singletonCache.get(name);
        if (existing != null) {
            return existing;
        }
        Object created = objectFactory.get();
        singletonCache.put(name, created);
        return created;
    }

    @Override
    public void clear() {
        singletonCache.clear();
    }
}

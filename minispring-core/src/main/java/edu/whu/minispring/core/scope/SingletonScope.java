package edu.whu.minispring.core.scope;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Singleton scope strategy: caches the exposed bean instance (proxy if enhanced) per name.
 * Failed creations never enter the cache.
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

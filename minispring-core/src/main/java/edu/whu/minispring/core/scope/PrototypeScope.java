package edu.whu.minispring.core.scope;

import java.util.function.Supplier;

/**
 * Prototype scope strategy: creates a brand-new instance on every request without caching.
 */
public class PrototypeScope implements Scope {
    @Override
    public Object get(String name, Supplier<Object> objectFactory) {
        return objectFactory.get();
    }

    @Override
    public void clear() {
        // Prototype scope maintains no cache.
    }
}

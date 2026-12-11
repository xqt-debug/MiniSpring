package edu.whu.minispring.core.scope;

import java.util.function.Supplier;

/**
 * Strategy interface defining how bean instances are obtained and cached by scope.
 */
public interface Scope {
    Object get(String name, Supplier<Object> objectFactory);

    void clear();
}

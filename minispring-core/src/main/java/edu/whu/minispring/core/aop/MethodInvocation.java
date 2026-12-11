package edu.whu.minispring.core.aop;

import java.lang.reflect.Method;

/**
 * Encapsulates a single proxied method invocation moving through an interceptor chain.
 */
public interface MethodInvocation {
    Object getTarget();

    Method getMethod();

    Object[] getArguments();

    Object proceed() throws Throwable;
}

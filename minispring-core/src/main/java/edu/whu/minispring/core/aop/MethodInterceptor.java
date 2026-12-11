package edu.whu.minispring.core.aop;

/**
 * Chain of Responsibility handler that intercepts a proxied method invocation.
 */
public interface MethodInterceptor {
    Object invoke(MethodInvocation invocation) throws Throwable;
}

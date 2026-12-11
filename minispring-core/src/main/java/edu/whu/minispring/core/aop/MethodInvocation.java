package edu.whu.minispring.core.aop;

import java.lang.reflect.Method;

/**
 * 单次代理方法调用上下文，封装目标对象、方法、参数与推进拦截器链的 proceed() 操作。
 */
public interface MethodInvocation {
    Object getTarget();

    Method getMethod();

    Object[] getArguments();

    Object proceed() throws Throwable;
}

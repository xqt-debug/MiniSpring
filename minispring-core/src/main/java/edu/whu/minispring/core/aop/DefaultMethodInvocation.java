package edu.whu.minispring.core.aop;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;

/**
 * Per-call invocation context that advances through interceptors sequentially via proceed().
 */
public class DefaultMethodInvocation implements MethodInvocation {
    private final Object target;
    private final Method targetMethod;
    private final Object[] arguments;
    private final List<MethodInterceptor> interceptors;
    private int currentIndex = 0;

    public DefaultMethodInvocation(
            Object target,
            Method targetMethod,
            Object[] arguments,
            List<MethodInterceptor> interceptors) {
        this.target = target;
        this.targetMethod = targetMethod;
        this.arguments = arguments == null ? new Object[0] : arguments;
        this.interceptors = List.copyOf(interceptors);
    }

    @Override
    public Object getTarget() {
        return target;
    }

    @Override
    public Method getMethod() {
        return targetMethod;
    }

    @Override
    public Object[] getArguments() {
        return arguments;
    }

    @Override
    public Object proceed() throws Throwable {
        if (currentIndex < interceptors.size()) {
            MethodInterceptor interceptor = interceptors.get(currentIndex++);
            return interceptor.invoke(this);
        }
        try {
            return targetMethod.invoke(target, arguments);
        } catch (InvocationTargetException ex) {
            throw ex.getTargetException();
        }
    }
}

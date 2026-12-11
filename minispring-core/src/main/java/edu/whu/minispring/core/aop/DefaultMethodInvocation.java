package edu.whu.minispring.core.aop;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;

/**
 * 默认方法调用上下文（每次代理调用新建一个实例），按顺序推进拦截器链并最终执行目标方法一次。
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
            return interceptors.get(currentIndex++).invoke(this);
        }
        try {
            return targetMethod.invoke(target, arguments);
        } catch (InvocationTargetException ex) {
            // 拆包反射异常，保证业务原始异常原样向调用方传播
            throw ex.getTargetException();
        }
    }
}

package edu.whu.minispring.core.aop;

import edu.whu.minispring.core.annotation.Monitored;
import edu.whu.minispring.core.exception.BeanCreationException;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 基于接口的 JDK 动态代理工厂。
 * 固定拦截器链顺序：LoggingInterceptor（外层）-> TimingInterceptor（内层）-> 目标方法。
 */
public class JdkProxyFactory implements ProxyFactory {
    private final List<MethodInterceptor> interceptors;

    public JdkProxyFactory(TraceRecorder traceRecorder) {
        this.interceptors = List.of(
                new LoggingInterceptor(traceRecorder),
                new TimingInterceptor(traceRecorder)
        );
    }

    @Override
    public Object wrapIfNecessary(String beanName, Object target) {
        Class<?> targetClass = target.getClass();
        if (!hasMonitoredPublicMethod(targetClass)) {
            return target;
        }
        Class<?>[] interfaces = collectAllInterfaces(targetClass);
        if (interfaces.length == 0) {
            throw new BeanCreationException(
                    "Bean '" + beanName + "'（类型 " + targetClass.getName()
                            + "）标注了 @Monitored 但未实现任何接口（implements no interfaces），JDK 动态代理无法增强");
        }
        return Proxy.newProxyInstance(
                targetClass.getClassLoader(),
                interfaces,
                (proxy, method, args) -> handleInvocation(target, targetClass, method, args)
        );
    }

    private Object handleInvocation(Object target, Class<?> targetClass, Method method, Object[] args)
            throws Throwable {
        // Object 通用方法（equals/hashCode/toString）直接转发，不进入拦截器链
        if (method.getDeclaringClass() == Object.class) {
            return invokeDirect(method, target, args);
        }
        Method implMethod = targetClass.getMethod(method.getName(), method.getParameterTypes());
        if (implMethod.isAnnotationPresent(Monitored.class)) {
            return new DefaultMethodInvocation(target, implMethod, args, interceptors).proceed();
        }
        return invokeDirect(implMethod, target, args);
    }

    private Object invokeDirect(Method method, Object target, Object[] args) throws Throwable {
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException ex) {
            throw ex.getTargetException();
        }
    }

    private boolean hasMonitoredPublicMethod(Class<?> targetClass) {
        for (Method method : targetClass.getMethods()) {
            if (method.getDeclaringClass() != Object.class && method.isAnnotationPresent(Monitored.class)) {
                return true;
            }
        }
        return false;
    }

    private Class<?>[] collectAllInterfaces(Class<?> targetClass) {
        Set<Class<?>> interfaces = new LinkedHashSet<>();
        for (Class<?> current = targetClass; current != null && current != Object.class; current = current.getSuperclass()) {
            Collections.addAll(interfaces, current.getInterfaces());
        }
        return interfaces.toArray(new Class<?>[0]);
    }
}

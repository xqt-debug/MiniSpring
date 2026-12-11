package edu.whu.minispring.core.aop;

import edu.whu.minispring.core.annotation.Monitored;
import edu.whu.minispring.core.exception.BeanCreationException;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * JDK interface-based dynamic proxy factory.
 * Applies a fixed interceptor chain: LoggingInterceptor (outer) -> TimingInterceptor (inner) -> target.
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
                    "Bean '" + beanName + "' of class " + targetClass.getName()
                            + " has @Monitored methods but implements no interfaces; "
                            + "JDK dynamic proxy requires at least one interface.");
        }
        return Proxy.newProxyInstance(
                targetClass.getClassLoader(),
                interfaces,
                (proxy, method, args) -> {
                    if (method.getDeclaringClass() == Object.class) {
                        try {
                            return method.invoke(target, args);
                        } catch (InvocationTargetException ex) {
                            throw ex.getTargetException();
                        }
                    }
                    Method implMethod = targetClass.getMethod(method.getName(), method.getParameterTypes());
                    if (implMethod.isAnnotationPresent(Monitored.class)) {
                        DefaultMethodInvocation invocation =
                                new DefaultMethodInvocation(target, implMethod, args, interceptors);
                        return invocation.proceed();
                    }
                    try {
                        return implMethod.invoke(target, args);
                    } catch (InvocationTargetException ex) {
                        throw ex.getTargetException();
                    }
                }
        );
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
        Class<?> current = targetClass;
        while (current != null && current != Object.class) {
            for (Class<?> iface : current.getInterfaces()) {
                interfaces.add(iface);
            }
            current = current.getSuperclass();
        }
        return interfaces.toArray(new Class<?>[0]);
    }
}

package edu.whu.minispring.core.factory;

import edu.whu.minispring.core.annotation.Destroy;
import edu.whu.minispring.core.annotation.Init;
import edu.whu.minispring.core.exception.BeanCreationException;
import edu.whu.minispring.core.exception.BeanDefinitionException;
import edu.whu.minispring.core.exception.MiniSpringException;

import java.lang.annotation.Annotation;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages @Init and @Destroy lifecycle callbacks on raw bean target instances.
 * Tracks successfully initialized singletons and destroys them in reverse initialization order.
 */
public class LifecycleManager {

    private record SingletonEntry(String beanName, Object rawTarget) {
    }

    private final List<SingletonEntry> initializedSingletons = new ArrayList<>();

    public void invokeInitCallbacks(String beanName, Object rawTarget) {
        List<Method> initMethods = findLifecycleMethods(beanName, rawTarget.getClass(), Init.class);
        for (Method method : initMethods) {
            try {
                method.invoke(rawTarget);
            } catch (InvocationTargetException ex) {
                Throwable cause = ex.getTargetException();
                throw new BeanCreationException(
                        "@Init method '" + method.getName() + "' failed on bean '" + beanName + "': " + cause.getMessage(),
                        cause);
            } catch (IllegalAccessException ex) {
                throw new BeanCreationException(
                        "Cannot invoke @Init method '" + method.getName() + "' on bean '" + beanName + "'", ex);
            }
        }
    }

    public void registerSingletonForDestruction(String beanName, Object rawTarget) {
        initializedSingletons.add(new SingletonEntry(beanName, rawTarget));
    }

    public void destroySingletons() {
        List<SingletonEntry> toDestroy = new ArrayList<>(initializedSingletons);
        initializedSingletons.clear();

        List<Throwable> errors = new ArrayList<>();
        for (int i = toDestroy.size() - 1; i >= 0; i--) {
            SingletonEntry entry = toDestroy.get(i);
            List<Method> destroyMethods;
            try {
                destroyMethods = findLifecycleMethods(entry.beanName(), entry.rawTarget().getClass(), Destroy.class);
            } catch (RuntimeException ex) {
                errors.add(ex);
                continue;
            }
            for (Method method : destroyMethods) {
                try {
                    method.invoke(entry.rawTarget());
                } catch (InvocationTargetException ex) {
                    errors.add(new MiniSpringException(
                            "@Destroy method '" + method.getName() + "' failed on singleton bean '"
                                    + entry.beanName() + "': " + ex.getTargetException().getMessage(),
                            ex.getTargetException()));
                } catch (Throwable ex) {
                    errors.add(new MiniSpringException(
                            "Failed to invoke @Destroy method '" + method.getName()
                                    + "' on singleton bean '" + entry.beanName() + "'", ex));
                }
            }
        }

        if (!errors.isEmpty()) {
            MiniSpringException aggregate = new MiniSpringException(
                    "One or more errors occurred during singleton destruction (" + errors.size() + " error(s)): "
                            + errors.get(0).getMessage(),
                    errors.get(0));
            for (int i = 1; i < errors.size(); i++) {
                aggregate.addSuppressed(errors.get(i));
            }
            throw aggregate;
        }
    }

    private List<Method> findLifecycleMethods(
            String beanName, Class<?> targetClass, Class<? extends Annotation> annotationType) {
        List<Method> result = new ArrayList<>();
        for (Method method : targetClass.getDeclaredMethods()) {
            if (method.isAnnotationPresent(annotationType)) {
                validateLifecycleMethod(beanName, method, annotationType);
                result.add(method);
            }
        }
        return result;
    }

    private void validateLifecycleMethod(
            String beanName, Method method, Class<? extends Annotation> annotationType) {
        if (!Modifier.isPublic(method.getModifiers())
                || method.getParameterCount() != 0
                || method.getReturnType() != void.class) {
            throw new BeanDefinitionException(
                    "@" + annotationType.getSimpleName() + " method '" + method.getName()
                            + "' on bean '" + beanName + "' must be public, no-arg, and return void");
        }
    }
}

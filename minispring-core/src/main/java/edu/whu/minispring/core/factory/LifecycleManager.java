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
 * 生命周期管理器：
 * 在原始目标对象上执行 @Init 与 @Destroy 回调，并按单例成功初始化顺序的逆序进行销毁。
 */
public class LifecycleManager {

    private record SingletonEntry(String beanName, Object rawTarget) {
    }

    private final List<SingletonEntry> initializedSingletons = new ArrayList<>();

    public void invokeInitCallbacks(String beanName, Object rawTarget) {
        for (Method method : findLifecycleMethods(beanName, rawTarget.getClass(), Init.class)) {
            try {
                method.invoke(rawTarget);
            } catch (InvocationTargetException ex) {
                Throwable cause = ex.getTargetException();
                throw new BeanCreationException(
                        "Bean '" + beanName + "' 的 @Init 方法 '" + method.getName() + "' 执行失败: " + cause.getMessage(),
                        cause);
            } catch (IllegalAccessException ex) {
                throw new BeanCreationException(
                        "无法访问 Bean '" + beanName + "' 的 @Init 方法 '" + method.getName() + "'", ex);
            }
        }
    }

    /** 仅登记已成功初始化并完成代理包装的单例原始目标对象。 */
    public void registerSingletonForDestruction(String beanName, Object rawTarget) {
        initializedSingletons.add(new SingletonEntry(beanName, rawTarget));
    }

    /** 按初始化逆序销毁全部单例；某个 @Destroy 抛异常时继续清理其余单例，最后统一报错。 */
    public void destroySingletons() {
        List<SingletonEntry> toDestroy = new ArrayList<>(initializedSingletons);
        initializedSingletons.clear();

        List<Throwable> errors = new ArrayList<>();
        for (int i = toDestroy.size() - 1; i >= 0; i--) {
            destroyOne(toDestroy.get(i), errors);
        }

        if (!errors.isEmpty()) {
            MiniSpringException aggregate = new MiniSpringException(
                    "单例销毁过程中出现 " + errors.size() + " 个异常: " + errors.get(0).getMessage(),
                    errors.get(0));
            for (int i = 1; i < errors.size(); i++) {
                aggregate.addSuppressed(errors.get(i));
            }
            throw aggregate;
        }
    }

    private void destroyOne(SingletonEntry entry, List<Throwable> errors) {
        List<Method> destroyMethods;
        try {
            destroyMethods = findLifecycleMethods(entry.beanName(), entry.rawTarget().getClass(), Destroy.class);
        } catch (RuntimeException ex) {
            errors.add(ex);
            return;
        }
        for (Method method : destroyMethods) {
            try {
                method.invoke(entry.rawTarget());
            } catch (InvocationTargetException ex) {
                errors.add(new MiniSpringException(
                        "单例 Bean '" + entry.beanName() + "' 的 @Destroy 方法 '"
                                + method.getName() + "' 执行失败: " + ex.getTargetException().getMessage(),
                        ex.getTargetException()));
            } catch (Throwable ex) {
                errors.add(new MiniSpringException(
                        "调用单例 Bean '" + entry.beanName() + "' 的 @Destroy 方法 '" + method.getName() + "' 失败", ex));
            }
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
                    "Bean '" + beanName + "' 的 @" + annotationType.getSimpleName()
                            + " 方法 '" + method.getName() + "' 必须是 public 无参 void 方法");
        }
    }
}

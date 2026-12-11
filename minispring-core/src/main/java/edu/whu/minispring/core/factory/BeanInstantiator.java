package edu.whu.minispring.core.factory;

import edu.whu.minispring.core.annotation.Qualifier;
import edu.whu.minispring.core.bean.BeanDefinition;
import edu.whu.minispring.core.exception.BeanCreationException;
import edu.whu.minispring.core.exception.BeanDefinitionException;
import edu.whu.minispring.core.exception.MiniSpringException;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;

/**
 * 通用反射对象创建器（工厂思想）：
 * 不依赖任何具体业务类，校验唯一 public 构造器并完成构造器参数依赖解析与实例化。
 */
public class BeanInstantiator {

    /** 构造器依赖解析回调接口，由 DefaultBeanFactory 内部提供。 */
    public interface DependencyResolver {
        Object resolveByType(Class<?> requiredType);

        Object resolveByNameAndType(String beanName, Class<?> requiredType);
    }

    public Object instantiate(BeanDefinition definition, DependencyResolver resolver) {
        Class<?> beanClass = definition.getBeanClass();
        String beanName = definition.getName();
        validateConcreteClass(beanName, beanClass);

        Constructor<?>[] publicConstructors = beanClass.getConstructors();
        if (publicConstructors.length != 1) {
            throw new BeanDefinitionException(
                    "Bean '" + beanName + "'（" + beanClass.getName()
                            + "）必须恰好有一个 public 构造器，实际找到 " + publicConstructors.length + " 个");
        }

        Constructor<?> constructor = publicConstructors[0];
        Object[] args = resolveArguments(beanName, constructor.getParameters(), resolver);
        try {
            return constructor.newInstance(args);
        } catch (InvocationTargetException ex) {
            Throwable cause = ex.getTargetException();
            if (cause instanceof MiniSpringException mse) {
                throw mse;
            }
            throw new BeanCreationException("构造 Bean '" + beanName + "' 时抛出异常: " + cause.getMessage(), cause);
        } catch (ReflectiveOperationException ex) {
            throw new BeanCreationException("反射创建 Bean '" + beanName + "' 失败: " + beanClass.getName(), ex);
        }
    }

    private Object[] resolveArguments(String beanName, Parameter[] parameters, DependencyResolver resolver) {
        Object[] args = new Object[parameters.length];
        for (int i = 0; i < parameters.length; i++) {
            Parameter parameter = parameters[i];
            Class<?> paramType = parameter.getType();
            if (paramType.isPrimitive()) {
                throw new BeanCreationException(
                        "Bean '" + beanName + "' 不支持基本类型构造参数: " + parameter.getName());
            }

            Qualifier qualifier = parameter.getAnnotation(Qualifier.class);
            Object dependency = (qualifier != null)
                    ? resolver.resolveByNameAndType(qualifier.value(), paramType)
                    : resolver.resolveByType(paramType);
            if (dependency == null) {
                throw new BeanCreationException(
                        "Bean '" + beanName + "' 第 " + i + " 个依赖参数解析结果为 null: " + paramType.getName());
            }
            args[i] = dependency;
        }
        return args;
    }

    private void validateConcreteClass(String beanName, Class<?> beanClass) {
        if (beanClass.isInterface()
                || Modifier.isAbstract(beanClass.getModifiers())
                || beanClass.isEnum()
                || beanClass.isAnnotation()
                || beanClass.isPrimitive()) {
            throw new BeanDefinitionException(
                    "Bean '" + beanName + "' 必须是可实例化的具体类: " + beanClass.getName());
        }
    }
}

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
 * Generic reflective object creator (Factory concept) that instantiates arbitrary bean classes
 * via their single public constructor and resolves constructor dependencies.
 */
public class BeanInstantiator {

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
                    "Bean '" + beanName + "' of class " + beanClass.getName()
                            + " must have exactly one public constructor, but found "
                            + publicConstructors.length);
        }

        Constructor<?> constructor = publicConstructors[0];
        Parameter[] parameters = constructor.getParameters();
        Object[] args = new Object[parameters.length];

        for (int i = 0; i < parameters.length; i++) {
            Parameter parameter = parameters[i];
            Class<?> paramType = parameter.getType();
            if (paramType.isPrimitive()) {
                throw new BeanCreationException(
                        "Primitive constructor parameter '" + parameter.getName()
                                + "' is not supported for bean '" + beanName + "'");
            }

            Qualifier qualifier = parameter.getAnnotation(Qualifier.class);
            Object dependency;
            if (qualifier != null) {
                dependency = resolver.resolveByNameAndType(qualifier.value(), paramType);
            } else {
                dependency = resolver.resolveByType(paramType);
            }
            if (dependency == null) {
                throw new BeanCreationException(
                        "Resolved null dependency for parameter " + i + " (" + paramType.getName()
                                + ") of bean '" + beanName + "'");
            }
            args[i] = dependency;
        }

        try {
            return constructor.newInstance(args);
        } catch (InvocationTargetException ex) {
            Throwable targetEx = ex.getTargetException();
            if (targetEx instanceof MiniSpringException mse) {
                throw mse;
            }
            throw new BeanCreationException(
                    "Constructor threw exception while creating bean '" + beanName + "': " + targetEx.getMessage(),
                    targetEx);
        } catch (ReflectiveOperationException ex) {
            throw new BeanCreationException(
                    "Failed to instantiate bean '" + beanName + "' of class " + beanClass.getName(), ex);
        }
    }

    private void validateConcreteClass(String beanName, Class<?> beanClass) {
        int modifiers = beanClass.getModifiers();
        if (beanClass.isInterface()
                || Modifier.isAbstract(modifiers)
                || beanClass.isEnum()
                || beanClass.isAnnotation()
                || beanClass.isPrimitive()) {
            throw new BeanDefinitionException(
                    "Bean '" + beanName + "' class must be a concrete instantiable class: " + beanClass.getName());
        }
    }
}

package edu.whu.minispring.core.factory;

import edu.whu.minispring.core.aop.ProxyFactory;
import edu.whu.minispring.core.bean.BeanDefinition;
import edu.whu.minispring.core.bean.BeanDefinitionRegistry;
import edu.whu.minispring.core.bean.ScopeType;
import edu.whu.minispring.core.exception.BeanTypeMismatchException;
import edu.whu.minispring.core.exception.CircularDependencyException;
import edu.whu.minispring.core.exception.NoSuchBeanDefinitionException;
import edu.whu.minispring.core.exception.NoUniqueBeanDefinitionException;
import edu.whu.minispring.core.scope.PrototypeScope;
import edu.whu.minispring.core.scope.Scope;
import edu.whu.minispring.core.scope.SingletonScope;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Default BeanFactory coordinating definition lookup, scope strategies, constructor DI,
 * circular dependency detection, lifecycle callbacks, and JDK dynamic proxy wrapping.
 * Internal recursive dependency resolution calls internal methods directly without
 * triggering external MetricsBeanFactory counters.
 */
public class DefaultBeanFactory implements BeanFactory {
    private final BeanDefinitionRegistry registry;
    private final Map<ScopeType, Scope> scopes;
    private final BeanInstantiator instantiator;
    private final LifecycleManager lifecycleManager;
    private final ProxyFactory proxyFactory;
    private final Set<String> currentlyInCreation = new LinkedHashSet<>();

    public DefaultBeanFactory(
            BeanDefinitionRegistry registry,
            BeanInstantiator instantiator,
            LifecycleManager lifecycleManager,
            ProxyFactory proxyFactory) {
        this.registry = registry;
        this.instantiator = instantiator;
        this.lifecycleManager = lifecycleManager;
        this.proxyFactory = proxyFactory;
        this.scopes = new EnumMap<>(ScopeType.class);
        this.scopes.put(ScopeType.SINGLETON, new SingletonScope());
        this.scopes.put(ScopeType.PROTOTYPE, new PrototypeScope());
    }

    @Override
    public Object getBean(String name) {
        return internalGetBean(name);
    }

    @Override
    public <T> T getBean(Class<T> requiredType) {
        return internalGetBean(requiredType);
    }

    @Override
    public <T> T getBean(String name, Class<T> requiredType) {
        return internalGetBean(name, requiredType);
    }

    private Object internalGetBean(String name) {
        BeanDefinition definition = registry.getBeanDefinition(name);
        Scope scope = scopes.get(definition.getScopeType());
        return scope.get(name, () -> createBean(definition));
    }

    private <T> T internalGetBean(Class<T> requiredType) {
        List<String> matches = registry.findBeanNamesForType(requiredType);
        if (matches.isEmpty()) {
            throw new NoSuchBeanDefinitionException(
                    "No bean of type " + requiredType.getName() + " is registered");
        }
        if (matches.size() > 1) {
            throw new NoUniqueBeanDefinitionException(
                    "Expected single matching bean for type " + requiredType.getName()
                            + ", but found " + matches.size() + ": " + matches
                            + ". Use @Qualifier to disambiguate.");
        }
        return internalGetBean(matches.get(0), requiredType);
    }

    private <T> T internalGetBean(String name, Class<T> requiredType) {
        BeanDefinition definition = registry.getBeanDefinition(name);
        if (!requiredType.isAssignableFrom(definition.getBeanClass())) {
            throw new BeanTypeMismatchException(
                    "Bean named '" + name + "' of class " + definition.getBeanClass().getName()
                            + " is not assignable to required type " + requiredType.getName());
        }
        Object exposedBean = internalGetBean(name);
        if (!requiredType.isInstance(exposedBean)) {
            throw new BeanTypeMismatchException(
                    "Bean named '" + name + "' is exposed as " + exposedBean.getClass().getName()
                            + " (JDK dynamic proxy) and cannot be cast to " + requiredType.getName()
                            + ". Request this bean via its business interface instead.");
        }
        return requiredType.cast(exposedBean);
    }

    private Object createBean(BeanDefinition definition) {
        String beanName = definition.getName();
        if (currentlyInCreation.contains(beanName)) {
            throw new CircularDependencyException(buildCyclePath(beanName));
        }
        currentlyInCreation.add(beanName);
        try {
            BeanInstantiator.DependencyResolver resolver = new BeanInstantiator.DependencyResolver() {
                @Override
                public Object resolveByType(Class<?> requiredType) {
                    return internalGetBean(requiredType);
                }

                @Override
                public Object resolveByNameAndType(String dependencyName, Class<?> requiredType) {
                    return internalGetBean(dependencyName, requiredType);
                }
            };
            Object rawTarget = instantiator.instantiate(definition, resolver);
            lifecycleManager.invokeInitCallbacks(beanName, rawTarget);
            Object exposedObject = proxyFactory.wrapIfNecessary(beanName, rawTarget);
            if (definition.getScopeType() == ScopeType.SINGLETON) {
                lifecycleManager.registerSingletonForDestruction(beanName, rawTarget);
            }
            return exposedObject;
        } finally {
            currentlyInCreation.remove(beanName);
        }
    }

    private List<String> buildCyclePath(String repeatingBeanName) {
        List<String> cycle = new ArrayList<>();
        boolean inCycle = false;
        for (String name : currentlyInCreation) {
            if (name.equals(repeatingBeanName)) {
                inCycle = true;
            }
            if (inCycle) {
                cycle.add(name);
            }
        }
        cycle.add(repeatingBeanName);
        return cycle;
    }

    public void destroyAndClear() {
        try {
            lifecycleManager.destroySingletons();
        } finally {
            for (Scope scope : scopes.values()) {
                scope.clear();
            }
        }
    }
}

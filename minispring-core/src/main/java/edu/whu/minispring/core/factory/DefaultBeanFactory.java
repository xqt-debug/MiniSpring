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
 * 默认 BeanFactory 实现：协调定义查找、作用域策略、构造器 DI、循环依赖检测、生命周期与 AOP 代理。
 * 内部递归依赖解析直接调用私有方法，绕过外部 MetricsBeanFactory，避免重复计数。
 */
public class DefaultBeanFactory implements BeanFactory {
    private final BeanDefinitionRegistry registry;
    private final Map<ScopeType, Scope> scopes;
    private final BeanInstantiator instantiator;
    private final LifecycleManager lifecycleManager;
    private final ProxyFactory proxyFactory;
    private final Set<String> currentlyInCreation = new LinkedHashSet<>();

    /** 复用内部依赖解析器，递归获取依赖时不经过外部统计装饰器。 */
    private final BeanInstantiator.DependencyResolver internalResolver = new BeanInstantiator.DependencyResolver() {
        @Override
        public Object resolveByType(Class<?> requiredType) {
            return internalGetBean(requiredType);
        }

        @Override
        public Object resolveByNameAndType(String dependencyName, Class<?> requiredType) {
            return internalGetBean(dependencyName, requiredType);
        }
    };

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
            throw new NoSuchBeanDefinitionException("未找到类型为 " + requiredType.getName() + " 的已注册 Bean");
        }
        if (matches.size() > 1) {
            throw new NoUniqueBeanDefinitionException(
                    "类型为 " + requiredType.getName() + " 的 Bean 存在多个候选 " + matches + "，请使用 @Qualifier 限定名称");
        }
        return internalGetBean(matches.get(0), requiredType);
    }

    private <T> T internalGetBean(String name, Class<T> requiredType) {
        BeanDefinition definition = registry.getBeanDefinition(name);
        if (!requiredType.isAssignableFrom(definition.getBeanClass())) {
            throw new BeanTypeMismatchException(
                    "Bean '" + name + "'（类型 " + definition.getBeanClass().getName()
                            + "）与期望类型 " + requiredType.getName() + " 不兼容");
        }
        Object exposedBean = internalGetBean(name);
        if (!requiredType.isInstance(exposedBean)) {
            throw new BeanTypeMismatchException(
                    "Bean '" + name + "' 已被 JDK 动态代理包装为 " + exposedBean.getClass().getName()
                            + "，无法按具体类 " + requiredType.getName() + " 获取，请改用业务接口类型");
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
            Object rawTarget = instantiator.instantiate(definition, internalResolver);
            lifecycleManager.invokeInitCallbacks(beanName, rawTarget);
            Object exposedObject = proxyFactory.wrapIfNecessary(beanName, rawTarget);
            if (definition.getScopeType() == ScopeType.SINGLETON) {
                // 单独登记原始目标用于 @Destroy，SingletonScope 则缓存对外对象（可能是代理）
                lifecycleManager.registerSingletonForDestruction(beanName, rawTarget);
            }
            return exposedObject;
        } finally {
            // 无论成功或失败都必须复位创建链标记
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
            scopes.values().forEach(Scope::clear);
        }
    }
}

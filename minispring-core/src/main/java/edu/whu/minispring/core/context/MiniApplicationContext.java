package edu.whu.minispring.core.context;

import edu.whu.minispring.core.aop.JdkProxyFactory;
import edu.whu.minispring.core.aop.TraceRecorder;
import edu.whu.minispring.core.bean.BeanDefinition;
import edu.whu.minispring.core.bean.BeanDefinitionRegistry;
import edu.whu.minispring.core.bean.DefaultBeanDefinitionRegistry;
import edu.whu.minispring.core.bean.ScopeType;
import edu.whu.minispring.core.exception.ContainerStateException;
import edu.whu.minispring.core.factory.BeanInstantiator;
import edu.whu.minispring.core.factory.DefaultBeanFactory;
import edu.whu.minispring.core.factory.LifecycleManager;
import edu.whu.minispring.core.metrics.BeanAccessStats;
import edu.whu.minispring.core.metrics.MetricsBeanFactory;

import java.util.Objects;

/**
 * Facade providing a unified entry point to register beans, start the container,
 * retrieve managed beans (through MetricsBeanFactory), inspect stats, and close cleanly.
 */
public class MiniApplicationContext implements AutoCloseable {
    private final BeanDefinitionRegistry registry;
    private final DefaultBeanFactory defaultBeanFactory;
    private final MetricsBeanFactory metricsBeanFactory;
    private final TraceRecorder traceRecorder;
    private ContainerState state = ContainerState.NEW;

    public MiniApplicationContext() {
        this(new TraceRecorder());
    }

    public MiniApplicationContext(TraceRecorder traceRecorder) {
        this.traceRecorder = Objects.requireNonNull(traceRecorder, "TraceRecorder must not be null");
        this.registry = new DefaultBeanDefinitionRegistry();
        this.defaultBeanFactory = new DefaultBeanFactory(
                registry,
                new BeanInstantiator(),
                new LifecycleManager(),
                new JdkProxyFactory(traceRecorder));
        this.metricsBeanFactory = new MetricsBeanFactory(defaultBeanFactory);
    }

    public void register(String name, Class<?> beanClass, ScopeType scopeType) {
        if (state != ContainerState.NEW) {
            throw new ContainerStateException(
                    "Cannot register bean '" + name + "' when container state is " + state);
        }
        registry.registerBeanDefinition(name, new BeanDefinition(name, beanClass, scopeType));
    }

    public void start() {
        if (state != ContainerState.NEW) {
            throw new ContainerStateException(
                    "Cannot start container from state " + state);
        }
        state = ContainerState.RUNNING;
    }

    public Object getBean(String name) {
        ensureRunning();
        return metricsBeanFactory.getBean(name);
    }

    public <T> T getBean(Class<T> requiredType) {
        ensureRunning();
        return metricsBeanFactory.getBean(requiredType);
    }

    public <T> T getBean(String name, Class<T> requiredType) {
        ensureRunning();
        return metricsBeanFactory.getBean(name, requiredType);
    }

    public BeanAccessStats getBeanAccessStats() {
        return metricsBeanFactory.getStats();
    }

    public TraceRecorder getTraceRecorder() {
        return traceRecorder;
    }

    public ContainerState getState() {
        return state;
    }

    @Override
    public void close() {
        if (state == ContainerState.CLOSED) {
            return;
        }
        state = ContainerState.CLOSED;
        defaultBeanFactory.destroyAndClear();
    }

    private void ensureRunning() {
        if (state != ContainerState.RUNNING) {
            throw new ContainerStateException(
                    "Container is not RUNNING (current state: " + state + ")");
        }
    }
}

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
 * MiniSpring 容器统一外观（外观模式），协调注册表、核心工厂、访问统计装饰器与生命周期。
 * 实现 AutoCloseable，支持 try-with-resources 自动关闭。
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
        this.traceRecorder = Objects.requireNonNull(traceRecorder, "TraceRecorder 不能为空");
        this.registry = new DefaultBeanDefinitionRegistry();
        this.defaultBeanFactory = new DefaultBeanFactory(
                registry,
                new BeanInstantiator(),
                new LifecycleManager(),
                new JdkProxyFactory(traceRecorder));
        this.metricsBeanFactory = new MetricsBeanFactory(defaultBeanFactory);
    }

    /** 仅允许在 NEW 状态显式注册 Bean 定义，此时不会实例化对象。 */
    public void register(String name, Class<?> beanClass, ScopeType scopeType) {
        if (state != ContainerState.NEW) {
            throw new ContainerStateException("当前容器状态为 " + state + "，不允许注册 Bean: '" + name + "'");
        }
        registry.registerBeanDefinition(name, new BeanDefinition(name, beanClass, scopeType));
    }

    /** 启动容器（NEW -> RUNNING），启动后按需创建 Bean。 */
    public void start() {
        if (state != ContainerState.NEW) {
            throw new ContainerStateException("当前容器状态为 " + state + "，无法启动");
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

    /** 幂等关闭容器：按单例初始化逆序执行 @Destroy 并清空缓存，重复调用不会重复释放。 */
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
            throw new ContainerStateException("容器未处于 RUNNING 状态（当前状态: " + state + "）");
        }
    }
}

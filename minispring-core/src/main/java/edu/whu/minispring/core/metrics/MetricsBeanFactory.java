package edu.whu.minispring.core.metrics;

import edu.whu.minispring.core.factory.BeanFactory;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * BeanFactory 访问统计装饰器（装饰器模式）：
 * 仅统计对外发起的显式 getBean 请求成功与失败次数，不改变核心查找、作用域、代理及异常语义。
 */
public class MetricsBeanFactory implements BeanFactory {
    private final BeanFactory delegate;
    private long totalRequests = 0;
    private long successfulRequests = 0;
    private long failedRequests = 0;

    public MetricsBeanFactory(BeanFactory delegate) {
        this.delegate = Objects.requireNonNull(delegate, "被装饰的 BeanFactory 不能为空");
    }

    @Override
    public Object getBean(String name) {
        return executeMeasured(() -> delegate.getBean(name));
    }

    @Override
    public <T> T getBean(Class<T> requiredType) {
        return executeMeasured(() -> delegate.getBean(requiredType));
    }

    @Override
    public <T> T getBean(String name, Class<T> requiredType) {
        return executeMeasured(() -> delegate.getBean(name, requiredType));
    }

    private <T> T executeMeasured(Supplier<T> action) {
        totalRequests++;
        try {
            T result = action.get();
            successfulRequests++;
            return result;
        } catch (RuntimeException | Error ex) {
            failedRequests++;
            throw ex;
        }
    }

    /** 返回只读统计快照，读取快照本身不计入访问次数。 */
    public BeanAccessStats getStats() {
        return new BeanAccessStats(totalRequests, successfulRequests, failedRequests);
    }
}

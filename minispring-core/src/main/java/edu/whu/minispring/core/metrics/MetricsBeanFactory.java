package edu.whu.minispring.core.metrics;

import edu.whu.minispring.core.factory.BeanFactory;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Decorator around BeanFactory that records external getBean success/failure counts
 * without altering core lookup, scope, proxy, or exception semantics.
 */
public class MetricsBeanFactory implements BeanFactory {
    private final BeanFactory delegate;
    private long totalRequests = 0;
    private long successfulRequests = 0;
    private long failedRequests = 0;

    public MetricsBeanFactory(BeanFactory delegate) {
        this.delegate = Objects.requireNonNull(delegate, "Delegate BeanFactory must not be null");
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

    public BeanAccessStats getStats() {
        return new BeanAccessStats(totalRequests, successfulRequests, failedRequests);
    }
}

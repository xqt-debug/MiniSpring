package edu.whu.minispring.core.metrics;

/**
 * Immutable snapshot of external BeanFactory getBean access statistics.
 */
public record BeanAccessStats(long totalRequests, long successfulRequests, long failedRequests) {
}

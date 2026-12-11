package edu.whu.minispring.core.metrics;

/**
 * 不可变的外部 getBean 访问统计快照。
 */
public record BeanAccessStats(long totalRequests, long successfulRequests, long failedRequests) {
}

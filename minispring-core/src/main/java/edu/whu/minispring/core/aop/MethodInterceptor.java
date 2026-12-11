package edu.whu.minispring.core.aop;

/**
 * 方法拦截器接口（责任链模式），在 proceed() 前后织入横切增强逻辑。
 */
public interface MethodInterceptor {
    Object invoke(MethodInvocation invocation) throws Throwable;
}

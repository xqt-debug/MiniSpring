package edu.whu.minispring.core.bean;

/**
 * MiniSpring 支持的 Bean 作用域类型。
 */
public enum ScopeType {
    /** 单例作用域：同一容器内按名称复用同一个对外实例。 */
    SINGLETON,
    /** 原型作用域：每次获取均创建新的独立实例。 */
    PROTOTYPE
}

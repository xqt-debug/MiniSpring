package edu.whu.minispring.library.model;

/**
 * 图书当前可观察状态。
 */
public enum BookStatus {
    /** 可借阅。 */
    AVAILABLE,
    /** 已借出。 */
    BORROWED,
    /** 维修中。 */
    MAINTENANCE
}

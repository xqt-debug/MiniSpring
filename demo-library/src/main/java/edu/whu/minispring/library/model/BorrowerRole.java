package edu.whu.minispring.library.model;

/**
 * 借阅者身份枚举，用于路由不同的借期策略。
 */
public enum BorrowerRole {
    /** 学生：借期 14 天。 */
    STUDENT,
    /** 教师：借期 30 天。 */
    TEACHER
}

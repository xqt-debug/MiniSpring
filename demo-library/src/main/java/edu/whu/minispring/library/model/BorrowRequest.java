package edu.whu.minispring.library.model;

import java.util.Objects;

/**
 * 不可变借阅请求领域数据对象（由业务代码直接创建，无需注册为 Bean）。
 */
public record BorrowRequest(String borrowerId, BorrowerRole role, String bookId) {
    public BorrowRequest {
        Objects.requireNonNull(borrowerId, "借阅者标识不能为空");
        Objects.requireNonNull(role, "借阅者身份不能为空");
        Objects.requireNonNull(bookId, "图书编号不能为空");
    }
}

package edu.whu.minispring.library.model;

/**
 * 借阅成功后保存在内存中的不可变借阅记录。
 */
public record BorrowRecord(String borrowerId, BorrowerRole role, String bookId, int borrowDays) {
}

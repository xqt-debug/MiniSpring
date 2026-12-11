package edu.whu.minispring.library.event;

import edu.whu.minispring.library.model.BorrowerRole;

/**
 * 图书借阅成功事件，由工作流在借阅提交后同步发布。
 */
public record BorrowSucceededEvent(String borrowerId, BorrowerRole role, String bookId, int borrowDays) {
}

package edu.whu.minispring.library.workflow;

import edu.whu.minispring.library.model.BorrowRecord;
import edu.whu.minispring.library.model.BorrowRequest;
import edu.whu.minispring.library.state.Book;

/**
 * 借阅流程抽象模板类（模板方法模式）：
 * 固定“查书 -> 校验 -> 算借期 -> 状态变更 -> 保存记录 -> 发布事件”主骨架，
 * 具体步骤交由子类实现或覆写。
 */
public abstract class AbstractBorrowWorkflow {

    public final BorrowRecord execute(BorrowRequest request) {
        Book book = findBook(request.bookId());
        validateRequest(request, book);
        int borrowDays = resolveBorrowDays(request);
        book.borrow();
        BorrowRecord record = new BorrowRecord(
                request.borrowerId(), request.role(), request.bookId(), borrowDays);
        saveRecord(record);
        afterBorrowSucceeded(record);
        return record;
    }

    protected abstract Book findBook(String bookId);

    protected void validateRequest(BorrowRequest request, Book book) {
        if (request.borrowerId().isBlank()) {
            throw new IllegalArgumentException("借阅者标识不能为空白");
        }
    }

    protected abstract int resolveBorrowDays(BorrowRequest request);

    protected abstract void saveRecord(BorrowRecord record);

    protected abstract void afterBorrowSucceeded(BorrowRecord record);
}

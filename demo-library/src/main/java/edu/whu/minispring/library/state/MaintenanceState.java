package edu.whu.minispring.library.state;

import edu.whu.minispring.library.model.BookStatus;

/**
 * 维修中状态（MAINTENANCE）：同时拒绝借阅与归还操作。
 */
public final class MaintenanceState implements BookState {
    public static final MaintenanceState INSTANCE = new MaintenanceState();

    private MaintenanceState() {
    }

    @Override
    public BookStatus getStatus() {
        return BookStatus.MAINTENANCE;
    }

    @Override
    public void borrow(Book book) {
        throw new IllegalStateException("图书 '" + book.getBookId() + "' 正在维修中，无法借阅");
    }

    @Override
    public void returnBook(Book book) {
        throw new IllegalStateException("图书 '" + book.getBookId() + "' 正在维修中，无法归还");
    }
}

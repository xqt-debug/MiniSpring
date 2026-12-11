package edu.whu.minispring.library.state;

import edu.whu.minispring.library.model.BookStatus;

/**
 * 已借出状态（BORROWED）：拒绝重复借阅，允许归还（恢复为 AVAILABLE）。
 */
public final class BorrowedState implements BookState {
    public static final BorrowedState INSTANCE = new BorrowedState();

    private BorrowedState() {
    }

    @Override
    public BookStatus getStatus() {
        return BookStatus.BORROWED;
    }

    @Override
    public void borrow(Book book) {
        throw new IllegalStateException("图书 '" + book.getBookId() + "' 已借出，无法重复借阅");
    }

    @Override
    public void returnBook(Book book) {
        book.setState(AvailableState.INSTANCE);
    }
}

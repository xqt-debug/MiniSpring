package edu.whu.minispring.library.state;

import edu.whu.minispring.library.model.BookStatus;

/**
 * 可借状态（AVAILABLE）：允许借出（转为 BORROWED），拒绝归还。
 */
public final class AvailableState implements BookState {
    public static final AvailableState INSTANCE = new AvailableState();

    private AvailableState() {
    }

    @Override
    public BookStatus getStatus() {
        return BookStatus.AVAILABLE;
    }

    @Override
    public void borrow(Book book) {
        book.setState(BorrowedState.INSTANCE);
    }

    @Override
    public void returnBook(Book book) {
        throw new IllegalStateException("图书 '" + book.getBookId() + "' 当前为可借状态，无需归还");
    }
}

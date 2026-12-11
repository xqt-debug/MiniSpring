package edu.whu.minispring.library.state;

import edu.whu.minispring.library.model.BookStatus;

/**
 * BORROWED state: rejects duplicate borrowing, allows returning (transitions to AVAILABLE).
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
        throw new IllegalStateException("Book '" + book.getBookId() + "' is already BORROWED");
    }

    @Override
    public void returnBook(Book book) {
        book.setState(AvailableState.INSTANCE);
    }
}

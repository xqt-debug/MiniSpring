package edu.whu.minispring.library.state;

import edu.whu.minispring.library.model.BookStatus;

/**
 * AVAILABLE state: allows borrowing (transitions to BORROWED), rejects returning.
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
        throw new IllegalStateException("Book '" + book.getBookId() + "' is AVAILABLE and cannot be returned");
    }
}

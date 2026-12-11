package edu.whu.minispring.library.state;

import edu.whu.minispring.library.model.BookStatus;

/**
 * MAINTENANCE state: rejects both borrowing and returning.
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
        throw new IllegalStateException("Book '" + book.getBookId() + "' is under MAINTENANCE and cannot be borrowed");
    }

    @Override
    public void returnBook(Book book) {
        throw new IllegalStateException("Book '" + book.getBookId() + "' is under MAINTENANCE and cannot be returned");
    }
}

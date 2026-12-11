package edu.whu.minispring.library.state;

import edu.whu.minispring.library.model.BookStatus;

import java.util.Objects;

/**
 * Domain entity delegating state-dependent behavior to its current BookState object.
 */
public class Book {
    private final String bookId;
    private final String title;
    private BookState state;

    public Book(String bookId, String title, BookState initialState) {
        this.bookId = Objects.requireNonNull(bookId, "bookId must not be null");
        this.title = Objects.requireNonNull(title, "title must not be null");
        this.state = Objects.requireNonNull(initialState, "initialState must not be null");
    }

    public static Book available(String bookId, String title) {
        return new Book(bookId, title, AvailableState.INSTANCE);
    }

    public static Book underMaintenance(String bookId, String title) {
        return new Book(bookId, title, MaintenanceState.INSTANCE);
    }

    public String getBookId() {
        return bookId;
    }

    public String getTitle() {
        return title;
    }

    public BookStatus getStatus() {
        return state.getStatus();
    }

    void setState(BookState nextState) {
        this.state = nextState;
    }

    public void borrow() {
        state.borrow(this);
    }

    public void returnBook() {
        state.returnBook(this);
    }
}

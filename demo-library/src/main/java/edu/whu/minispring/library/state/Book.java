package edu.whu.minispring.library.state;

import edu.whu.minispring.library.model.BookStatus;

import java.util.Objects;

/**
 * 图书领域实体，将借阅与归还行为委托给当前持有的 BookState 状态对象。
 */
public class Book {
    private final String bookId;
    private final String title;
    private BookState state;

    public Book(String bookId, String title, BookState initialState) {
        this.bookId = Objects.requireNonNull(bookId, "图书编号不能为空");
        this.title = Objects.requireNonNull(title, "书名不能为空");
        this.state = Objects.requireNonNull(initialState, "初始状态不能为空");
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

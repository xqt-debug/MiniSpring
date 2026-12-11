package edu.whu.minispring.library.state;

import edu.whu.minispring.library.model.BookStatus;

/**
 * 图书状态接口（状态模式），约束不同状态下允许的借阅与归还行为及状态跃迁。
 */
public interface BookState {
    BookStatus getStatus();

    void borrow(Book book);

    void returnBook(Book book);
}

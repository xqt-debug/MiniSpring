package edu.whu.minispring.library.state;

import edu.whu.minispring.library.model.BookStatus;

/**
 * GoF State interface governing valid operations and transitions of a Book.
 */
public interface BookState {
    BookStatus getStatus();

    void borrow(Book book);

    void returnBook(Book book);
}

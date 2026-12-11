package edu.whu.minispring.library;

import edu.whu.minispring.library.model.BookStatus;
import edu.whu.minispring.library.model.BorrowRecord;
import edu.whu.minispring.library.model.BorrowRequest;

/**
 * Business interface for library borrowing operations exposed via MiniSpring JDK proxy.
 */
public interface LibraryOperations {
    BorrowRecord borrowBook(BorrowRequest request);

    void returnBook(String bookId);

    int getRecordCount();

    BookStatus getBookStatus(String bookId);
}

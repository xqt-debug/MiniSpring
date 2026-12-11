package edu.whu.minispring.library;

import edu.whu.minispring.library.model.BookStatus;
import edu.whu.minispring.library.model.BorrowRecord;
import edu.whu.minispring.library.model.BorrowRequest;

/**
 * 图书借阅对外业务接口，供 MiniSpring 通过 JDK 动态代理暴露。
 */
public interface LibraryOperations {
    BorrowRecord borrowBook(BorrowRequest request);

    void returnBook(String bookId);

    int getRecordCount();

    BookStatus getBookStatus(String bookId);
}

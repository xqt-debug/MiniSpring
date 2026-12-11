package edu.whu.minispring.library.store;

import edu.whu.minispring.library.state.Book;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 内存图书目录，按图书编号管理 Book 实例。
 */
public class BookCatalog {
    private final Map<String, Book> books = new LinkedHashMap<>();

    public BookCatalog() {
    }

    public void addBook(Book book) {
        books.put(book.getBookId(), book);
    }

    public Book findRequired(String bookId) {
        Book book = books.get(bookId);
        if (book == null) {
            throw new IllegalArgumentException("未找到编号对应的图书: " + bookId);
        }
        return book;
    }
}

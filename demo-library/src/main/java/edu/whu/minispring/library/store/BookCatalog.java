package edu.whu.minispring.library.store;

import edu.whu.minispring.library.state.Book;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * In-memory catalog storing Book domain objects by bookId.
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
            throw new IllegalArgumentException("Book not found: " + bookId);
        }
        return book;
    }
}

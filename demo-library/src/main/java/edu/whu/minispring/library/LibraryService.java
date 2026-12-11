package edu.whu.minispring.library;

import edu.whu.minispring.core.annotation.Monitored;
import edu.whu.minispring.library.model.BookStatus;
import edu.whu.minispring.library.model.BorrowRecord;
import edu.whu.minispring.library.model.BorrowRequest;
import edu.whu.minispring.library.store.BookCatalog;
import edu.whu.minispring.library.store.BorrowRecordStore;
import edu.whu.minispring.library.workflow.AbstractBorrowWorkflow;

/**
 * Library application service delegating borrow execution to AbstractBorrowWorkflow
 * and monitored via MiniSpring @Monitored AOP proxy.
 */
public class LibraryService implements LibraryOperations {
    private final AbstractBorrowWorkflow borrowWorkflow;
    private final BookCatalog bookCatalog;
    private final BorrowRecordStore recordStore;

    public LibraryService(
            AbstractBorrowWorkflow borrowWorkflow,
            BookCatalog bookCatalog,
            BorrowRecordStore recordStore) {
        this.borrowWorkflow = borrowWorkflow;
        this.bookCatalog = bookCatalog;
        this.recordStore = recordStore;
    }

    @Override
    @Monitored
    public BorrowRecord borrowBook(BorrowRequest request) {
        return borrowWorkflow.execute(request);
    }

    @Override
    @Monitored
    public void returnBook(String bookId) {
        bookCatalog.findRequired(bookId).returnBook();
    }

    @Override
    public int getRecordCount() {
        return recordStore.count();
    }

    @Override
    public BookStatus getBookStatus(String bookId) {
        return bookCatalog.findRequired(bookId).getStatus();
    }
}

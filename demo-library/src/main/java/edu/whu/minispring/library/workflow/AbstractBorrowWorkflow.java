package edu.whu.minispring.library.workflow;

import edu.whu.minispring.library.model.BorrowRecord;
import edu.whu.minispring.library.model.BorrowRequest;
import edu.whu.minispring.library.state.Book;

/**
 * GoF Template Method base class defining the invariant borrow skeleton while delegating
 * customizable steps (lookup, validation, period calculation, persistence, post-commit event)
 * to concrete subclasses.
 */
public abstract class AbstractBorrowWorkflow {

    public final BorrowRecord execute(BorrowRequest request) {
        Book book = findBook(request.bookId());
        validateRequest(request, book);
        int borrowDays = resolveBorrowDays(request);
        book.borrow();
        BorrowRecord record = new BorrowRecord(
                request.borrowerId(), request.role(), request.bookId(), borrowDays);
        saveRecord(record);
        afterBorrowSucceeded(record);
        return record;
    }

    protected abstract Book findBook(String bookId);

    protected void validateRequest(BorrowRequest request, Book book) {
        if (request.borrowerId().isBlank()) {
            throw new IllegalArgumentException("Borrower ID must not be blank");
        }
    }

    protected abstract int resolveBorrowDays(BorrowRequest request);

    protected abstract void saveRecord(BorrowRecord record);

    protected abstract void afterBorrowSucceeded(BorrowRecord record);
}

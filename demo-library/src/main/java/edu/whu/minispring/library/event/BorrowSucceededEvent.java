package edu.whu.minispring.library.event;

import edu.whu.minispring.library.model.BorrowerRole;

/**
 * Domain event published synchronously after a book is successfully borrowed.
 */
public record BorrowSucceededEvent(String borrowerId, BorrowerRole role, String bookId, int borrowDays) {
}

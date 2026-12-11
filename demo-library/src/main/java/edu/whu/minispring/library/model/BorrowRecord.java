package edu.whu.minispring.library.model;

/**
 * Immutable borrowing record stored in memory after a successful borrow.
 */
public record BorrowRecord(String borrowerId, BorrowerRole role, String bookId, int borrowDays) {
}

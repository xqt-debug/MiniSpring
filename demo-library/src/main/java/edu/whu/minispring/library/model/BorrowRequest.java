package edu.whu.minispring.library.model;

import java.util.Objects;

/**
 * Immutable borrowing request domain data object.
 */
public record BorrowRequest(String borrowerId, BorrowerRole role, String bookId) {
    public BorrowRequest {
        Objects.requireNonNull(borrowerId, "borrowerId must not be null");
        Objects.requireNonNull(role, "role must not be null");
        Objects.requireNonNull(bookId, "bookId must not be null");
    }
}

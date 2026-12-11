package edu.whu.minispring.library.policy;

import edu.whu.minispring.library.model.BorrowerRole;

/**
 * Student borrowing strategy: 14 days.
 */
public class StudentBorrowPolicy implements BorrowPolicy {
    public StudentBorrowPolicy() {
    }

    @Override
    public boolean supports(BorrowerRole role) {
        return role == BorrowerRole.STUDENT;
    }

    @Override
    public int borrowDays() {
        return 14;
    }
}

package edu.whu.minispring.library.policy;

import edu.whu.minispring.library.model.BorrowerRole;

/**
 * Teacher borrowing strategy: 30 days.
 */
public class TeacherBorrowPolicy implements BorrowPolicy {
    public TeacherBorrowPolicy() {
    }

    @Override
    public boolean supports(BorrowerRole role) {
        return role == BorrowerRole.TEACHER;
    }

    @Override
    public int borrowDays() {
        return 30;
    }
}

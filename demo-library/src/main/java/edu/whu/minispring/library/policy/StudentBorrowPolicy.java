package edu.whu.minispring.library.policy;

import edu.whu.minispring.library.model.BorrowerRole;

/**
 * 学生借阅策略：借期 14 天。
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

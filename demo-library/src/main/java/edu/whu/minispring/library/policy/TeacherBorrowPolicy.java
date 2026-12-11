package edu.whu.minispring.library.policy;

import edu.whu.minispring.library.model.BorrowerRole;

/**
 * 教师借阅策略：借期 30 天。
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

package edu.whu.minispring.library.policy;

import edu.whu.minispring.library.model.BorrowerRole;

import java.util.List;

/**
 * Dynamically selects the matching BorrowPolicy strategy for each borrow request.
 */
public class BorrowPolicyRouter {
    private final List<BorrowPolicy> policies;

    public BorrowPolicyRouter(StudentBorrowPolicy studentPolicy, TeacherBorrowPolicy teacherPolicy) {
        this.policies = List.of(studentPolicy, teacherPolicy);
    }

    public BorrowPolicy resolve(BorrowerRole role) {
        for (BorrowPolicy policy : policies) {
            if (policy.supports(role)) {
                return policy;
            }
        }
        throw new IllegalArgumentException("No BorrowPolicy found for role: " + role);
    }
}

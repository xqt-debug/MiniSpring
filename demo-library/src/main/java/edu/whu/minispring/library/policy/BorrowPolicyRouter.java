package edu.whu.minispring.library.policy;

import edu.whu.minispring.library.model.BorrowerRole;

import java.util.List;

/**
 * 借阅策略路由器，根据每次请求的借阅者身份动态选择对应的 BorrowPolicy。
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
        throw new IllegalArgumentException("未找到适配该身份的借阅策略: " + role);
    }
}

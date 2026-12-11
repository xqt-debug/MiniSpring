package edu.whu.minispring.library.policy;

import edu.whu.minispring.library.model.BorrowerRole;

/**
 * 借期计算策略接口（策略模式），根据借阅者身份返回对应借阅天数。
 */
public interface BorrowPolicy {
    boolean supports(BorrowerRole role);

    int borrowDays();
}

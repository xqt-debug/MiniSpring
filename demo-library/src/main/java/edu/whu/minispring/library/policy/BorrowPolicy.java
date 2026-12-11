package edu.whu.minispring.library.policy;

import edu.whu.minispring.library.model.BorrowerRole;

/**
 * GoF Strategy interface calculating borrow duration based on borrower role.
 */
public interface BorrowPolicy {
    boolean supports(BorrowerRole role);

    int borrowDays();
}

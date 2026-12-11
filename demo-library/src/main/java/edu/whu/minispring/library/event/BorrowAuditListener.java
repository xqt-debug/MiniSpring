package edu.whu.minispring.library.event;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Listener that records an in-memory audit log entry on each successful borrow.
 */
public class BorrowAuditListener implements BorrowEventListener {
    private final List<String> auditLogs = new ArrayList<>();

    public BorrowAuditListener() {
    }

    @Override
    public void onBorrowSucceeded(BorrowSucceededEvent event) {
        auditLogs.add("AUDIT:" + event.borrowerId() + ":" + event.role()
                + ":" + event.bookId() + ":" + event.borrowDays());
    }

    public List<String> getAuditLogs() {
        return Collections.unmodifiableList(new ArrayList<>(auditLogs));
    }
}

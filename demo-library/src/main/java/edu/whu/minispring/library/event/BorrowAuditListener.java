package edu.whu.minispring.library.event;

import java.util.ArrayList;
import java.util.List;

/**
 * 借阅成功审计监听器：在内存中记录每次成功借阅的审计条目。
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
        return List.copyOf(auditLogs);
    }
}

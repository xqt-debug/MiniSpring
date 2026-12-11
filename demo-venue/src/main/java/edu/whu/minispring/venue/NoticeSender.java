package edu.whu.minispring.venue;

import java.util.List;

/**
 * Notification abstraction for venue registration receipts.
 */
public interface NoticeSender {
    void send(String recipient, String message);

    List<NoticeRecord> getSentRecords();
}

package edu.whu.minispring.venue;

import java.util.ArrayList;
import java.util.List;

/**
 * 模拟邮件通知实现。
 */
public class EmailNoticeSender implements NoticeSender {
    private final List<NoticeRecord> sentRecords = new ArrayList<>();

    public EmailNoticeSender() {
    }

    @Override
    public void send(String recipient, String message) {
        sentRecords.add(new NoticeRecord("EMAIL", recipient, message));
    }

    @Override
    public List<NoticeRecord> getSentRecords() {
        return List.copyOf(sentRecords);
    }
}

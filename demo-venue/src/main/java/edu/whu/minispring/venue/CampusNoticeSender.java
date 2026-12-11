package edu.whu.minispring.venue;

import java.util.ArrayList;
import java.util.List;

/**
 * 校内消息模拟通知实现。
 */
public class CampusNoticeSender implements NoticeSender {
    private final List<NoticeRecord> sentRecords = new ArrayList<>();

    public CampusNoticeSender() {
    }

    @Override
    public void send(String recipient, String message) {
        sentRecords.add(new NoticeRecord("CAMPUS", recipient, message));
    }

    @Override
    public List<NoticeRecord> getSentRecords() {
        return List.copyOf(sentRecords);
    }
}

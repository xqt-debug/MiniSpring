package edu.whu.minispring.venue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Simulated email notice sender.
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
        return Collections.unmodifiableList(new ArrayList<>(sentRecords));
    }
}

package edu.whu.minispring.venue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Simulated campus internal notice sender.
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
        return Collections.unmodifiableList(new ArrayList<>(sentRecords));
    }
}

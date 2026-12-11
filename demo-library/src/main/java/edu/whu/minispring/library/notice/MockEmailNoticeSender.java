package edu.whu.minispring.library.notice;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * In-memory mock email notification sender for library borrow events.
 */
public class MockEmailNoticeSender implements NoticeSender {
    private final List<SentNotice> sentNotices = new ArrayList<>();

    public MockEmailNoticeSender() {
    }

    @Override
    public void send(String recipient, String message) {
        sentNotices.add(new SentNotice("EMAIL", recipient, message));
    }

    public List<SentNotice> getSentNotices() {
        return Collections.unmodifiableList(new ArrayList<>(sentNotices));
    }
}

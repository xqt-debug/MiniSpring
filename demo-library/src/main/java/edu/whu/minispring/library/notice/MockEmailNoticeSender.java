package edu.whu.minispring.library.notice;

import java.util.ArrayList;
import java.util.List;

/**
 * 模拟邮件通知实现，将发送内容记录在内存中便于测试核对。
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
        return List.copyOf(sentNotices);
    }
}

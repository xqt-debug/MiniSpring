package edu.whu.minispring.venue;

import java.util.List;

/**
 * 场地登记回执通知接口。
 */
public interface NoticeSender {
    void send(String recipient, String message);

    List<NoticeRecord> getSentRecords();
}

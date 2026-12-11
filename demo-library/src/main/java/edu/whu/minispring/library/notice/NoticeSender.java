package edu.whu.minispring.library.notice;

/**
 * 图书借阅通知抽象接口，屏蔽底层邮件或第三方短信渠道差异。
 */
public interface NoticeSender {
    void send(String recipient, String message);
}

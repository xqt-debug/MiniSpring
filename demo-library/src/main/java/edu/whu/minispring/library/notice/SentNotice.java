package edu.whu.minispring.library.notice;

/**
 * 模拟通知发送记录。
 */
public record SentNotice(String channel, String recipient, String message) {
}

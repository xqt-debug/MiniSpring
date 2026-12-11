package edu.whu.minispring.venue;

/**
 * 模拟通知发送记录（不可变数据对象）。
 */
public record NoticeRecord(String channel, String recipient, String message) {
}

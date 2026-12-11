package edu.whu.minispring.library.notice;

/**
 * 通知渠道发送失败时抛出的业务异常。
 */
public class NoticeDeliveryException extends RuntimeException {
    public NoticeDeliveryException(String message) {
        super(message);
    }
}

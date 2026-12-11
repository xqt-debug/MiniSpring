package edu.whu.minispring.library.notice;

/**
 * Exception thrown when a notification channel fails to deliver a message.
 */
public class NoticeDeliveryException extends RuntimeException {
    public NoticeDeliveryException(String message) {
        super(message);
    }
}

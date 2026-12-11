package edu.whu.minispring.library.notice;

/**
 * Record of a sent library notification.
 */
public record SentNotice(String channel, String recipient, String message) {
}

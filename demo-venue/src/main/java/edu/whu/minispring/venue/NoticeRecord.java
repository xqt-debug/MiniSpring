package edu.whu.minispring.venue;

/**
 * Immutable record of a simulated notification sent to a venue activity leader.
 */
public record NoticeRecord(String channel, String recipient, String message) {
}

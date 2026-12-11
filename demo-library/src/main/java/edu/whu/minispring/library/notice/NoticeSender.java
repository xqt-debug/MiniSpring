package edu.whu.minispring.library.notice;

/**
 * Target notification interface used by library listeners.
 */
public interface NoticeSender {
    void send(String recipient, String message);
}

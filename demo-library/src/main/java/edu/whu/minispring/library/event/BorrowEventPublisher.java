package edu.whu.minispring.library.event;

import java.util.ArrayList;
import java.util.List;

/**
 * 同步事件发布器，将借阅核心流程与通知、审计监听器解耦。
 */
public class BorrowEventPublisher {
    private final List<BorrowEventListener> listeners = new ArrayList<>();

    public BorrowEventPublisher() {
    }

    public void addListener(BorrowEventListener listener) {
        listeners.add(listener);
    }

    public void publish(BorrowSucceededEvent event) {
        for (BorrowEventListener listener : listeners) {
            listener.onBorrowSucceeded(event);
        }
    }
}

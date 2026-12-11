package edu.whu.minispring.library.event;

import java.util.ArrayList;
import java.util.List;

/**
 * Synchronous event publisher decoupling borrow workflow from notification and audit listeners.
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

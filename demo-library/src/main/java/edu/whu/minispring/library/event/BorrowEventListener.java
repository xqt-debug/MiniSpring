package edu.whu.minispring.library.event;

/**
 * GoF Observer interface reacting to successful borrow events.
 */
public interface BorrowEventListener {
    void onBorrowSucceeded(BorrowSucceededEvent event);
}

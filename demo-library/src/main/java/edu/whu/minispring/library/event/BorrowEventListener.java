package edu.whu.minispring.library.event;

/**
 * 借阅成功事件监听器接口（观察者模式）。
 */
public interface BorrowEventListener {
    void onBorrowSucceeded(BorrowSucceededEvent event);
}

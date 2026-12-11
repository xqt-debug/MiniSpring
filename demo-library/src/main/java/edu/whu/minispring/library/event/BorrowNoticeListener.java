package edu.whu.minispring.library.event;

import edu.whu.minispring.library.notice.NoticeSender;

/**
 * Listener that sends a borrow confirmation notification via NoticeSender
 * (works identically with MockEmailNoticeSender or SmsNoticeAdapter).
 */
public class BorrowNoticeListener implements BorrowEventListener {
    private final NoticeSender noticeSender;
    private int receivedCount = 0;

    public BorrowNoticeListener(NoticeSender noticeSender) {
        this.noticeSender = noticeSender;
    }

    @Override
    public void onBorrowSucceeded(BorrowSucceededEvent event) {
        receivedCount++;
        String message = "借阅成功:图书=" + event.bookId() + ",借期=" + event.borrowDays() + "天";
        noticeSender.send(event.borrowerId(), message);
    }

    public int getReceivedCount() {
        return receivedCount;
    }
}

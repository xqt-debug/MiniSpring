package edu.whu.minispring.library.event;

import edu.whu.minispring.library.notice.NoticeSender;

/**
 * 借阅成功通知监听器：仅依赖抽象 NoticeSender，无缝兼容模拟邮件或短信适配器。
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

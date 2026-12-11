package edu.whu.minispring.library.workflow;

import edu.whu.minispring.library.event.BorrowEventPublisher;
import edu.whu.minispring.library.event.BorrowSucceededEvent;
import edu.whu.minispring.library.model.BorrowRecord;
import edu.whu.minispring.library.model.BorrowRequest;
import edu.whu.minispring.library.policy.BorrowPolicyRouter;
import edu.whu.minispring.library.state.Book;
import edu.whu.minispring.library.store.BookCatalog;
import edu.whu.minispring.library.store.BorrowRecordStore;

/**
 * 标准借阅流程实现：接入图书目录、借期策略路由、记录存储器与事件发布器。
 */
public class StandardBorrowWorkflow extends AbstractBorrowWorkflow {
    private final BookCatalog bookCatalog;
    private final BorrowPolicyRouter policyRouter;
    private final BorrowRecordStore recordStore;
    private final BorrowEventPublisher eventPublisher;

    public StandardBorrowWorkflow(
            BookCatalog bookCatalog,
            BorrowPolicyRouter policyRouter,
            BorrowRecordStore recordStore,
            BorrowEventPublisher eventPublisher) {
        this.bookCatalog = bookCatalog;
        this.policyRouter = policyRouter;
        this.recordStore = recordStore;
        this.eventPublisher = eventPublisher;
    }

    @Override
    protected Book findBook(String bookId) {
        return bookCatalog.findRequired(bookId);
    }

    @Override
    protected int resolveBorrowDays(BorrowRequest request) {
        return policyRouter.resolve(request.role()).borrowDays();
    }

    @Override
    protected void saveRecord(BorrowRecord record) {
        recordStore.save(record);
    }

    @Override
    protected void afterBorrowSucceeded(BorrowRecord record) {
        eventPublisher.publish(new BorrowSucceededEvent(
                record.borrowerId(), record.role(), record.bookId(), record.borrowDays()));
    }
}

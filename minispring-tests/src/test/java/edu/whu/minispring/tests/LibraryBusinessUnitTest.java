package edu.whu.minispring.tests;

import edu.whu.minispring.library.event.BorrowAuditListener;
import edu.whu.minispring.library.event.BorrowEventPublisher;
import edu.whu.minispring.library.event.BorrowNoticeListener;
import edu.whu.minispring.library.model.BookStatus;
import edu.whu.minispring.library.model.BorrowRecord;
import edu.whu.minispring.library.model.BorrowRequest;
import edu.whu.minispring.library.model.BorrowerRole;
import edu.whu.minispring.library.notice.LegacySmsClient;
import edu.whu.minispring.library.notice.MockEmailNoticeSender;
import edu.whu.minispring.library.notice.NoticeDeliveryException;
import edu.whu.minispring.library.notice.SmsNoticeAdapter;
import edu.whu.minispring.library.policy.BorrowPolicyRouter;
import edu.whu.minispring.library.policy.StudentBorrowPolicy;
import edu.whu.minispring.library.policy.TeacherBorrowPolicy;
import edu.whu.minispring.library.state.Book;
import edu.whu.minispring.library.store.BookCatalog;
import edu.whu.minispring.library.store.BorrowRecordStore;
import edu.whu.minispring.library.workflow.StandardBorrowWorkflow;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 图书借阅纯业务单元测试，覆盖 T15、T16、T17（对应业务场景 L01–L05、L08）。
 */
class LibraryBusinessUnitTest {

    @Test
    @DisplayName("T15：学生 14 天/教师 30 天借期、图书状态机转换及拒绝操作不变式")
    void t15_policiesAndStateTransitions() {
        BookCatalog catalog = new BookCatalog();
        catalog.addBook(Book.available("B-1", "Design Patterns"));
        catalog.addBook(Book.available("B-2", "Effective Java"));
        catalog.addBook(Book.underMaintenance("B-3", "Clean Code"));

        BorrowRecordStore store = new BorrowRecordStore();
        BorrowPolicyRouter router = new BorrowPolicyRouter(new StudentBorrowPolicy(), new TeacherBorrowPolicy());
        BorrowEventPublisher publisher = new BorrowEventPublisher();
        StandardBorrowWorkflow workflow = new StandardBorrowWorkflow(catalog, router, store, publisher);

        // L01：学生借可借图书 -> 14 天、状态变为 BORROWED
        BorrowRecord r1 = workflow.execute(new BorrowRequest("stu-1", BorrowerRole.STUDENT, "B-1"));
        assertEquals(14, r1.borrowDays());
        assertEquals(BookStatus.BORROWED, catalog.findRequired("B-1").getStatus());
        assertEquals(1, store.count());

        // L02：教师借可借图书 -> 30 天、状态变为 BORROWED
        BorrowRecord r2 = workflow.execute(new BorrowRequest("tea-1", BorrowerRole.TEACHER, "B-2"));
        assertEquals(30, r2.borrowDays());
        assertEquals(BookStatus.BORROWED, catalog.findRequired("B-2").getStatus());
        assertEquals(2, store.count());

        // L03：重复借阅已借出图书被拒绝，状态与记录数不变
        assertThrows(IllegalStateException.class,
                () -> workflow.execute(new BorrowRequest("stu-2", BorrowerRole.STUDENT, "B-1")));
        assertEquals(BookStatus.BORROWED, catalog.findRequired("B-1").getStatus());
        assertEquals(2, store.count());

        // L04：借阅维修中图书被拒绝，状态与记录数不变
        assertThrows(IllegalStateException.class,
                () -> workflow.execute(new BorrowRequest("stu-2", BorrowerRole.STUDENT, "B-3")));
        assertEquals(BookStatus.MAINTENANCE, catalog.findRequired("B-3").getStatus());
        assertEquals(2, store.count());

        // L05：归还 BORROWED 恢复 AVAILABLE 且可再次借阅；非 BORROWED 归还被拒绝
        catalog.findRequired("B-1").returnBook();
        assertEquals(BookStatus.AVAILABLE, catalog.findRequired("B-1").getStatus());
        assertThrows(IllegalStateException.class, () -> catalog.findRequired("B-1").returnBook());
        assertThrows(IllegalStateException.class, () -> catalog.findRequired("B-3").returnBook());

        BorrowRecord r3 = workflow.execute(new BorrowRequest("stu-2", BorrowerRole.STUDENT, "B-1"));
        assertEquals(14, r3.borrowDays());
        assertEquals(3, store.count());
    }

    @Test
    @DisplayName("T16：借阅成功事件触发通知与审计监听器各一次；借阅失败均不触发")
    void t16_observerEventDispatch() {
        BookCatalog catalog = new BookCatalog();
        catalog.addBook(Book.available("B-10", "Java Concurrency"));
        catalog.addBook(Book.underMaintenance("B-11", "Broken Book"));

        BorrowRecordStore store = new BorrowRecordStore();
        BorrowPolicyRouter router = new BorrowPolicyRouter(new StudentBorrowPolicy(), new TeacherBorrowPolicy());
        MockEmailNoticeSender emailSender = new MockEmailNoticeSender();
        BorrowNoticeListener noticeListener = new BorrowNoticeListener(emailSender);
        BorrowAuditListener auditListener = new BorrowAuditListener();

        BorrowEventPublisher publisher = new BorrowEventPublisher();
        publisher.addListener(noticeListener);
        publisher.addListener(auditListener);

        StandardBorrowWorkflow workflow = new StandardBorrowWorkflow(catalog, router, store, publisher);

        // 借阅成功：两个监听器各收到 1 次事件
        workflow.execute(new BorrowRequest("stu-9", BorrowerRole.STUDENT, "B-10"));
        assertEquals(1, noticeListener.getReceivedCount());
        assertEquals(1, emailSender.getSentNotices().size());
        assertEquals(1, auditListener.getAuditLogs().size());

        // 借阅失败：监听器计数均不增加
        assertThrows(IllegalStateException.class,
                () -> workflow.execute(new BorrowRequest("stu-9", BorrowerRole.STUDENT, "B-11")));
        assertEquals(1, noticeListener.getReceivedCount());
        assertEquals(1, emailSender.getSentNotices().size());
        assertEquals(1, auditListener.getAuditLogs().size());
    }

    @Test
    @DisplayName("T17：SmsNoticeAdapter 适配 LegacySmsClient，正确映射成功与 false 失败异常（L08）")
    void t17_smsNoticeAdapterSuccessAndFailure() {
        LegacySmsClient legacyClient = new LegacySmsClient();
        SmsNoticeAdapter adapter = new SmsNoticeAdapter(legacyClient);

        // 成功路径
        adapter.send("13800138000", "借阅成功通知");
        assertEquals(1, legacyClient.getPushedMessages().size());
        assertEquals("13800138000", legacyClient.getPushedMessages().get(0).recipient());
        assertEquals("借阅成功通知", legacyClient.getPushedMessages().get(0).message());

        // 失败路径：pushText 返回 false 映射为 NoticeDeliveryException
        legacyClient.setGatewayAvailable(false);
        NoticeDeliveryException ex = assertThrows(
                NoticeDeliveryException.class,
                () -> adapter.send("13800138000", "失败通知"));
        assertTrue(ex.getMessage().contains("13800138000"));
        assertEquals(2, legacyClient.getPushedMessages().size());
    }
}

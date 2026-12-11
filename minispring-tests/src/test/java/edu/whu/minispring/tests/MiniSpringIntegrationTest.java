package edu.whu.minispring.tests;

import edu.whu.minispring.core.aop.TraceRecorder;
import edu.whu.minispring.core.bean.ScopeType;
import edu.whu.minispring.core.context.MiniApplicationContext;
import edu.whu.minispring.core.metrics.BeanAccessStats;
import edu.whu.minispring.library.LibraryOperations;
import edu.whu.minispring.library.LibraryService;
import edu.whu.minispring.library.event.BorrowAuditListener;
import edu.whu.minispring.library.event.BorrowEventPublisher;
import edu.whu.minispring.library.event.BorrowNoticeListener;
import edu.whu.minispring.library.model.BookStatus;
import edu.whu.minispring.library.model.BorrowRecord;
import edu.whu.minispring.library.model.BorrowRequest;
import edu.whu.minispring.library.model.BorrowerRole;
import edu.whu.minispring.library.notice.LegacySmsClient;
import edu.whu.minispring.library.notice.SmsNoticeAdapter;
import edu.whu.minispring.library.policy.BorrowPolicyRouter;
import edu.whu.minispring.library.policy.StudentBorrowPolicy;
import edu.whu.minispring.library.policy.TeacherBorrowPolicy;
import edu.whu.minispring.library.state.Book;
import edu.whu.minispring.library.store.BookCatalog;
import edu.whu.minispring.library.store.BorrowRecordStore;
import edu.whu.minispring.library.workflow.StandardBorrowWorkflow;
import edu.whu.minispring.venue.CampusNoticeSender;
import edu.whu.minispring.venue.EmailNoticeSender;
import edu.whu.minispring.venue.VenueOperations;
import edu.whu.minispring.venue.VenueService;
import edu.whu.minispring.venue.VenueStore;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 框架与业务端到端集成测试，覆盖 T14（V01–V02）与 T18（L06–L07）。
 */
class MiniSpringIntegrationTest {

    @Test
    @DisplayName("T14：场地登记在 MiniSpring 中装配运行，验证回执、记录、邮件通知、单例代理与 AOP")
    void t14_venueRegistrationIntegration() {
        TraceRecorder recorder = new TraceRecorder();
        try (MiniApplicationContext ctx = new MiniApplicationContext(recorder)) {
            ctx.register("venueStore", VenueStore.class, ScopeType.SINGLETON);
            ctx.register("campusNotice", CampusNoticeSender.class, ScopeType.SINGLETON);
            ctx.register("emailNotice", EmailNoticeSender.class, ScopeType.SINGLETON);
            ctx.register("venueService", VenueService.class, ScopeType.SINGLETON);
            ctx.start();

            // V02：两次获取返回同一单例 JDK 代理
            VenueOperations service1 = ctx.getBean(VenueOperations.class);
            VenueOperations service2 = ctx.getBean(VenueOperations.class);
            assertSame(service1, service2);
            assertTrue(Proxy.isProxyClass(service1.getClass()));

            // V01：登记 A-801 / 教学楼201 / 小林
            String receipt = service1.reserve("A-801", "教学楼201", "小林");
            assertEquals("场地已登记:A-801:教学楼201", receipt);
            assertEquals(1, service1.getRegisteredCount());

            VenueStore store = ctx.getBean(VenueStore.class);
            assertEquals(List.of("A-801:教学楼201"), store.getRecords());

            // @Qualifier("emailNotice") 仅向邮件通知渠道发送回执
            EmailNoticeSender emailNotice = ctx.getBean("emailNotice", EmailNoticeSender.class);
            CampusNoticeSender campusNotice = ctx.getBean("campusNotice", CampusNoticeSender.class);
            assertEquals(1, emailNotice.getSentRecords().size());
            assertEquals("小林", emailNotice.getSentRecords().get(0).recipient());
            assertEquals(receipt, emailNotice.getSentRecords().get(0).message());
            assertTrue(campusNotice.getSentRecords().isEmpty());

            // 仅 @Monitored 的 reserve() 触发拦截器链，getRegisteredCount() 不触发
            assertEquals(List.of("log-enter", "timer-start", "timer-end", "log-exit"), recorder.getEvents());
            assertEquals(new BeanAccessStats(5, 5, 0), ctx.getBeanAccessStats());
        }
    }

    @Test
    @DisplayName("T18：不修改 minispring-core 装配图书借阅与短信适配器并执行，验证 AOP 与访问统计")
    void t18_libraryWithSmsAdapterIntegration() {
        TraceRecorder recorder = new TraceRecorder();
        try (MiniApplicationContext ctx = new MiniApplicationContext(recorder)) {
            ctx.register("bookCatalog", BookCatalog.class, ScopeType.SINGLETON);
            ctx.register("recordStore", BorrowRecordStore.class, ScopeType.SINGLETON);
            ctx.register("studentPolicy", StudentBorrowPolicy.class, ScopeType.SINGLETON);
            ctx.register("teacherPolicy", TeacherBorrowPolicy.class, ScopeType.SINGLETON);
            ctx.register("policyRouter", BorrowPolicyRouter.class, ScopeType.SINGLETON);
            ctx.register("eventPublisher", BorrowEventPublisher.class, ScopeType.SINGLETON);
            ctx.register("legacySmsClient", LegacySmsClient.class, ScopeType.SINGLETON);
            ctx.register("noticeSender", SmsNoticeAdapter.class, ScopeType.SINGLETON);
            ctx.register("noticeListener", BorrowNoticeListener.class, ScopeType.SINGLETON);
            ctx.register("auditListener", BorrowAuditListener.class, ScopeType.SINGLETON);
            ctx.register("borrowWorkflow", StandardBorrowWorkflow.class, ScopeType.SINGLETON);
            ctx.register("libraryService", LibraryService.class, ScopeType.SINGLETON);
            ctx.start();

            BookCatalog catalog = ctx.getBean(BookCatalog.class);
            catalog.addBook(Book.available("BOOK-100", "Design Patterns"));

            BorrowEventPublisher publisher = ctx.getBean(BorrowEventPublisher.class);
            BorrowNoticeListener noticeListener = ctx.getBean(BorrowNoticeListener.class);
            BorrowAuditListener auditListener = ctx.getBean(BorrowAuditListener.class);
            publisher.addListener(noticeListener);
            publisher.addListener(auditListener);

            // L06：通过容器获取 LibraryOperations 代理接口
            LibraryOperations library = ctx.getBean(LibraryOperations.class);
            assertTrue(Proxy.isProxyClass(library.getClass()));

            // L07：切换到短信适配器借阅成功，第三方 pushText 被调用一次
            BorrowRecord record = library.borrowBook(
                    new BorrowRequest("13900008888", BorrowerRole.TEACHER, "BOOK-100"));
            assertEquals(30, record.borrowDays());
            assertEquals(BookStatus.BORROWED, library.getBookStatus("BOOK-100"));
            assertEquals(1, library.getRecordCount());

            LegacySmsClient smsClient = ctx.getBean(LegacySmsClient.class);
            assertEquals(1, smsClient.getPushedMessages().size());
            assertEquals("13900008888", smsClient.getPushedMessages().get(0).recipient());
            assertTrue(smsClient.getPushedMessages().get(0).message().contains("BOOK-100"));
            assertTrue(smsClient.getPushedMessages().get(0).message().contains("30"));
            assertEquals(1, auditListener.getAuditLogs().size());

            // 验证 AOP 拦截器链轨迹与外部 Bean 访问统计
            assertEquals(List.of("log-enter", "timer-start", "timer-end", "log-exit"), recorder.getEvents());
            assertEquals(1, recorder.getRecordedDurationsNanos().size());
            assertEquals(new BeanAccessStats(6, 6, 0), ctx.getBeanAccessStats());
        }
    }
}

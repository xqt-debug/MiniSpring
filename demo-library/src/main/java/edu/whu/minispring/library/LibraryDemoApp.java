package edu.whu.minispring.library;

import edu.whu.minispring.core.bean.ScopeType;
import edu.whu.minispring.core.context.MiniApplicationContext;
import edu.whu.minispring.library.event.BorrowAuditListener;
import edu.whu.minispring.library.event.BorrowEventPublisher;
import edu.whu.minispring.library.event.BorrowNoticeListener;
import edu.whu.minispring.library.model.BorrowRecord;
import edu.whu.minispring.library.model.BorrowRequest;
import edu.whu.minispring.library.model.BorrowerRole;
import edu.whu.minispring.library.notice.LegacySmsClient;
import edu.whu.minispring.library.notice.MockEmailNoticeSender;
import edu.whu.minispring.library.notice.SmsNoticeAdapter;
import edu.whu.minispring.library.policy.BorrowPolicyRouter;
import edu.whu.minispring.library.policy.StudentBorrowPolicy;
import edu.whu.minispring.library.policy.TeacherBorrowPolicy;
import edu.whu.minispring.library.state.Book;
import edu.whu.minispring.library.store.BookCatalog;
import edu.whu.minispring.library.store.BorrowRecordStore;
import edu.whu.minispring.library.workflow.StandardBorrowWorkflow;

/**
 * 简化图书借阅演示入口：分别展示模拟邮件渠道与第三方短信适配器渠道的容器装配。
 */
public class LibraryDemoApp {
    public static void main(String[] args) {
        runWithEmailChannel();
        runWithSmsAdapterChannel();
    }

    private static void runWithEmailChannel() {
        System.out.println("=== 图书借阅演示（模拟邮件渠道） ===");
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            registerCommonBeans(ctx);
            ctx.register("noticeSender", MockEmailNoticeSender.class, ScopeType.SINGLETON);
            ctx.start();

            BookCatalog catalog = ctx.getBean(BookCatalog.class);
            catalog.addBook(Book.available("B-001", "Design Patterns"));
            catalog.addBook(Book.available("B-002", "Effective Java"));
            catalog.addBook(Book.underMaintenance("B-003", "Refactoring"));

            BorrowEventPublisher publisher = ctx.getBean(BorrowEventPublisher.class);
            BorrowAuditListener auditListener = ctx.getBean(BorrowAuditListener.class);
            publisher.addListener(ctx.getBean(BorrowNoticeListener.class));
            publisher.addListener(auditListener);

            LibraryOperations library = ctx.getBean(LibraryOperations.class);
            BorrowRecord r1 = library.borrowBook(new BorrowRequest("S-1001", BorrowerRole.STUDENT, "B-001"));
            BorrowRecord r2 = library.borrowBook(new BorrowRequest("T-2001", BorrowerRole.TEACHER, "B-002"));
            System.out.println("学生借阅记录: " + r1);
            System.out.println("教师借阅记录: " + r2);

            library.returnBook("B-001");
            System.out.println("归还后 B-001 状态: " + library.getBookStatus("B-001"));
            System.out.println("邮件通知记录: " + ctx.getBean(MockEmailNoticeSender.class).getSentNotices());
            System.out.println("审计日志记录: " + auditListener.getAuditLogs());
            System.out.println("AOP 拦截轨迹: " + ctx.getTraceRecorder().getEvents());
            System.out.println("Bean 访问统计: " + ctx.getBeanAccessStats());
        }
    }

    private static void runWithSmsAdapterChannel() {
        System.out.println("\n=== 图书借阅演示（SmsNoticeAdapter 适配 LegacySmsClient） ===");
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            registerCommonBeans(ctx);
            ctx.register("legacySmsClient", LegacySmsClient.class, ScopeType.SINGLETON);
            ctx.register("noticeSender", SmsNoticeAdapter.class, ScopeType.SINGLETON);
            ctx.start();

            BookCatalog catalog = ctx.getBean(BookCatalog.class);
            catalog.addBook(Book.available("B-010", "Clean Architecture"));

            BorrowEventPublisher publisher = ctx.getBean(BorrowEventPublisher.class);
            publisher.addListener(ctx.getBean(BorrowNoticeListener.class));
            publisher.addListener(ctx.getBean(BorrowAuditListener.class));

            LibraryOperations library = ctx.getBean(LibraryOperations.class);
            BorrowRecord record = library.borrowBook(new BorrowRequest("13800001234", BorrowerRole.STUDENT, "B-010"));
            System.out.println("短信渠道借阅记录: " + record);
            System.out.println("第三方短信推送记录: " + ctx.getBean(LegacySmsClient.class).getPushedMessages());
            System.out.println("Bean 访问统计: " + ctx.getBeanAccessStats());
        }
    }

    private static void registerCommonBeans(MiniApplicationContext ctx) {
        ctx.register("bookCatalog", BookCatalog.class, ScopeType.SINGLETON);
        ctx.register("recordStore", BorrowRecordStore.class, ScopeType.SINGLETON);
        ctx.register("studentPolicy", StudentBorrowPolicy.class, ScopeType.SINGLETON);
        ctx.register("teacherPolicy", TeacherBorrowPolicy.class, ScopeType.SINGLETON);
        ctx.register("policyRouter", BorrowPolicyRouter.class, ScopeType.SINGLETON);
        ctx.register("eventPublisher", BorrowEventPublisher.class, ScopeType.SINGLETON);
        ctx.register("noticeListener", BorrowNoticeListener.class, ScopeType.SINGLETON);
        ctx.register("auditListener", BorrowAuditListener.class, ScopeType.SINGLETON);
        ctx.register("borrowWorkflow", StandardBorrowWorkflow.class, ScopeType.SINGLETON);
        ctx.register("libraryService", LibraryService.class, ScopeType.SINGLETON);
    }
}

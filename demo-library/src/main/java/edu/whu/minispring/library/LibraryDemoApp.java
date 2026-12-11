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
 * Runnable demo for the library borrowing application showcasing email and SMS adapter channels.
 */
public class LibraryDemoApp {
    public static void main(String[] args) {
        runWithEmailChannel();
        runWithSmsAdapterChannel();
    }

    private static void runWithEmailChannel() {
        System.out.println("=== Library Demo (Email Channel) ===");
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            registerCommonBeans(ctx);
            ctx.register("noticeSender", MockEmailNoticeSender.class, ScopeType.SINGLETON);
            ctx.start();

            BookCatalog catalog = ctx.getBean(BookCatalog.class);
            catalog.addBook(Book.available("B-001", "Design Patterns"));
            catalog.addBook(Book.available("B-002", "Effective Java"));
            catalog.addBook(Book.underMaintenance("B-003", "Refactoring"));

            BorrowEventPublisher publisher = ctx.getBean(BorrowEventPublisher.class);
            BorrowNoticeListener noticeListener = ctx.getBean(BorrowNoticeListener.class);
            BorrowAuditListener auditListener = ctx.getBean(BorrowAuditListener.class);
            publisher.addListener(noticeListener);
            publisher.addListener(auditListener);

            LibraryOperations library = ctx.getBean(LibraryOperations.class);
            BorrowRecord r1 = library.borrowBook(new BorrowRequest("S-1001", BorrowerRole.STUDENT, "B-001"));
            BorrowRecord r2 = library.borrowBook(new BorrowRequest("T-2001", BorrowerRole.TEACHER, "B-002"));
            System.out.println("Student borrow: " + r1);
            System.out.println("Teacher borrow: " + r2);

            library.returnBook("B-001");
            System.out.println("B-001 status after return: " + library.getBookStatus("B-001"));
            System.out.println("Email notices: " + ctx.getBean(MockEmailNoticeSender.class).getSentNotices());
            System.out.println("Audit logs: " + auditListener.getAuditLogs());
            System.out.println("AOP trace: " + ctx.getTraceRecorder().getEvents());
            System.out.println("Bean access stats: " + ctx.getBeanAccessStats());
        }
    }

    private static void runWithSmsAdapterChannel() {
        System.out.println("\n=== Library Demo (LegacySmsClient via SmsNoticeAdapter) ===");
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
            BorrowRecord r = library.borrowBook(new BorrowRequest("13800001234", BorrowerRole.STUDENT, "B-010"));
            System.out.println("SMS borrow record: " + r);
            System.out.println("LegacySmsClient pushed: " + ctx.getBean(LegacySmsClient.class).getPushedMessages());
            System.out.println("Bean access stats: " + ctx.getBeanAccessStats());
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

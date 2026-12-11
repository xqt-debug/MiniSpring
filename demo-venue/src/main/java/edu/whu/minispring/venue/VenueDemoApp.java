package edu.whu.minispring.venue;

import edu.whu.minispring.core.bean.ScopeType;
import edu.whu.minispring.core.context.MiniApplicationContext;

import java.lang.reflect.Proxy;

/**
 * Runnable demo for the campus venue registration application (scenarios V01 & V02).
 */
public class VenueDemoApp {
    public static void main(String[] args) {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("venueStore", VenueStore.class, ScopeType.SINGLETON);
            ctx.register("campusNotice", CampusNoticeSender.class, ScopeType.SINGLETON);
            ctx.register("emailNotice", EmailNoticeSender.class, ScopeType.SINGLETON);
            ctx.register("venueService", VenueService.class, ScopeType.SINGLETON);
            ctx.start();

            VenueOperations service1 = ctx.getBean(VenueOperations.class);
            VenueOperations service2 = ctx.getBean(VenueOperations.class);
            String receipt = service1.reserve("A-801", "教学楼201", "小林");

            EmailNoticeSender emailNotice = ctx.getBean("emailNotice", EmailNoticeSender.class);
            VenueStore store = ctx.getBean(VenueStore.class);

            System.out.println("=== Venue Registration Demo ===");
            System.out.println("Receipt: " + receipt);
            System.out.println("Stored records: " + store.getRecords());
            System.out.println("Registered count: " + service1.getRegisteredCount());
            System.out.println("Email notices sent: " + emailNotice.getSentRecords());
            System.out.println("Same singleton proxy: " + (service1 == service2));
            System.out.println("Is JDK proxy: " + Proxy.isProxyClass(service1.getClass()));
            System.out.println("AOP trace: " + ctx.getTraceRecorder().getEvents());
            System.out.println("Bean access stats: " + ctx.getBeanAccessStats());
        }
    }
}

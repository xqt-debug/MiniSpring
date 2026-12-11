package edu.whu.minispring.venue;

import edu.whu.minispring.core.bean.ScopeType;
import edu.whu.minispring.core.context.MiniApplicationContext;

import java.lang.reflect.Proxy;

/**
 * 校园场地登记演示入口（覆盖验收场景 V01 与 V02）。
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

            System.out.println("=== 场地登记演示 ===");
            System.out.println("返回回执: " + receipt);
            System.out.println("内存记录: " + store.getRecords());
            System.out.println("登记总数: " + service1.getRegisteredCount());
            System.out.println("邮件通知: " + emailNotice.getSentRecords());
            System.out.println("两次获取为同一单例代理: " + (service1 == service2));
            System.out.println("是否为 JDK 动态代理: " + Proxy.isProxyClass(service1.getClass()));
            System.out.println("AOP 拦截轨迹: " + ctx.getTraceRecorder().getEvents());
            System.out.println("Bean 访问统计: " + ctx.getBeanAccessStats());
        }
    }
}

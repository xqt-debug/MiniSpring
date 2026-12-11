package edu.whu.minispring.venue;

/**
 * 场地登记对外业务接口，供 MiniSpring 通过 JDK 动态代理暴露。
 */
public interface VenueOperations {
    String reserve(String activityId, String room, String leader);

    int getRegisteredCount();
}

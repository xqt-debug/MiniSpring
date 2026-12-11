package edu.whu.minispring.venue;

import edu.whu.minispring.core.annotation.Monitored;
import edu.whu.minispring.core.annotation.Qualifier;

/**
 * 场地登记核心服务：通过 @Qualifier("emailNotice") 指定邮件通知，并对 reserve() 启用 @Monitored 监控。
 */
public class VenueService implements VenueOperations {
    private final VenueStore venueStore;
    private final NoticeSender noticeSender;

    public VenueService(VenueStore venueStore, @Qualifier("emailNotice") NoticeSender noticeSender) {
        this.venueStore = venueStore;
        this.noticeSender = noticeSender;
    }

    @Override
    @Monitored
    public String reserve(String activityId, String room, String leader) {
        String record = activityId + ":" + room;
        venueStore.save(record);
        String receipt = "场地已登记:" + record;
        noticeSender.send(leader, receipt);
        return receipt;
    }

    @Override
    public int getRegisteredCount() {
        return venueStore.count();
    }
}

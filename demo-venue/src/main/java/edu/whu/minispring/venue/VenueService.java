package edu.whu.minispring.venue;

import edu.whu.minispring.core.annotation.Monitored;
import edu.whu.minispring.core.annotation.Qualifier;

/**
 * Venue registration service wired by MiniSpring with @Qualifier("emailNotice")
 * and @Monitored AOP enhancement on reserve().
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

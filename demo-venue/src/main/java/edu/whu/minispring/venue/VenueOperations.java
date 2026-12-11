package edu.whu.minispring.venue;

/**
 * Business interface for venue registration operations.
 */
public interface VenueOperations {
    String reserve(String activityId, String room, String leader);

    int getRegisteredCount();
}

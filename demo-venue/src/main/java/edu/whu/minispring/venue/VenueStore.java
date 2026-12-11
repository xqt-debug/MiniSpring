package edu.whu.minispring.venue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * In-memory store for venue registration records ("activityId:room").
 */
public class VenueStore {
    private final List<String> records = new ArrayList<>();

    public VenueStore() {
    }

    public void save(String record) {
        records.add(record);
    }

    public List<String> getRecords() {
        return Collections.unmodifiableList(new ArrayList<>(records));
    }

    public int count() {
        return records.size();
    }
}

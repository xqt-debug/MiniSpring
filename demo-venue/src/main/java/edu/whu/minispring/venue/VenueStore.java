package edu.whu.minispring.venue;

import java.util.ArrayList;
import java.util.List;

/**
 * 场地登记记录内存存储器，每条记录格式为“活动编号:场地名称”。
 */
public class VenueStore {
    private final List<String> records = new ArrayList<>();

    public VenueStore() {
    }

    public void save(String record) {
        records.add(record);
    }

    public List<String> getRecords() {
        return List.copyOf(records);
    }

    public int count() {
        return records.size();
    }
}

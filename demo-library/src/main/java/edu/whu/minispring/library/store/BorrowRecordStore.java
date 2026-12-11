package edu.whu.minispring.library.store;

import edu.whu.minispring.library.model.BorrowRecord;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * In-memory store for completed borrow records.
 */
public class BorrowRecordStore {
    private final List<BorrowRecord> records = new ArrayList<>();

    public BorrowRecordStore() {
    }

    public void save(BorrowRecord record) {
        records.add(record);
    }

    public List<BorrowRecord> getAllRecords() {
        return Collections.unmodifiableList(new ArrayList<>(records));
    }

    public int count() {
        return records.size();
    }
}

package edu.whu.minispring.library.store;

import edu.whu.minispring.library.model.BorrowRecord;

import java.util.ArrayList;
import java.util.List;

/**
 * 内存借阅记录存储器。
 */
public class BorrowRecordStore {
    private final List<BorrowRecord> records = new ArrayList<>();

    public BorrowRecordStore() {
    }

    public void save(BorrowRecord record) {
        records.add(record);
    }

    public List<BorrowRecord> getAllRecords() {
        return List.copyOf(records);
    }

    public int count() {
        return records.size();
    }
}

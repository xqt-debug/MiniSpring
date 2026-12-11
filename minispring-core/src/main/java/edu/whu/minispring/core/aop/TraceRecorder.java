package edu.whu.minispring.core.aop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Records observable AOP interceptor trace events for verification without relying on stdout.
 */
public class TraceRecorder {
    private final List<String> events = new ArrayList<>();
    private final List<Long> recordedDurationsNanos = new ArrayList<>();

    public void record(String event) {
        events.add(event);
    }

    public void recordDuration(long durationNanos) {
        recordedDurationsNanos.add(durationNanos);
    }

    public List<String> getEvents() {
        return Collections.unmodifiableList(new ArrayList<>(events));
    }

    public List<Long> getRecordedDurationsNanos() {
        return Collections.unmodifiableList(new ArrayList<>(recordedDurationsNanos));
    }

    public void clear() {
        events.clear();
        recordedDurationsNanos.clear();
    }
}

package edu.whu.minispring.core.aop;

import java.util.ArrayList;
import java.util.List;

/**
 * 可观察的 AOP 拦截轨迹记录器，便于自动化测试断言执行顺序，避免仅依赖控制台打印。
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
        return List.copyOf(events);
    }

    public List<Long> getRecordedDurationsNanos() {
        return List.copyOf(recordedDurationsNanos);
    }

    public void clear() {
        events.clear();
        recordedDurationsNanos.clear();
    }
}

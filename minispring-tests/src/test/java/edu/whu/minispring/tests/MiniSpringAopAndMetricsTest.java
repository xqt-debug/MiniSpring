package edu.whu.minispring.tests;

import edu.whu.minispring.core.annotation.Monitored;
import edu.whu.minispring.core.aop.TraceRecorder;
import edu.whu.minispring.core.bean.ScopeType;
import edu.whu.minispring.core.context.MiniApplicationContext;
import edu.whu.minispring.core.exception.BeanTypeMismatchException;
import edu.whu.minispring.core.exception.NoSuchBeanDefinitionException;
import edu.whu.minispring.core.metrics.BeanAccessStats;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * AOP proxy, interceptor chain, and MetricsBeanFactory decorator tests covering T09 through T13.
 */
class MiniSpringAopAndMetricsTest {

    static TraceRecorder currentRecorder;
    static final AtomicInteger TARGET_EXECUTION_COUNT = new AtomicInteger();

    public interface WorkService {
        String doWork(String input);

        String doUnmonitored();

        void failWithRuntime();
    }

    public static class WorkServiceImpl implements WorkService {
        public WorkServiceImpl() {
        }

        @Override
        @Monitored
        public String doWork(String input) {
            TARGET_EXECUTION_COUNT.incrementAndGet();
            if (currentRecorder != null) {
                currentRecorder.record("target");
            }
            return "done:" + input;
        }

        @Override
        public String doUnmonitored() {
            return "plain";
        }

        @Override
        @Monitored
        public void failWithRuntime() {
            TARGET_EXECUTION_COUNT.incrementAndGet();
            if (currentRecorder != null) {
                currentRecorder.record("target");
            }
            throw new IllegalArgumentException("boom-runtime");
        }
    }

    public static class WorkCaller {
        private final WorkService workService;

        public WorkCaller(WorkService workService) {
            this.workService = workService;
        }

        public WorkService getWorkService() {
            return workService;
        }
    }

    public static class LeafComponent {
        public LeafComponent() {
        }
    }

    public static class CompositeService {
        private final LeafComponent leaf;
        private final WorkService workService;

        public CompositeService(LeafComponent leaf, WorkService workService) {
            this.leaf = leaf;
            this.workService = workService;
        }

        public LeafComponent getLeaf() {
            return leaf;
        }

        public WorkService getWorkService() {
            return workService;
        }
    }

    @Test
    @DisplayName("T09: Monitored method runs log-enter/timer-start/target/timer-end/log-exit once")
    void t09_monitoredInterceptorChainOrderAndSingleTargetCall() {
        TARGET_EXECUTION_COUNT.set(0);
        TraceRecorder recorder = new TraceRecorder();
        currentRecorder = recorder;

        try (MiniApplicationContext ctx = new MiniApplicationContext(recorder)) {
            ctx.register("workService", WorkServiceImpl.class, ScopeType.SINGLETON);
            ctx.start();

            WorkService service = ctx.getBean(WorkService.class);
            assertTrue(Proxy.isProxyClass(service.getClass()));

            String result = service.doWork("task-1");
            assertEquals("done:task-1", result);
            assertEquals(1, TARGET_EXECUTION_COUNT.get());
            assertEquals(
                    List.of("log-enter", "timer-start", "target", "timer-end", "log-exit"),
                    recorder.getEvents());
            assertEquals(1, recorder.getRecordedDurationsNanos().size());

            // Non-monitored method must not trigger interceptors
            recorder.clear();
            assertEquals("plain", service.doUnmonitored());
            assertTrue(recorder.getEvents().isEmpty());
        }
    }

    @Test
    @DisplayName("T10: Target runtime exception propagates unchanged while both finally blocks execute")
    void t10_exceptionPropagationAndFinallyExecution() {
        TARGET_EXECUTION_COUNT.set(0);
        TraceRecorder recorder = new TraceRecorder();
        currentRecorder = recorder;

        try (MiniApplicationContext ctx = new MiniApplicationContext(recorder)) {
            ctx.register("workService", WorkServiceImpl.class, ScopeType.SINGLETON);
            ctx.start();

            WorkService service = ctx.getBean(WorkService.class);
            IllegalArgumentException thrown = assertThrows(
                    IllegalArgumentException.class, service::failWithRuntime);
            assertEquals("boom-runtime", thrown.getMessage());
            assertEquals(1, TARGET_EXECUTION_COUNT.get());
            assertEquals(
                    List.of("log-enter", "timer-start", "target", "timer-end", "log-exit"),
                    recorder.getEvents());
        }
    }

    @Test
    @DisplayName("T11: Proxied bean injected via interface remains a proxy; concrete class lookup fails")
    void t11_proxyInjectedAndConcreteClassLookupFails() {
        TraceRecorder recorder = new TraceRecorder();
        currentRecorder = recorder;

        try (MiniApplicationContext ctx = new MiniApplicationContext(recorder)) {
            ctx.register("workService", WorkServiceImpl.class, ScopeType.SINGLETON);
            ctx.register("workCaller", WorkCaller.class, ScopeType.SINGLETON);
            ctx.start();

            WorkCaller caller = ctx.getBean(WorkCaller.class);
            assertTrue(Proxy.isProxyClass(caller.getWorkService().getClass()));
            assertEquals("done:injected", caller.getWorkService().doWork("injected"));
            assertEquals(
                    List.of("log-enter", "timer-start", "target", "timer-end", "log-exit"),
                    recorder.getEvents());

            // Requesting JDK-proxied bean by concrete implementation class must fail clearly
            assertThrows(BeanTypeMismatchException.class, () -> ctx.getBean(WorkServiceImpl.class));
        }
    }

    @Test
    @DisplayName("T12: MetricsBeanFactory counts 2 successes + 1 failure accurately without swallowing exceptions")
    void t12_metricsDecoratorExternalCounts() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("leaf", LeafComponent.class, ScopeType.SINGLETON);
            ctx.start();

            assertNotNull(ctx.getBean("leaf"));
            assertNotNull(ctx.getBean(LeafComponent.class));
            assertThrows(NoSuchBeanDefinitionException.class, () -> ctx.getBean("missingBean"));

            BeanAccessStats stats = ctx.getBeanAccessStats();
            assertEquals(3, stats.totalRequests());
            assertEquals(2, stats.successfulRequests());
            assertEquals(1, stats.failedRequests());
            assertEquals(stats.totalRequests(), stats.successfulRequests() + stats.failedRequests());

            // Reading stats again must not change counts
            assertEquals(stats, ctx.getBeanAccessStats());
        }
    }

    @Test
    @DisplayName("T13: Recursive dependency resolution does not increment external stats; decorator preserves semantics")
    void t13_recursiveDependencyNotCountedAndSemanticsPreserved() {
        TraceRecorder recorder = new TraceRecorder();
        currentRecorder = recorder;

        try (MiniApplicationContext ctx = new MiniApplicationContext(recorder)) {
            ctx.register("leaf", LeafComponent.class, ScopeType.SINGLETON);
            ctx.register("workService", WorkServiceImpl.class, ScopeType.SINGLETON);
            ctx.register("composite", CompositeService.class, ScopeType.SINGLETON);
            ctx.start();

            // Single external getBean triggers recursive creation of leaf and workService
            CompositeService c1 = ctx.getBean(CompositeService.class);
            assertEquals(new BeanAccessStats(1, 1, 0), ctx.getBeanAccessStats());

            // Second external getBean verifies singleton identity and proxy preserved
            CompositeService c2 = ctx.getBean("composite", CompositeService.class);
            assertSame(c1, c2);
            assertTrue(Proxy.isProxyClass(c1.getWorkService().getClass()));
            assertEquals(new BeanAccessStats(2, 2, 0), ctx.getBeanAccessStats());
        }
    }
}

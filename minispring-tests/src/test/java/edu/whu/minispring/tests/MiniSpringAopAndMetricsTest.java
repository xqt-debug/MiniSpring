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
 * AOP 动态代理、拦截器链与 MetricsBeanFactory 访问统计装饰器测试，覆盖 T09 至 T13。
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
    @DisplayName("T09：@Monitored 方法按 log-enter/timer-start/target/timer-end/log-exit 执行且目标仅运行一次")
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

            // 未标注 @Monitored 的方法不触发拦截器
            recorder.clear();
            assertEquals("plain", service.doUnmonitored());
            assertTrue(recorder.getEvents().isEmpty());
        }
    }

    @Test
    @DisplayName("T10：目标抛出运行时异常时原样传播且两层 finally 逻辑均正常执行")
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
    @DisplayName("T11：代理 Bean 经接口注入其他 Bean 后仍经过代理；按具体实现类获取明确报错")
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

            // 按具体实现类请求已代理 Bean 必须抛出类型不匹配异常
            assertThrows(BeanTypeMismatchException.class, () -> ctx.getBean(WorkServiceImpl.class));
        }
    }

    @Test
    @DisplayName("T12：MetricsBeanFactory 统计 2 次成功与 1 次失败准确无误且不吞异常")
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

            // 读取统计快照本身不增加计数
            assertEquals(stats, ctx.getBeanAccessStats());
        }
    }

    @Test
    @DisplayName("T13：内部递归依赖解析不计入外部统计，装饰器不破坏作用域与代理语义")
    void t13_recursiveDependencyNotCountedAndSemanticsPreserved() {
        TraceRecorder recorder = new TraceRecorder();
        currentRecorder = recorder;

        try (MiniApplicationContext ctx = new MiniApplicationContext(recorder)) {
            ctx.register("leaf", LeafComponent.class, ScopeType.SINGLETON);
            ctx.register("workService", WorkServiceImpl.class, ScopeType.SINGLETON);
            ctx.register("composite", CompositeService.class, ScopeType.SINGLETON);
            ctx.start();

            // 单次外部 getBean 触发内部递归创建 leaf 与 workService，仅计 1 次外部请求
            CompositeService c1 = ctx.getBean(CompositeService.class);
            assertEquals(new BeanAccessStats(1, 1, 0), ctx.getBeanAccessStats());

            // 再次获取确认单例与代理语义均未受装饰器影响
            CompositeService c2 = ctx.getBean("composite", CompositeService.class);
            assertSame(c1, c2);
            assertTrue(Proxy.isProxyClass(c1.getWorkService().getClass()));
            assertEquals(new BeanAccessStats(2, 2, 0), ctx.getBeanAccessStats());
        }
    }
}

package edu.whu.minispring.tests;

import edu.whu.minispring.core.annotation.Destroy;
import edu.whu.minispring.core.annotation.Init;
import edu.whu.minispring.core.annotation.Qualifier;
import edu.whu.minispring.core.bean.ScopeType;
import edu.whu.minispring.core.context.MiniApplicationContext;
import edu.whu.minispring.core.exception.BeanTypeMismatchException;
import edu.whu.minispring.core.exception.CircularDependencyException;
import edu.whu.minispring.core.exception.MiniSpringException;
import edu.whu.minispring.core.exception.NoSuchBeanDefinitionException;
import edu.whu.minispring.core.exception.NoUniqueBeanDefinitionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 框架核心单元测试，覆盖用例 T01 至 T08。
 */
class MiniSpringCoreTest {

    static final List<String> LIFECYCLE_LOG = new ArrayList<>();
    static final AtomicInteger SINGLETON_CTOR_COUNT = new AtomicInteger();
    static final AtomicInteger SINGLETON_INIT_COUNT = new AtomicInteger();
    static final AtomicInteger PROTOTYPE_INIT_COUNT = new AtomicInteger();
    static final AtomicInteger PROTOTYPE_DESTROY_COUNT = new AtomicInteger();

    @BeforeEach
    void resetCounters() {
        LIFECYCLE_LOG.clear();
        SINGLETON_CTOR_COUNT.set(0);
        SINGLETON_INIT_COUNT.set(0);
        PROTOTYPE_INIT_COUNT.set(0);
        PROTOTYPE_DESTROY_COUNT.set(0);
    }

    public interface Greeter {
        String greet();
    }

    public static class SimpleGreeter implements Greeter {
        public SimpleGreeter() {
        }

        @Override
        public String greet() {
            return "hello";
        }
    }

    public static class TrackedSingleton {
        public TrackedSingleton() {
            SINGLETON_CTOR_COUNT.incrementAndGet();
        }

        @Init
        public void onInit() {
            SINGLETON_INIT_COUNT.incrementAndGet();
        }
    }

    public static class TrackedPrototype {
        public TrackedPrototype() {
        }

        @Init
        public void onInit() {
            PROTOTYPE_INIT_COUNT.incrementAndGet();
        }

        @Destroy
        public void onDestroy() {
            PROTOTYPE_DESTROY_COUNT.incrementAndGet();
        }
    }

    public static class DependencyB {
        public DependencyB() {
        }
    }

    public static class ConsumerA {
        private final DependencyB dependencyB;

        public ConsumerA(DependencyB dependencyB) {
            this.dependencyB = dependencyB;
        }

        public DependencyB getDependencyB() {
            return dependencyB;
        }
    }

    public interface Channel {
        String id();
    }

    public static class AlphaChannel implements Channel {
        public AlphaChannel() {
        }

        @Override
        public String id() {
            return "alpha";
        }
    }

    public static class BetaChannel implements Channel {
        public BetaChannel() {
        }

        @Override
        public String id() {
            return "beta";
        }
    }

    public static class AmbiguousConsumer {
        public AmbiguousConsumer(Channel channel) {
        }
    }

    public static class QualifiedConsumer {
        private final Channel channel;

        public QualifiedConsumer(@Qualifier("betaChannel") Channel channel) {
            this.channel = channel;
        }

        public Channel getChannel() {
            return channel;
        }
    }

    public static class MissingQualifierConsumer {
        public MissingQualifierConsumer(@Qualifier("nonExistent") Channel channel) {
        }
    }

    public static class WrongTypeQualifierConsumer {
        public WrongTypeQualifierConsumer(@Qualifier("depB") Channel channel) {
        }
    }

    public static class CycleA {
        public CycleA(CycleB b) {
        }
    }

    public static class CycleB {
        public CycleB(CycleA a) {
        }
    }

    public static class LifecycleFirst {
        public LifecycleFirst() {
        }

        @Init
        public void init() {
            LIFECYCLE_LOG.add("init:first");
        }

        @Destroy
        public void destroy() {
            LIFECYCLE_LOG.add("destroy:first");
        }
    }

    public static class LifecycleSecond {
        public LifecycleSecond(LifecycleFirst first) {
        }

        @Init
        public void init() {
            LIFECYCLE_LOG.add("init:second");
        }

        @Destroy
        public void destroy() {
            LIFECYCLE_LOG.add("destroy:second");
            throw new IllegalStateException("simulated destroy failure in second");
        }
    }

    @Test
    @DisplayName("T01：显式注册 Bean 后可按名称和业务接口类型正确获取")
    void t01_registerAndLookupByNameAndType() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("greeter", SimpleGreeter.class, ScopeType.SINGLETON);
            ctx.start();

            Object byName = ctx.getBean("greeter");
            Greeter byType = ctx.getBean(Greeter.class);

            assertNotNull(byName);
            assertSame(byName, byType);
            assertEquals("hello", byType.greet());
        }
    }

    @Test
    @DisplayName("T02：singleton 两次获取返回同一引用，构造与 @Init 仅执行一次")
    void t02_singletonIdentityAndSingleInit() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("tracked", TrackedSingleton.class, ScopeType.SINGLETON);
            ctx.start();

            TrackedSingleton first = ctx.getBean(TrackedSingleton.class);
            TrackedSingleton second = ctx.getBean(TrackedSingleton.class);

            assertSame(first, second);
            assertEquals(1, SINGLETON_CTOR_COUNT.get());
            assertEquals(1, SINGLETON_INIT_COUNT.get());
        }
    }

    @Test
    @DisplayName("T03：prototype 两次获取不同实例，各自执行 @Init 且容器关闭时不自动销毁")
    void t03_prototypeDistinctInstancesAndInit() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("proto", TrackedPrototype.class, ScopeType.PROTOTYPE);
            ctx.start();

            TrackedPrototype p1 = ctx.getBean(TrackedPrototype.class);
            TrackedPrototype p2 = ctx.getBean(TrackedPrototype.class);

            assertNotSame(p1, p2);
            assertEquals(2, PROTOTYPE_INIT_COUNT.get());
        }
        assertEquals(0, PROTOTYPE_DESTROY_COUNT.get());
    }

    @Test
    @DisplayName("T04：构造器依赖 A(B) 正确解析并按单例规则复用 B")
    void t04_constructorInjectionAndSingletonReuse() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("depB", DependencyB.class, ScopeType.SINGLETON);
            ctx.register("consumerA", ConsumerA.class, ScopeType.SINGLETON);
            ctx.start();

            ConsumerA a = ctx.getBean(ConsumerA.class);
            DependencyB b = ctx.getBean(DependencyB.class);

            assertNotNull(a.getDependencyB());
            assertSame(b, a.getDependencyB());
        }
    }

    @Test
    @DisplayName("T05：存在多个同类型候选且无 @Qualifier 时报告歧义")
    void t05_ambiguousCandidatesWithoutQualifier() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("alphaChannel", AlphaChannel.class, ScopeType.SINGLETON);
            ctx.register("betaChannel", BetaChannel.class, ScopeType.SINGLETON);
            ctx.register("consumer", AmbiguousConsumer.class, ScopeType.SINGLETON);
            ctx.start();

            assertThrows(NoUniqueBeanDefinitionException.class, () -> ctx.getBean(Channel.class));
            assertThrows(NoUniqueBeanDefinitionException.class, () -> ctx.getBean(AmbiguousConsumer.class));
        }
    }

    @Test
    @DisplayName("T06：@Qualifier 精确限定成功；名称不存在或类型不兼容时明确失败")
    void t06_qualifierSelectionAndFailures() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("alphaChannel", AlphaChannel.class, ScopeType.SINGLETON);
            ctx.register("betaChannel", BetaChannel.class, ScopeType.SINGLETON);
            ctx.register("depB", DependencyB.class, ScopeType.SINGLETON);
            ctx.register("qualified", QualifiedConsumer.class, ScopeType.SINGLETON);
            ctx.register("missingQual", MissingQualifierConsumer.class, ScopeType.SINGLETON);
            ctx.register("wrongTypeQual", WrongTypeQualifierConsumer.class, ScopeType.SINGLETON);
            ctx.start();

            QualifiedConsumer ok = ctx.getBean(QualifiedConsumer.class);
            assertEquals("beta", ok.getChannel().id());

            assertThrows(NoSuchBeanDefinitionException.class, () -> ctx.getBean(MissingQualifierConsumer.class));
            assertThrows(BeanTypeMismatchException.class, () -> ctx.getBean(WrongTypeQualifierConsumer.class));
        }
    }

    @Test
    @DisplayName("T07：检测到 A->B->A 循环依赖时展示完整路径，并正确复位创建标记")
    void t07_circularDependencyDetectionAndReset() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("cycleA", CycleA.class, ScopeType.SINGLETON);
            ctx.register("cycleB", CycleB.class, ScopeType.SINGLETON);
            ctx.register("greeter", SimpleGreeter.class, ScopeType.SINGLETON);
            ctx.start();

            CircularDependencyException ex = assertThrows(
                    CircularDependencyException.class, () -> ctx.getBean("cycleA"));
            assertTrue(ex.getMessage().contains("cycleA -> cycleB -> cycleA"),
                    "异常信息应包含完整循环路径，实际为: " + ex.getMessage());
            assertEquals(List.of("cycleA", "cycleB", "cycleA"), ex.getCyclePath());

            // 复位后无关 Bean 仍可正常创建，且失败的 cycleA 未进入缓存
            assertEquals("hello", ctx.getBean(Greeter.class).greet());
            assertThrows(CircularDependencyException.class, () -> ctx.getBean("cycleA"));
        }
    }

    @Test
    @DisplayName("T08：@Init/@Destroy 逆序清理、单项销毁异常隔离以及重复 close 幂等")
    void t08_lifecycleOrderErrorIsolationAndIdempotentClose() {
        MiniApplicationContext ctx = new MiniApplicationContext();
        ctx.register("first", LifecycleFirst.class, ScopeType.SINGLETON);
        ctx.register("second", LifecycleSecond.class, ScopeType.SINGLETON);
        ctx.start();

        // 获取 second 会先初始化依赖 first，再初始化 second
        ctx.getBean("second");
        assertEquals(List.of("init:first", "init:second"), LIFECYCLE_LOG);

        // 关闭时按逆序先销毁 second（抛异常），仍继续销毁 first 并最终汇总报错
        MiniSpringException destroyEx = assertThrows(MiniSpringException.class, ctx::close);
        assertTrue(destroyEx.getMessage().contains("simulated destroy failure in second"));
        assertEquals(List.of("init:first", "init:second", "destroy:second", "destroy:first"), LIFECYCLE_LOG);

        // 重复调用 close() 为幂等空操作，不重复执行销毁
        assertDoesNotThrow(ctx::close);
        assertEquals(List.of("init:first", "init:second", "destroy:second", "destroy:first"), LIFECYCLE_LOG);
    }
}

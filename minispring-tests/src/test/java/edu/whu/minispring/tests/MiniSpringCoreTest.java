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
 * Framework core unit tests covering T01 through T08.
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
    @DisplayName("T01: Register bean and retrieve by name and interface type")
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
    @DisplayName("T02: Singleton returns same reference with single constructor and @Init invocation")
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
    @DisplayName("T03: Prototype returns distinct instances, each initialized, not auto-destroyed")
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
    @DisplayName("T04: Constructor DI resolves A(B) and reuses singleton B")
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
    @DisplayName("T05: Ambiguous candidates without @Qualifier fail clearly")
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
    @DisplayName("T06: @Qualifier selects exact bean; missing name or type mismatch fails")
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
    @DisplayName("T07: Circular dependency A->B->A reports full cycle path and resets creation state")
    void t07_circularDependencyDetectionAndReset() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("cycleA", CycleA.class, ScopeType.SINGLETON);
            ctx.register("cycleB", CycleB.class, ScopeType.SINGLETON);
            ctx.register("greeter", SimpleGreeter.class, ScopeType.SINGLETON);
            ctx.start();

            CircularDependencyException ex = assertThrows(
                    CircularDependencyException.class, () -> ctx.getBean("cycleA"));
            assertTrue(ex.getMessage().contains("cycleA -> cycleB -> cycleA"),
                    "Expected full cycle path in message, got: " + ex.getMessage());
            assertEquals(List.of("cycleA", "cycleB", "cycleA"), ex.getCyclePath());

            // Creation state must be reset: independent bean still works, and cycleA was not cached
            assertEquals("hello", ctx.getBean(Greeter.class).greet());
            assertThrows(CircularDependencyException.class, () -> ctx.getBean("cycleA"));
        }
    }

    @Test
    @DisplayName("T08: @Init/@Destroy counts, reverse order cleanup despite exception, idempotent close")
    void t08_lifecycleOrderErrorIsolationAndIdempotentClose() {
        MiniApplicationContext ctx = new MiniApplicationContext();
        ctx.register("first", LifecycleFirst.class, ScopeType.SINGLETON);
        ctx.register("second", LifecycleSecond.class, ScopeType.SINGLETON);
        ctx.start();

        // Getting second initializes first first, then second
        ctx.getBean("second");
        assertEquals(List.of("init:first", "init:second"), LIFECYCLE_LOG);

        // close() destroys in reverse order (second then first); second throws, first STILL runs
        MiniSpringException destroyEx = assertThrows(MiniSpringException.class, ctx::close);
        assertTrue(destroyEx.getMessage().contains("simulated destroy failure in second"));
        assertEquals(List.of("init:first", "init:second", "destroy:second", "destroy:first"), LIFECYCLE_LOG);

        // Calling close() a second time is a no-op
        assertDoesNotThrow(ctx::close);
        assertEquals(List.of("init:first", "init:second", "destroy:second", "destroy:first"), LIFECYCLE_LOG);
    }
}

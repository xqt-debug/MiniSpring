package edu.whu.minispring.tests;

import edu.whu.minispring.core.annotation.Monitored;
import edu.whu.minispring.core.bean.ScopeType;
import edu.whu.minispring.core.context.MiniApplicationContext;
import edu.whu.minispring.core.exception.BeanCreationException;
import edu.whu.minispring.core.exception.BeanDefinitionException;
import edu.whu.minispring.core.exception.ContainerStateException;
import edu.whu.minispring.core.exception.NoSuchBeanDefinitionException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Supplementary exception and boundary tests covering all 5 required failure scenarios.
 */
class MiniSpringExceptionTest {

    public static class SimpleBean {
        public SimpleBean() {
        }
    }

    public static class MultiCtorBean {
        public MultiCtorBean() {
        }

        public MultiCtorBean(SimpleBean dependency) {
        }
    }

    public static class NoInterfaceMonitoredBean {
        public NoInterfaceMonitoredBean() {
        }

        @Monitored
        public void run() {
        }
    }

    @Test
    @DisplayName("E01: Duplicate bean registration throws BeanDefinitionException immediately")
    void e01_duplicateRegistration() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("dup", SimpleBean.class, ScopeType.SINGLETON);
            assertThrows(BeanDefinitionException.class,
                    () -> ctx.register("dup", SimpleBean.class, ScopeType.SINGLETON));
        }
    }

    @Test
    @DisplayName("E02: Missing bean lookup throws NoSuchBeanDefinitionException")
    void e02_missingBeanLookup() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.start();
            assertThrows(NoSuchBeanDefinitionException.class, () -> ctx.getBean("unknown"));
            assertThrows(NoSuchBeanDefinitionException.class, () -> ctx.getBean(SimpleBean.class));
        }
    }

    @Test
    @DisplayName("E03: Bean with multiple public constructors throws BeanDefinitionException")
    void e03_multiplePublicConstructors() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("simple", SimpleBean.class, ScopeType.SINGLETON);
            ctx.register("multi", MultiCtorBean.class, ScopeType.SINGLETON);
            ctx.start();

            assertThrows(BeanDefinitionException.class, () -> ctx.getBean("multi"));
        }
    }

    @Test
    @DisplayName("E04: getBean before start() or after close() throws ContainerStateException")
    void e04_containerStateGuard() {
        MiniApplicationContext ctx = new MiniApplicationContext();
        ctx.register("simple", SimpleBean.class, ScopeType.SINGLETON);

        // Before start
        assertThrows(ContainerStateException.class, () -> ctx.getBean("simple"));

        ctx.start();
        // Register after start rejected
        assertThrows(ContainerStateException.class,
                () -> ctx.register("late", SimpleBean.class, ScopeType.SINGLETON));

        ctx.close();
        // After close rejected
        assertThrows(ContainerStateException.class, () -> ctx.getBean("simple"));
        assertThrows(ContainerStateException.class, () -> ctx.getBean(SimpleBean.class));
    }

    @Test
    @DisplayName("E05: @Monitored bean implementing no interfaces fails clearly")
    void e05_monitoredWithoutInterface() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("noIface", NoInterfaceMonitoredBean.class, ScopeType.SINGLETON);
            ctx.start();

            BeanCreationException ex = assertThrows(
                    BeanCreationException.class, () -> ctx.getBean("noIface"));
            assertTrue(ex.getMessage().contains("implements no interfaces"));
        }
    }
}

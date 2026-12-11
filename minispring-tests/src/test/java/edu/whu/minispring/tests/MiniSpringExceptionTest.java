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
 * 补充异常与边界场景测试，完整覆盖任务书列出的全部 5 类失败情形（E01–E05）。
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
    @DisplayName("E01：重复注册同名 Bean 立即抛出 BeanDefinitionException")
    void e01_duplicateRegistration() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("dup", SimpleBean.class, ScopeType.SINGLETON);
            assertThrows(BeanDefinitionException.class,
                    () -> ctx.register("dup", SimpleBean.class, ScopeType.SINGLETON));
        }
    }

    @Test
    @DisplayName("E02：按名称或类型查找未注册 Bean 抛出 NoSuchBeanDefinitionException")
    void e02_missingBeanLookup() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.start();
            assertThrows(NoSuchBeanDefinitionException.class, () -> ctx.getBean("unknown"));
            assertThrows(NoSuchBeanDefinitionException.class, () -> ctx.getBean(SimpleBean.class));
        }
    }

    @Test
    @DisplayName("E03：存在多个 public 构造器时明确抛出 BeanDefinitionException")
    void e03_multiplePublicConstructors() {
        try (MiniApplicationContext ctx = new MiniApplicationContext()) {
            ctx.register("simple", SimpleBean.class, ScopeType.SINGLETON);
            ctx.register("multi", MultiCtorBean.class, ScopeType.SINGLETON);
            ctx.start();

            assertThrows(BeanDefinitionException.class, () -> ctx.getBean("multi"));
        }
    }

    @Test
    @DisplayName("E04：未启动前获取、启动后注册、关闭后获取均抛出 ContainerStateException")
    void e04_containerStateGuard() {
        MiniApplicationContext ctx = new MiniApplicationContext();
        ctx.register("simple", SimpleBean.class, ScopeType.SINGLETON);

        // 启动前禁止 getBean
        assertThrows(ContainerStateException.class, () -> ctx.getBean("simple"));

        ctx.start();
        // 启动后禁止再 register
        assertThrows(ContainerStateException.class,
                () -> ctx.register("late", SimpleBean.class, ScopeType.SINGLETON));

        ctx.close();
        // 关闭后禁止 getBean
        assertThrows(ContainerStateException.class, () -> ctx.getBean("simple"));
        assertThrows(ContainerStateException.class, () -> ctx.getBean(SimpleBean.class));
    }

    @Test
    @DisplayName("E05：未实现任何接口却标注 @Monitored 时抛出明确的 BeanCreationException")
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

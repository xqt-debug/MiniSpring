package edu.whu.minispring.core.aop;

/**
 * 内层耗时拦截器：进入时记录 timer-start，退出时通过 finally 记录耗时与 timer-end。
 */
public class TimingInterceptor implements MethodInterceptor {
    private final TraceRecorder recorder;

    public TimingInterceptor(TraceRecorder recorder) {
        this.recorder = recorder;
    }

    @Override
    public Object invoke(MethodInvocation invocation) throws Throwable {
        recorder.record("timer-start");
        long startNanos = System.nanoTime();
        try {
            return invocation.proceed();
        } finally {
            recorder.recordDuration(System.nanoTime() - startNanos);
            recorder.record("timer-end");
        }
    }
}

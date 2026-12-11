package edu.whu.minispring.core.aop;

/**
 * Inner interceptor measuring method execution time (guaranteed to finish via finally).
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
            long elapsed = System.nanoTime() - startNanos;
            recorder.recordDuration(elapsed);
            recorder.record("timer-end");
        }
    }
}

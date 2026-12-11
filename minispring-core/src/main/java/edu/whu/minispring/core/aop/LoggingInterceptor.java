package edu.whu.minispring.core.aop;

/**
 * Outer interceptor recording method entry and exit (including on exceptions via finally).
 */
public class LoggingInterceptor implements MethodInterceptor {
    private final TraceRecorder recorder;

    public LoggingInterceptor(TraceRecorder recorder) {
        this.recorder = recorder;
    }

    @Override
    public Object invoke(MethodInvocation invocation) throws Throwable {
        recorder.record("log-enter");
        try {
            return invocation.proceed();
        } finally {
            recorder.record("log-exit");
        }
    }
}

package edu.whu.minispring.core.aop;

/**
 * 外层日志拦截器：进入时记录 log-enter，退出时通过 finally 保障必然记录 log-exit。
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

package com.sportivo.shared.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Logs every uncaught exception of an asynchronous method with the thread name, the method
 * and the event it was handling. Events carry only ids and values (ADR-18), so they can be
 * written to the log without exposing personal data.
 */
public class AsyncErrorLogger implements AsyncUncaughtExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(AsyncErrorLogger.class);

    @Override
    public void handleUncaughtException(Throwable error, Method method, Object... params) {
        if (LOG.isErrorEnabled()) {
            String event = Arrays.stream(params).map(String::valueOf).collect(Collectors.joining(", "));
            LOG.error("Async failure in {}.{} on thread {} for [{}]", method.getDeclaringClass().getSimpleName(),
                    method.getName(), Thread.currentThread().getName(), event, error);
        }
    }

}

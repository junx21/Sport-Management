package com.sportivo.shared.config;

import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.AsyncConfigurer;

/**
 * Section 6.3.1: an exception thrown inside an {@code @Async} listener never reaches the
 * caller, so it is logged here with the thread and the event instead of being lost.
 * The executor is the one configured by Spring Boot ({@code spring.task.execution}).
 */
@Configuration
public class AsyncConfig implements AsyncConfigurer {

    @Override
    public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
        return new AsyncErrorLogger();
    }
}

package com.sportivo.shared;

import com.sportivo.shared.config.AsyncConfig;
import com.sportivo.shared.config.AsyncErrorLogger;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/** Section 6.3.1: failures of @Async listeners are logged, never thrown to nobody. */
class AsyncErrorLoggerTest {

    @Test
    void asyncFailuresGoToTheLogger() throws NoSuchMethodException {
        var handler = new AsyncConfig().getAsyncUncaughtExceptionHandler();
        assertThat(handler).isInstanceOf(AsyncErrorLogger.class);

        Method method = Object.class.getMethod("toString");
        assertThatCode(() -> handler.handleUncaughtException(new IllegalStateException("boom"), method, "event 42"))
                .doesNotThrowAnyException();
    }
}

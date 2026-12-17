package com.sportivo.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Duration;

import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/** Base class of the integration tests: full Spring context + PostgreSQL in a container. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, TestData.class})
public abstract class PostgresIntegrationTest {

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    @Autowired
    protected TestData data;

    @Autowired
    protected FakeMailSender mail;

    @Autowired
    private ThreadPoolTaskExecutor applicationTaskExecutor;

    /**
     * Waits for the asynchronous listeners of the previous test, so they cannot write
     * notifications into the data of this one.
     */
    @BeforeEach
    void cleanDatabase() {
        await().atMost(Duration.ofSeconds(10)).until(() -> applicationTaskExecutor.getActiveCount() == 0
                && applicationTaskExecutor.getThreadPoolExecutor().getQueue().isEmpty());
        data.reset();
        mail.reset();
    }

    protected MockHttpServletRequestBuilder getAs(long userId, String url, Object... vars) {
        return get(url, vars).header("Authorization", data.token(userId));
    }

    protected MockHttpServletRequestBuilder deleteAs(long userId, String url, Object... vars) {
        return delete(url, vars).header("Authorization", data.token(userId));
    }

    protected MockHttpServletRequestBuilder postAs(long userId, Object body, String url, Object... vars) {
        return withBody(post(url, vars), body).header("Authorization", data.token(userId));
    }

    protected MockHttpServletRequestBuilder putAs(long userId, Object body, String url, Object... vars) {
        return withBody(put(url, vars), body).header("Authorization", data.token(userId));
    }

    protected MockHttpServletRequestBuilder patchAs(long userId, Object body, String url, Object... vars) {
        return withBody(patch(url, vars), body).header("Authorization", data.token(userId));
    }

    protected MockHttpServletRequestBuilder withBody(MockHttpServletRequestBuilder req, Object body) {
        try {
            return req.contentType(MediaType.APPLICATION_JSON)
                    .content(body == null ? "{}" : json.writeValueAsString(body));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}

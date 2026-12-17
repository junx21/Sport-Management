package com.sportivo.availability.web;

import com.sportivo.availability.domain.AvailabilityChanged;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * ADR-07 (amended): Server-Sent Events for the live availability counts. Each open screen of
 * an event keeps one connection; after a commit that changes an answer, every connection of
 * that event receives a small "availability" message and the client reloads the counts
 * through the normal API, so the privacy rules (NFR-L2) stay in one place. The message
 * carries only the event id. Polling remains as a fallback.
 */
@Component
public class AvailabilityStream {

    static final String EVENT_NAME = "availability";
    private static final Logger LOG = LoggerFactory.getLogger(AvailabilityStream.class);
    /** The client opens a new connection when one ends, so this only limits idle connections. */
    private static final int TIMEOUT_MINUTES = 10;
    private static final long TIMEOUT_MS = Duration.ofMinutes(TIMEOUT_MINUTES).toMillis();

    private final Map<Long, List<SseEmitter>> byEvent = new ConcurrentHashMap<>();

    public SseEmitter open(Long eventId) {
        SseEmitter emitter = new SseEmitter(TIMEOUT_MS);
        List<SseEmitter> list = byEvent.computeIfAbsent(eventId, id -> new CopyOnWriteArrayList<>());
        list.add(emitter);
        Runnable remove = () -> list.remove(emitter);
        emitter.onCompletion(remove);
        emitter.onTimeout(remove);
        emitter.onError(e -> remove.run());
        send(emitter, SseEmitter.event().name("ready").data(eventId));
        return emitter;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(AvailabilityChanged event) {
        List<SseEmitter> list = byEvent.getOrDefault(event.eventId(), List.of());
        list.forEach(e -> send(e, SseEmitter.event().name(EVENT_NAME)
                .data(Map.of("eventId", event.eventId()), MediaType.APPLICATION_JSON)));
    }

    /** Keeps the connections open through proxies that close idle streams (Render, Vercel). */
    @Scheduled(fixedRateString = "${sportivo.sse.heartbeat-ms:25000}")
    public void heartbeat() {
        byEvent.values().forEach(list -> list.forEach(e -> send(e, SseEmitter.event().comment("ping"))));
    }

    int connections(Long eventId) {
        return byEvent.getOrDefault(eventId, List.of()).size();
    }

    private void send(SseEmitter emitter, SseEmitter.SseEventBuilder message) {
        try {
            emitter.send(message);
        } catch (IOException | IllegalStateException e) {
            // the browser closed the screen: forget the connection
            if (LOG.isDebugEnabled()) {
                LOG.debug("SSE connection closed: {}", e.getMessage());
            }
            emitter.completeWithError(e);
        }
    }
}

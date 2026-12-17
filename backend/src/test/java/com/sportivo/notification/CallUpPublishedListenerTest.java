package com.sportivo.notification;

import com.sportivo.calendar.application.EventService;
import com.sportivo.calendar.application.EventView;
import com.sportivo.calendar.domain.EventStatus;
import com.sportivo.calendar.domain.EventType;
import com.sportivo.calendar.domain.HomeAway;
import com.sportivo.callup.domain.CallUpPublished;
import com.sportivo.notification.application.NotificationService;
import com.sportivo.notification.domain.NotificationTemplate;
import com.sportivo.notification.listener.CallUpPublishedListener;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Section 4.2.1: the listener is tested on its own with a mock of NotificationService,
 * without Spring, a database or a mail server.
 */
class CallUpPublishedListenerTest {

    private static final Instant KICK_OFF = Instant.parse("2026-10-04T09:00:00Z");

    @Test
    void notifiesTheAffectedPlayersWithALinkToTheMatch() {
        NotificationService notifications = mock(NotificationService.class);
        EventService events = mock(EventService.class);
        when(events.summary(42L)).thenReturn(new EventView(42L, 1L, "Infantil A", EventType.MATCH, KICK_OFF,
                KICK_OFF.plusSeconds(7200), "Campo 2", KICK_OFF.minusSeconds(86_400), EventStatus.SCHEDULED,
                "CD Norte", HomeAway.HOME, null, null));

        new CallUpPublishedListener(notifications, events)
                .on(new CallUpPublished(5L, 42L, Set.of(7L, 9L), Instant.now()));

        verify(notifications).notifyPlayersAndGuardians(eq(Set.of(7L, 9L)),
                eq(NotificationTemplate.CALL_UP_PUBLISHED), any(Map.class), eq("/events/42"));
    }
}

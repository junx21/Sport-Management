package com.sportivo.notification.listener;

import com.sportivo.calendar.application.EventService;
import com.sportivo.callup.domain.CallUpPublished;
import com.sportivo.callup.domain.LineUpPublished;
import com.sportivo.notification.application.EventData;
import com.sportivo.notification.application.NotificationService;
import com.sportivo.notification.domain.NotificationTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Observer of the call-up module (Section 4.2.1). AFTER_COMMIT: nobody is notified of a
 * call-up that was not saved. @Async: the coach gets the response immediately.
 */
@Component
public class CallUpPublishedListener {

    private final NotificationService notifications;
    private final EventService events;

    public CallUpPublishedListener(NotificationService notifications, EventService events) {
        this.notifications = notifications;
        this.events = events;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(CallUpPublished event) {
        notifications.notifyPlayersAndGuardians(event.affectedPlayerIds(), NotificationTemplate.CALL_UP_PUBLISHED,
                EventData.of(events.summary(event.eventId())), EventData.path(event.eventId()));
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(LineUpPublished event) {
        notifications.notifyPlayersAndGuardians(event.playerIds(), NotificationTemplate.LINE_UP_PUBLISHED,
                EventData.of(events.summary(event.eventId())), EventData.path(event.eventId()));
    }
}

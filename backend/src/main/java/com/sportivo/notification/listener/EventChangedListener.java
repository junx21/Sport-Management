package com.sportivo.notification.listener;

import com.sportivo.calendar.application.EventService;
import com.sportivo.calendar.domain.EventCancelled;
import com.sportivo.calendar.domain.EventChanged;
import com.sportivo.calendar.domain.EventCreated;
import com.sportivo.club.application.SquadService;
import com.sportivo.notification.application.EventData;
import com.sportivo.notification.application.NotificationService;
import com.sportivo.notification.domain.NotificationTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** UC-05: the squad is notified of new, changed (including everyone called up) and cancelled events. */
@Component
public class EventChangedListener {

    private final NotificationService notifications;
    private final EventService events;
    private final SquadService squad;

    public EventChangedListener(NotificationService notifications, EventService events, SquadService squad) {
        this.notifications = notifications;
        this.events = events;
        this.squad = squad;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(EventCreated event) {
        if (event.notifySquad()) {
            notifySquad(event.eventId(), event.teamId(), NotificationTemplate.EVENT_CREATED);
        }
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(EventChanged event) {
        notifySquad(event.eventId(), event.teamId(), NotificationTemplate.EVENT_CHANGED);
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(EventCancelled event) {
        notifySquad(event.eventId(), event.teamId(), NotificationTemplate.EVENT_CANCELLED);
    }

    private void notifySquad(Long eventId, Long teamId, NotificationTemplate template) {
        notifications.notifyPlayersAndGuardians(squad.playerIdsOfTeam(teamId), template,
                EventData.of(events.summary(eventId)), EventData.path(eventId));
    }
}

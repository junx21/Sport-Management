package com.sportivo.notification.listener;

import com.sportivo.calendar.application.EventService;
import com.sportivo.club.application.SquadService;
import com.sportivo.notification.application.EventData;
import com.sportivo.notification.application.NotificationService;
import com.sportivo.notification.domain.NotificationTemplate;
import com.sportivo.notification.domain.ReminderDue;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;
import java.util.Map;

/** UC-14: the reminder goes to the player or to the parents. */
@Component
public class ReminderDueListener {

    private final NotificationService notifications;
    private final EventService events;
    private final SquadService squad;

    public ReminderDueListener(NotificationService notifications, EventService events, SquadService squad) {
        this.notifications = notifications;
        this.events = events;
        this.squad = squad;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ReminderDue event) {
        Map<String, Object> data = EventData.of(events.summary(event.eventId()));
        data.put("player", squad.playerNames(List.of(event.playerId())).get(event.playerId()));
        notifications.notifyPlayersAndGuardians(List.of(event.playerId()), NotificationTemplate.AVAILABILITY_REMINDER,
                data, EventData.path(event.eventId()));
    }
}

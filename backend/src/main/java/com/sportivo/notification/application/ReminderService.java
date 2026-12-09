package com.sportivo.notification.application;

import com.sportivo.availability.application.AvailabilityService;
import com.sportivo.calendar.application.EventService;
import com.sportivo.calendar.application.EventView;
import com.sportivo.notification.domain.ReminderDue;
import com.sportivo.notification.domain.ReminderLog;
import com.sportivo.notification.persistence.ReminderLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

/** UC-14 Send availability reminders (sequence diagram 3.2.5). */
@Service
public class ReminderService {

    static final Duration WINDOW = Duration.ofHours(24);
    private static final Logger log = LoggerFactory.getLogger(ReminderService.class);

    private final EventService events;
    private final AvailabilityService availability;
    private final ReminderLogRepository reminderLog;
    private final ApplicationEventPublisher publisher;
    private final Clock clock;

    public ReminderService(EventService events, AvailabilityService availability, ReminderLogRepository reminderLog,
                           ApplicationEventPublisher publisher, Clock clock) {
        this.events = events;
        this.availability = availability;
        this.reminderLog = reminderLog;
        this.publisher = publisher;
        this.clock = clock;
    }

    /**
     * Events whose deadline is in the next 24 h; for each player without an answer and
     * without a previous reminder, records the reminder and publishes ReminderDue.
     * Returns the number of reminders.
     */
    @Transactional
    public int sendDueReminders() {
        Instant now = clock.instant();
        int count = 0;
        for (EventView event : events.eventsWithDeadlineBetween(now, now.plus(WINDOW))) {
            Set<Long> pending = new HashSet<>(availability.playersWithoutAnswer(event.id(), event.teamId()));
            pending.removeAll(reminderLog.playersReminded(event.id()));
            for (Long playerId : pending) {
                reminderLog.save(new ReminderLog(event.id(), playerId, now));
                publisher.publishEvent(new ReminderDue(event.id(), playerId, now));
                count++;
            }
        }
        if (count > 0) {
            log.info("Queued {} availability reminders", count);
        }
        return count;
    }
}

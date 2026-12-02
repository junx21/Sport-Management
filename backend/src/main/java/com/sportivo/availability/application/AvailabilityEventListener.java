package com.sportivo.availability.application;

import com.sportivo.calendar.domain.EventChanged;
import com.sportivo.calendar.domain.EventCreated;
import com.sportivo.club.domain.PlayerErased;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Reacts to events of other modules synchronously, inside the transaction that
 * published them, so that the event and its absence rows are saved together
 * (unlike notifications, which are asynchronous and run after the commit).
 */
@Component
public class AvailabilityEventListener {

    private final AbsenceService absences;

    public AvailabilityEventListener(AbsenceService absences) {
        this.absences = absences;
    }

    @EventListener
    public void on(EventCreated event) {
        absences.applyAbsencesToEvent(event.eventId());
    }

    @EventListener
    public void on(EventChanged event) {
        absences.applyAbsencesToEvent(event.eventId());
    }

    @EventListener
    public void on(PlayerErased event) {
        absences.forgetNotesOfPlayer(event.playerId());
    }
}

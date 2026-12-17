package com.sportivo.calendar.application;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.sportivo.calendar.domain.Event;
import com.sportivo.calendar.domain.EventStatus;
import com.sportivo.calendar.domain.EventType;
import com.sportivo.calendar.domain.HomeAway;
import com.sportivo.shared.domain.BusinessRuleException;
import com.sportivo.shared.domain.ConflictException;

import java.time.Instant;

/** Read model of an event, also used by other modules. */
public record EventView(Long id, Long teamId, String teamName, EventType type, Instant startsAt, Instant endsAt,
                        String venue, Instant availabilityDeadline, EventStatus status, String opponent,
                        HomeAway homeAway, Integer goalsFor, Integer goalsAgainst) {

    public static EventView of(Event e, String teamName) {
        return new EventView(e.getId(), e.getTeamId(), teamName, e.getType(), e.getStartsAt(), e.getEndsAt(),
                e.getVenue(), e.getAvailabilityDeadline(), e.getStatus(), e.getOpponent(), e.getHomeAway(),
                e.getGoalsFor(), e.getGoalsAgainst());
    }

    /**
     * UC-08: answers are accepted only for scheduled events and until the deadline;
     * after the deadline only the staff can change a status (W2, Section 5.3.4).
     */
    public void requireOpenForAnswers(boolean staff, Instant now) {
        if (isCancelled()) {
            throw new ConflictException("EVENT_CANCELLED", "The event is cancelled.");
        }
        if (!staff && !now.isBefore(availabilityDeadline)) {
            throw new BusinessRuleException("DEADLINE_PASSED",
                    "The deadline has passed. Only the coach can change the status now.");
        }
    }

    @JsonIgnore
    public boolean isCancelled() {
        return status == EventStatus.CANCELLED;
    }

    @JsonIgnore
    public boolean isMatch() {
        return type == EventType.MATCH;
    }
}

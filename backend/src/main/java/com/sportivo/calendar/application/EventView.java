package com.sportivo.calendar.application;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.sportivo.calendar.domain.Event;
import com.sportivo.calendar.domain.EventStatus;
import com.sportivo.calendar.domain.EventType;
import com.sportivo.calendar.domain.HomeAway;

import java.time.Instant;

/** Read model of an event, also used by other modules. */
public record EventView(Long id, Long teamId, String teamName, EventType type, Instant startsAt, Instant endsAt,
                        String venue, Instant availabilityDeadline, EventStatus status, String opponent,
                        HomeAway homeAway) {

    public static EventView of(Event e, String teamName) {
        return new EventView(e.getId(), e.getTeamId(), teamName, e.getType(), e.getStartsAt(), e.getEndsAt(),
                e.getVenue(), e.getAvailabilityDeadline(), e.getStatus(), e.getOpponent(), e.getHomeAway());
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

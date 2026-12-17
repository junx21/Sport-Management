package com.sportivo.calendar.application;

import com.sportivo.calendar.domain.EventType;
import com.sportivo.calendar.domain.HomeAway;

import java.time.Instant;

/**
 * Data of a new or edited event. {@code availabilityDeadline} may be null (48 h before).
 * {@code repeatWeeks} creates a weekly recurrence for trainings (UC-05).
 */
public record EventCommand(EventType type, Instant startsAt, Instant endsAt, String venue,
                           Instant availabilityDeadline, String opponent, HomeAway homeAway, Integer repeatWeeks) {
}

package com.sportivo.calendar.domain;

import com.sportivo.shared.domain.DomainEvent;

import java.time.Instant;

/** Date, time or venue of an event have changed (UC-05). */
public record EventChanged(Long eventId, Long teamId, Instant occurredAt) implements DomainEvent {
}

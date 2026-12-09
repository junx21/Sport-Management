package com.sportivo.calendar.domain;

import com.sportivo.shared.domain.DomainEvent;

import java.time.Instant;

public record EventCancelled(Long eventId, Long teamId, Instant occurredAt) implements DomainEvent {
}

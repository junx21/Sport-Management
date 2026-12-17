package com.sportivo.calendar.domain;

import com.sportivo.shared.domain.DomainEvent;

import java.time.Instant;

public record EventCreated(Long eventId, Long teamId, boolean notifySquad, Instant occurredAt) implements DomainEvent {
}

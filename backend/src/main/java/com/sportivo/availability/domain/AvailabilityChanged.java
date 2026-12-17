package com.sportivo.availability.domain;

import com.sportivo.shared.domain.DomainEvent;

import java.time.Instant;

/** An answer of the event changed (UC-08, UC-09). Only the id: clients reload the counts (ADR-07, ADR-18). */
public record AvailabilityChanged(Long eventId, Instant occurredAt) implements DomainEvent {
}

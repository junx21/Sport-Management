package com.sportivo.club.domain;

import com.sportivo.shared.domain.DomainEvent;

import java.time.Instant;

/** Personal data of a player has been anonymised (NFR-L1). */
public record PlayerErased(Long playerId, Instant occurredAt) implements DomainEvent {
}

package com.sportivo.security.domain;

import com.sportivo.shared.domain.DomainEvent;

import java.time.Instant;

/** Published when a user exercises the right to erasure (NFR-L1). */
public record UserErased(Long userId, Instant occurredAt) implements DomainEvent {
}

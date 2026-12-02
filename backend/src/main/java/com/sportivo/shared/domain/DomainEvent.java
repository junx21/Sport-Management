package com.sportivo.shared.domain;

import java.time.Instant;

/** Base type of every domain event published between modules (Observer, Section 4.2.1). */
public interface DomainEvent {
    Instant occurredAt();
}

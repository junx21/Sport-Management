package com.sportivo.callup.domain;

import com.sportivo.shared.domain.DomainEvent;

import java.time.Instant;
import java.util.Set;

/** Published by CallUpService; the notification module listens to it (Observer, Section 4.2.1). */
public record CallUpPublished(Long callUpId, Long eventId, Set<Long> affectedPlayerIds, Instant occurredAt)
        implements DomainEvent {
}

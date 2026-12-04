package com.sportivo.callup.domain;

import com.sportivo.shared.domain.DomainEvent;

import java.time.Instant;
import java.util.Set;

public record LineUpPublished(Long callUpId, Long eventId, Set<Long> playerIds, Instant occurredAt)
        implements DomainEvent {
}

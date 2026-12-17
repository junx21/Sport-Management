package com.sportivo.club.domain;

import com.sportivo.shared.domain.DomainEvent;

import java.time.Instant;

/** A parent asked to be linked to a player; the coaches of the team must approve it (UC-04). */
public record ParentLinkRequested(Long teamId, Long parentUserId, Long playerId, Instant occurredAt)
        implements DomainEvent {
}

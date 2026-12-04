package com.sportivo.notification.domain;

import com.sportivo.shared.domain.DomainEvent;

import java.time.Instant;

/** Published by ReminderService for each pending player (sequence diagram 3.2.5). */
public record ReminderDue(Long eventId, Long playerId, Instant occurredAt) implements DomainEvent {
}

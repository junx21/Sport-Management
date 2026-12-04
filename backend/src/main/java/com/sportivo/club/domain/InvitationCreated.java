package com.sportivo.club.domain;

import com.sportivo.shared.domain.DomainEvent;

import java.time.Instant;

/**
 * The raw token travels only in memory to the notification module, which sends the
 * e-mail with the link. It is never stored.
 */
public record InvitationCreated(Long invitationId, Long teamId, String teamName, String email,
                                InvitationRole role, String rawToken, Instant occurredAt) implements DomainEvent {
}

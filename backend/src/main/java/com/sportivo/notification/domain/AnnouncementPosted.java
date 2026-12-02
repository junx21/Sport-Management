package com.sportivo.notification.domain;

import com.sportivo.shared.domain.DomainEvent;

import java.time.Instant;

public record AnnouncementPosted(Long announcementId, Long teamId, Instant occurredAt) implements DomainEvent {
}

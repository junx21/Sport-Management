package com.sportivo.notification.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;

/** UC-14: the primary key guarantees at most one reminder per player and event. */
@Entity
@Table(name = "reminder_log")
public class ReminderLog {

    @EmbeddedId
    private Id id;

    @Column(name = "sent_at", nullable = false)
    private Instant sentAt;

    protected ReminderLog() {
    }

    public ReminderLog(Long eventId, Long playerId, Instant sentAt) {
        this.id = new Id(eventId, playerId);
        this.sentAt = sentAt;
    }

    public Long getEventId() { return id.eventId(); }
    public Long getPlayerId() { return id.playerId(); }

    @Embeddable
    public record Id(@Column(name = "event_id") Long eventId, @Column(name = "player_id") Long playerId)
            implements Serializable {
    }
}

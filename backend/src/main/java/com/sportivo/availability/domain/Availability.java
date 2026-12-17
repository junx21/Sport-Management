package com.sportivo.availability.domain;

import com.sportivo.shared.domain.FieldLimits;
import com.sportivo.shared.domain.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;

/**
 * Answer of one player for one event (UC-08). "No response" is not stored: it is a
 * player of the team without a row (Section 4.3.2).
 */
@Entity
@Table(name = "availability")
public class Availability {

    /** UC-08: same value as VARCHAR(500) and the @Size of the DTO (W4). */
    public static final int MAX_NOTE_LENGTH = FieldLimits.NOTE;

    @EmbeddedId
    private Id id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = FieldLimits.ENUM)
    private AvailabilityStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "reason_category", length = FieldLimits.ENUM)
    private ReasonCategory reasonCategory;

    @Column(name = "reason_note", length = MAX_NOTE_LENGTH)
    private String reasonNote;

    @Column(name = "absence_id")
    private Long absenceId;

    @Column(name = "answered_by", nullable = false)
    private Long answeredBy;

    @Column(name = "answered_at", nullable = false)
    private Instant answeredAt;

    protected Availability() {
    }

    public Availability(Long eventId, Long playerId) {
        this.id = new Id(eventId, playerId);
    }

    /** UC-08: a reason is mandatory for "not available". */
    public void answer(AvailabilityStatus status, ReasonCategory reason, String note, Long answeredBy, Instant now) {
        if (status == AvailabilityStatus.NOT_AVAILABLE && reason == null) {
            throw new BusinessRuleException("REASON_REQUIRED", "A reason is mandatory for 'not available'.");
        }
        this.status = status;
        this.reasonCategory = reason;
        this.reasonNote = Absence.normaliseNote(note);
        this.answeredBy = answeredBy;
        this.answeredAt = now;
        this.absenceId = null;
    }

    /** UC-09: an absence marks the event as "not available" and overrides earlier answers. */
    public void markByAbsence(Absence absence, Instant now) {
        answer(AvailabilityStatus.NOT_AVAILABLE, absence.getCategory().toReason(), absence.getNote(),
                absence.getCreatedBy(), now);
        this.absenceId = absence.getId();
    }

    public void clearNote() {
        this.reasonNote = null;
    }

    public Long getEventId() { return id.eventId(); }
    public Long getPlayerId() { return id.playerId(); }
    public AvailabilityStatus getStatus() { return status; }
    public ReasonCategory getReasonCategory() { return reasonCategory; }
    public String getReasonNote() { return reasonNote; }
    public Long getAbsenceId() { return absenceId; }
    public Long getAnsweredBy() { return answeredBy; }
    public Instant getAnsweredAt() { return answeredAt; }

    @Embeddable
    public record Id(@Column(name = "event_id") Long eventId, @Column(name = "player_id") Long playerId)
            implements Serializable {
    }
}

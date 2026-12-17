package com.sportivo.availability.domain;

import com.sportivo.shared.domain.FieldLimits;
import com.sportivo.shared.domain.BaseEntity;
import com.sportivo.shared.domain.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** UC-09 Register a date-range absence. */
@Entity
@Table(name = "absence")
public class Absence extends BaseEntity {

    public static final int MAX_DAYS = 180;

    @Column(name = "player_id", nullable = false)
    private Long playerId;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = FieldLimits.ENUM)
    private AbsenceCategory category;

    @Column(length = Availability.MAX_NOTE_LENGTH)
    private String note;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    protected Absence() {
    }

    public Absence(Long playerId, LocalDate startDate, LocalDate endDate, AbsenceCategory category, String note,
                   Long createdBy) {
        checkRange(startDate, endDate);
        this.playerId = playerId;
        this.startDate = startDate;
        this.endDate = endDate;
        this.category = category;
        this.note = normaliseNote(note);
        this.createdBy = createdBy;
    }

    /** UC-09: end on or after the start, and at most 180 days. */
    static void checkRange(LocalDate startDate, LocalDate endDate) {
        if (endDate.isBefore(startDate)) {
            throw new BusinessRuleException("INVALID_RANGE", "The end date must be on or after the start date.");
        }
        if (ChronoUnit.DAYS.between(startDate, endDate) > MAX_DAYS) {
            throw new BusinessRuleException("RANGE_TOO_LONG", "An absence can last at most " + MAX_DAYS + " days.");
        }
    }

    /** Trims the note; an empty note is stored as NULL. Rejects notes longer than the column. */
    static String normaliseNote(String note) {
        if (note == null || note.isBlank()) {
            return null;
        }
        if (note.length() > Availability.MAX_NOTE_LENGTH) {
            throw new BusinessRuleException("NOTE_TOO_LONG",
                    "The note can have at most " + Availability.MAX_NOTE_LENGTH + " characters.");
        }
        return note.trim();
    }

    /** Corrects the dates, the type or the note of the absence; the same rules as a new one. */
    public void change(LocalDate startDate, LocalDate endDate, AbsenceCategory category, String note) {
        checkRange(startDate, endDate);
        this.startDate = startDate;
        this.endDate = endDate;
        this.category = category;
        this.note = normaliseNote(note);
    }

    public boolean covers(LocalDate day) {
        return !day.isBefore(startDate) && !day.isAfter(endDate);
    }

    public void clearNote() {
        this.note = null;
    }

    public Long getPlayerId() { return playerId; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public AbsenceCategory getCategory() { return category; }
    public String getNote() { return note; }
    public Long getCreatedBy() { return createdBy; }
}

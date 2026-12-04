package com.sportivo.availability.domain;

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
    @Column(nullable = false, length = 20)
    private AbsenceCategory category;

    @Column(length = 500)
    private String note;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    protected Absence() {
    }

    public Absence(Long playerId, LocalDate startDate, LocalDate endDate, AbsenceCategory category, String note,
                   Long createdBy) {
        if (endDate.isBefore(startDate)) {
            throw new BusinessRuleException("INVALID_RANGE", "The end date must be on or after the start date.");
        }
        if (ChronoUnit.DAYS.between(startDate, endDate) > MAX_DAYS) {
            throw new BusinessRuleException("RANGE_TOO_LONG", "An absence can last at most 180 days.");
        }
        if (note != null && note.length() > 500) {
            throw new BusinessRuleException("NOTE_TOO_LONG", "The note can have at most 500 characters.");
        }
        this.playerId = playerId;
        this.startDate = startDate;
        this.endDate = endDate;
        this.category = category;
        this.note = note == null || note.isBlank() ? null : note.trim();
        this.createdBy = createdBy;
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

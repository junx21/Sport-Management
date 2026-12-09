package com.sportivo.club.domain;

import com.sportivo.shared.domain.FieldLimits;
import com.sportivo.shared.domain.BaseEntity;
import com.sportivo.shared.domain.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "season")
public class Season extends BaseEntity {

    @Column(nullable = false, length = FieldLimits.SEASON_LABEL)
    private String label;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    protected Season() {
    }

    public Season(String label, LocalDate startDate, LocalDate endDate) {
        if (!endDate.isAfter(startDate)) {
            throw new BusinessRuleException("INVALID_SEASON", "The season must end after it starts.");
        }
        this.label = label.trim();
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public boolean contains(LocalDate date) {
        return !date.isBefore(startDate) && !date.isAfter(endDate);
    }

    public String getLabel() { return label; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
}

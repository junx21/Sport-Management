package com.sportivo.availability.web.dto;

import com.sportivo.availability.domain.AbsenceCategory;
import com.sportivo.availability.domain.AvailabilityStatus;
import com.sportivo.availability.domain.ReasonCategory;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public final class AvailabilityDtos {

    private AvailabilityDtos() {
    }

    public record AnswerRequest(@NotNull AvailabilityStatus status, ReasonCategory reasonCategory,
                                @Size(max = 500) String reasonNote) {
    }

    public record AbsenceRequest(@NotNull LocalDate startDate, @NotNull LocalDate endDate,
                                 @NotNull AbsenceCategory category, @Size(max = 500) String note) {
    }
}

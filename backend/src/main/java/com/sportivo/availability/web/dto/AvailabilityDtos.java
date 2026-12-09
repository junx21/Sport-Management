package com.sportivo.availability.web.dto;

import com.sportivo.shared.domain.FieldLimits;
import com.sportivo.availability.domain.AbsenceCategory;
import com.sportivo.availability.domain.Availability;
import com.sportivo.availability.domain.AvailabilityStatus;
import com.sportivo.availability.domain.ReasonCategory;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public interface AvailabilityDtos {


    record AnswerRequest(@NotNull AvailabilityStatus status, ReasonCategory reasonCategory,
                                @Size(max = Availability.MAX_NOTE_LENGTH) String reasonNote) {
    }

    record AbsenceRequest(@NotNull LocalDate startDate, @NotNull LocalDate endDate,
                                 @NotNull AbsenceCategory category,
                                 @Size(max = Availability.MAX_NOTE_LENGTH) String note) {
    }
}

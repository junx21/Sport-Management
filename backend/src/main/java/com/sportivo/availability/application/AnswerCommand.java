package com.sportivo.availability.application;

import com.sportivo.availability.domain.AvailabilityStatus;
import com.sportivo.availability.domain.ReasonCategory;

/**
 * Answer of a player for one event (UC-08). Grouping the three values keeps
 * {@link AvailabilityService#answer} short and readable (Section 5.3).
 */
public record AnswerCommand(AvailabilityStatus status, ReasonCategory reasonCategory, String reasonNote) {

    public static AnswerCommand available() {
        return new AnswerCommand(AvailabilityStatus.AVAILABLE, null, null);
    }

    public static AnswerCommand doubtful(String note) {
        return new AnswerCommand(AvailabilityStatus.DOUBTFUL, null, note);
    }

    public static AnswerCommand notAvailable(ReasonCategory reason, String note) {
        return new AnswerCommand(AvailabilityStatus.NOT_AVAILABLE, reason, note);
    }
}

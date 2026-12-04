package com.sportivo.availability.domain;

/** Category of a date-range absence and the reason it becomes (Section 4.3.2). */
public enum AbsenceCategory {
    INJURY(ReasonCategory.MEDICAL),
    ILLNESS(ReasonCategory.MEDICAL),
    HOLIDAY(ReasonCategory.HOLIDAY),
    SCHOOL_TRIP(ReasonCategory.STUDIES),
    OTHER(ReasonCategory.PERSONAL);

    private final ReasonCategory reason;

    AbsenceCategory(ReasonCategory reason) {
        this.reason = reason;
    }

    public ReasonCategory toReason() {
        return reason;
    }
}

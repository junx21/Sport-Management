package com.sportivo.availability.application;

import com.sportivo.availability.domain.AbsenceCategory;
import com.sportivo.availability.domain.ReasonCategory;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public interface AvailabilityViews {


    /** Status as shown to the users, including the derived "no response". */
    enum SquadStatus { AVAILABLE, NOT_AVAILABLE, DOUBTFUL, NO_RESPONSE }

    record PlayerAnswer(Long eventId, Long playerId, String playerName, Short shirtNumber,
                               String preferredPosition, SquadStatus status, ReasonCategory reasonCategory,
                               String reasonNote, Instant answeredAt, boolean fromAbsence) {
    }

    record Counts(int available, int doubtful, int notAvailable, int noResponse) {
    }

    /** Live count for the coach (G3, ADR-07: refreshed by polling). */
    record EventAvailability(Long eventId, Instant deadline, boolean open, boolean fullList, Counts counts,
                                    List<PlayerAnswer> players) {
    }

    record AbsenceView(Long id, Long playerId, String playerName, LocalDate startDate, LocalDate endDate,
                              AbsenceCategory category, String note) {
    }
}

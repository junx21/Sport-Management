package com.sportivo.callup.application;

import com.sportivo.availability.application.AvailabilityViews.SquadStatus;
import com.sportivo.callup.domain.CallUpStatus;
import com.sportivo.callup.domain.SlotRole;
import com.sportivo.club.domain.Position;

import java.time.Instant;
import java.util.List;

public final class CallUpViews {

    private CallUpViews() {
    }

    /** One player of the squad as the coach sees it while building the call-up (UC-10). */
    public record BoardPlayer(Long playerId, String name, Short shirtNumber, Position preferredPosition,
                              SquadStatus availability, boolean selected, boolean overrideConfirmed,
                              SlotRole lineUpRole, Position lineUpPosition) {
    }

    public record CallUpBoard(Long eventId, Long callUpId, CallUpStatus status, String meetingPoint,
                              Instant meetingTime, Instant kickOff, String formation, Instant publishedAt,
                              Integer version, int selectedCount, List<BoardPlayer> players) {
    }

    /** UC-12: what a player or parent sees. */
    public record MyCallUpEntry(Long playerId, String name, boolean calledUp, SlotRole role, Position position) {
    }

    public record MyCallUp(Long eventId, boolean published, CallUpStatus status, String meetingPoint,
                           Instant meetingTime, String formation, List<MyCallUpEntry> players) {
    }
}

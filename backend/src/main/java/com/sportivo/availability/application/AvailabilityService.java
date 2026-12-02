package com.sportivo.availability.application;

import com.sportivo.availability.application.AvailabilityViews.Counts;
import com.sportivo.availability.application.AvailabilityViews.EventAvailability;
import com.sportivo.availability.application.AvailabilityViews.PlayerAnswer;
import com.sportivo.availability.application.AvailabilityViews.SquadStatus;
import com.sportivo.availability.domain.Availability;
import com.sportivo.availability.domain.AvailabilityStatus;
import com.sportivo.availability.domain.ReasonCategory;
import com.sportivo.availability.persistence.AvailabilityRepository;
import com.sportivo.calendar.application.EventService;
import com.sportivo.calendar.application.EventView;
import com.sportivo.club.application.ClubViews.SquadMember;
import com.sportivo.club.application.SquadService;
import com.sportivo.security.application.AuthorizationService;
import com.sportivo.security.application.CurrentUser;
import com.sportivo.shared.domain.BusinessRuleException;
import com.sportivo.shared.domain.ConflictException;
import com.sportivo.shared.domain.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** UC-08 Answer availability for an event. */
@Service
public class AvailabilityService {

    private final AvailabilityRepository availability;
    private final EventService events;
    private final SquadService squad;
    private final AuthorizationService authz;
    private final CurrentUser currentUser;
    private final Clock clock;

    public AvailabilityService(AvailabilityRepository availability, EventService events, SquadService squad,
                               AuthorizationService authz, CurrentUser currentUser, Clock clock) {
        this.availability = availability;
        this.events = events;
        this.squad = squad;
        this.authz = authz;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    /**
     * Rules: answers only until the deadline (afterwards only the coach can change a
     * status); a parent only for linked children; a reason for "not available".
     */
    @Transactional
    public PlayerAnswer answer(Long eventId, Long playerId, AvailabilityStatus status, ReasonCategory reason,
                               String note) {
        EventView event = events.summary(eventId);
        boolean staff = authz.isStaffOfTeam(event.teamId());
        if (!staff) {
            authz.requireCanActForPlayer(playerId);
        }
        if (!squad.playerIdsOfTeam(event.teamId()).contains(playerId)) {
            throw new NotFoundException("Player of the team", playerId);
        }
        if (event.isCancelled()) {
            throw new ConflictException("EVENT_CANCELLED", "The event is cancelled.");
        }
        Instant now = clock.instant();
        if (!staff && !now.isBefore(event.availabilityDeadline())) {
            throw new BusinessRuleException("DEADLINE_PASSED",
                    "The deadline has passed. Only the coach can change the status now.");
        }
        Availability row = availability.findById(new Availability.Id(eventId, playerId))
                .orElseGet(() -> new Availability(eventId, playerId));
        row.answer(status, reason, note, currentUser.id(), now);
        availability.save(row);
        String name = squad.playerNames(List.of(playerId)).get(playerId);
        return toAnswer(row, name, null, null);
    }

    /**
     * Staff see every player of the squad with the counts; members see the counts and
     * only the players they can act for. Medical reasons are filtered (NFR-L2).
     */
    @Transactional(readOnly = true)
    public EventAvailability forEvent(Long eventId) {
        Long teamId = authz.requireMemberOfEvent(eventId);
        EventView event = events.summary(eventId);
        boolean staff = authz.isStaffOfTeam(teamId);
        List<SquadMember> members = squad.squad(teamId);
        Map<Long, Availability> answers = availability.findByEventId(eventId).stream()
                .collect(Collectors.toMap(Availability::getPlayerId, Function.identity()));
        Set<Long> visible = staff ? null : squad.playerIdsActableBy(currentUser.id());

        int available = 0, doubtful = 0, notAvailable = 0, noResponse = 0;
        List<PlayerAnswer> rows = new ArrayList<>();
        for (SquadMember m : members) {
            Availability a = answers.get(m.playerId());
            SquadStatus s = a == null ? SquadStatus.NO_RESPONSE : SquadStatus.valueOf(a.getStatus().name());
            switch (s) {
                case AVAILABLE -> available++;
                case DOUBTFUL -> doubtful++;
                case NOT_AVAILABLE -> notAvailable++;
                case NO_RESPONSE -> noResponse++;
            }
            if (visible == null || visible.contains(m.playerId())) {
                rows.add(a == null
                        ? new PlayerAnswer(eventId, m.playerId(), m.fullName(), m.shirtNumber(), position(m),
                        SquadStatus.NO_RESPONSE, null, null, null, false)
                        : toAnswer(a, m.fullName(), m.shirtNumber(), position(m)));
            }
        }
        boolean open = !event.isCancelled() && clock.instant().isBefore(event.availabilityDeadline());
        return new EventAvailability(eventId, event.availabilityDeadline(), open, staff,
                new Counts(available, doubtful, notAvailable, noResponse), rows);
    }

    /** Answers of the players the user can act for, for the events of the calendar. */
    @Transactional(readOnly = true)
    public List<PlayerAnswer> mine(Instant from, Instant to) {
        Set<Long> players = squad.playerIdsActableBy(currentUser.id());
        if (players.isEmpty()) return List.of();
        Map<Long, String> names = squad.playerNames(players);
        List<PlayerAnswer> result = new ArrayList<>();
        for (Long playerId : players) {
            List<EventView> playerEvents = events.scheduledEvents(squad.teamIdsOfPlayer(playerId), from, to);
            if (playerEvents.isEmpty()) continue;
            Map<Long, Availability> answers = availability
                    .findByEventsAndPlayers(playerEvents.stream().map(EventView::id).toList(), List.of(playerId))
                    .stream().collect(Collectors.toMap(Availability::getEventId, Function.identity()));
            for (EventView e : playerEvents) {
                Availability a = answers.get(e.id());
                result.add(a == null
                        ? new PlayerAnswer(e.id(), playerId, names.get(playerId), null, null,
                        SquadStatus.NO_RESPONSE, null, null, null, false)
                        : toAnswer(a, names.get(playerId), null, null));
            }
        }
        return result;
    }

    // ------------------------------------------------------------ API for other modules

    /** Used by CallUpService (it never reads the availability table directly, Section 4.1.3). */
    @Transactional(readOnly = true)
    public Map<Long, SquadStatus> statusByPlayer(Long eventId, Set<Long> playerIds) {
        Map<Long, SquadStatus> result = new HashMap<>();
        playerIds.forEach(id -> result.put(id, SquadStatus.NO_RESPONSE));
        availability.findByEventId(eventId).stream()
                .filter(a -> playerIds.contains(a.getPlayerId()))
                .forEach(a -> result.put(a.getPlayerId(), SquadStatus.valueOf(a.getStatus().name())));
        return result;
    }

    /** UC-14: players of the team without an answer. */
    @Transactional(readOnly = true)
    public Set<Long> playersWithoutAnswer(Long eventId, Long teamId) {
        Set<Long> pending = new HashSet<>(squad.playerIdsOfTeam(teamId));
        availability.findByEventId(eventId).forEach(a -> pending.remove(a.getPlayerId()));
        return pending;
    }

    private PlayerAnswer toAnswer(Availability a, String name, Short shirt, String position) {
        boolean showReason = a.getReasonCategory() != ReasonCategory.MEDICAL
                || authz.canSeeMedicalReason(a.getPlayerId());
        return new PlayerAnswer(a.getEventId(), a.getPlayerId(), name, shirt, position,
                SquadStatus.valueOf(a.getStatus().name()),
                showReason ? a.getReasonCategory() : null,
                showReason ? a.getReasonNote() : null,
                a.getAnsweredAt(), a.getAbsenceId() != null);
    }

    private static String position(SquadMember m) {
        return m.preferredPosition() == null ? null : m.preferredPosition().name();
    }
}

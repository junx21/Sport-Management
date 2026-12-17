package com.sportivo.callup.application;

import com.sportivo.availability.application.AvailabilityService;
import com.sportivo.availability.application.AvailabilityViews.SquadStatus;
import com.sportivo.calendar.application.EventService;
import com.sportivo.calendar.application.EventView;
import com.sportivo.callup.application.CallUpViews.BoardPlayer;
import com.sportivo.callup.application.CallUpViews.CallUpBoard;
import com.sportivo.callup.application.CallUpViews.MyCallUp;
import com.sportivo.callup.application.CallUpViews.MyCallUpEntry;
import com.sportivo.callup.domain.CallUp;
import com.sportivo.callup.domain.CallUpPlayer;
import com.sportivo.callup.domain.CallUpPublished;
import com.sportivo.callup.domain.CallUpStatus;
import com.sportivo.callup.domain.LineUpSlot;
import com.sportivo.callup.persistence.CallUpRepository;
import com.sportivo.club.application.ClubViews.SquadMember;
import com.sportivo.club.application.SquadService;
import com.sportivo.security.application.AuthorizationService;
import com.sportivo.security.application.CurrentUser;
import com.sportivo.shared.domain.BusinessRuleException;
import com.sportivo.shared.domain.ConflictException;
import com.sportivo.shared.domain.NotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** UC-10 Build and publish call-up, UC-12 Consult my call-up. */
@Service
public class CallUpService {

    /** Maximum number of players in one request: more than any squad. */
    public static final int MAX_SELECTION = 40;

    /** Only these can be selected without an explicit override (UC-10). */
    private static final Set<SquadStatus> SELECTABLE = EnumSet.of(SquadStatus.AVAILABLE, SquadStatus.DOUBTFUL);

    /** A player selected by the coach; {@code override} confirms a not-available player. */
    public record Selection(Long playerId, boolean override) {
    }

    public record CallUpCommand(List<Selection> players, String meetingPoint, Instant meetingTime, Integer version) {
    }

    private final CallUpRepository callUps;
    private final EventService events;
    private final AvailabilityService availability;
    private final SquadService squad;
    private final AuthorizationService authz;
    private final CurrentUser currentUser;
    private final ApplicationEventPublisher publisher;
    private final Clock clock;

    public CallUpService(CallUpRepository callUps, EventService events, AvailabilityService availability,
                         SquadService squad, AuthorizationService authz, CurrentUser currentUser,
                         ApplicationEventPublisher publisher, Clock clock) {
        this.callUps = callUps;
        this.events = events;
        this.availability = availability;
        this.squad = squad;
        this.authz = authz;
        this.currentUser = currentUser;
        this.publisher = publisher;
        this.clock = clock;
    }

    /** Players grouped by availability status, plus the current selection (UC-10 step 1). */
    @Transactional(readOnly = true)
    public CallUpBoard board(Long eventId) {
        EventView event = requireMatch(eventId);
        authz.requireStaffOfTeam(event.teamId());
        return toBoard(event, callUps.findByEventId(eventId));
    }

    @Transactional
    public CallUpBoard saveDraft(Long eventId, CallUpCommand cmd) {
        EventView event = requireMatch(eventId);
        authz.requireStaffOfTeam(event.teamId());
        CallUp callUp = loadOrCreate(eventId);
        callUp.checkVersion(cmd.version());
        callUp.saveDraft(validateSelection(event, cmd.players()), cmd.meetingPoint(), cmd.meetingTime());
        // flush so the board returns the new version (optimistic locking, IT-10)
        return toBoard(event, Optional.of(callUps.saveAndFlush(callUp)));
    }

    @Transactional
    public CallUpBoard publish(Long eventId, CallUpCommand cmd) {
        EventView event = requireMatch(eventId);
        authz.requireStaffOfTeam(event.teamId());
        if (event.isCancelled()) {
            throw new ConflictException("EVENT_CANCELLED", "The match is cancelled.");
        }
        CallUp callUp = loadOrCreate(eventId);
        callUp.checkVersion(cmd.version());
        // the state of the call-up decides if it can be published (Section 4.2.3)
        Set<Long> affected = callUp.publish(validateSelection(event, cmd.players()), cmd.meetingPoint(),
                cmd.meetingTime(), event.startsAt(), clock.instant());
        callUps.saveAndFlush(callUp);
        if (!affected.isEmpty()) {
            publisher.publishEvent(new CallUpPublished(callUp.getId(), eventId, affected, clock.instant()));
        }
        return toBoard(event, Optional.of(callUp));
    }

    @Transactional
    public CallUpBoard cancel(Long eventId) {
        EventView event = requireMatch(eventId);
        authz.requireStaffOfTeam(event.teamId());
        CallUp callUp = callUps.findByEventId(eventId).orElseThrow(() -> new NotFoundException("Call-up", eventId));
        callUp.cancel();
        return toBoard(event, Optional.of(callUp));
    }

    /** Called when the match is cancelled. */
    @Transactional
    public void cancelIfExists(Long eventId) {
        callUps.findByEventId(eventId)
                .filter(c -> c.getStatus() != CallUpStatus.CANCELLED)
                .ifPresent(CallUp::cancel);
    }

    /** UC-12: visible only once published; parents see only their own children. */
    @Transactional(readOnly = true)
    public MyCallUp mine(Long eventId) {
        Long teamId = authz.requireMemberOfEvent(eventId);
        Set<Long> mine = squad.playerIdsActableBy(currentUser.id());
        mine.retainAll(squad.playerIdsOfTeam(teamId));
        Map<Long, String> names = squad.playerNames(mine);
        Optional<CallUp> found = callUps.findByEventId(eventId).filter(CallUp::visibleToPlayers);
        if (found.isEmpty()) {
            List<MyCallUpEntry> entries = mine.stream()
                    .map(id -> new MyCallUpEntry(id, names.get(id), false, null, null)).toList();
            return new MyCallUp(eventId, false, null, null, null, null, entries);
        }
        CallUp callUp = found.get();
        Set<Long> called = callUp.playerIds();
        Map<Long, LineUpSlot> slots = callUp.getLineUp().stream()
                .collect(Collectors.toMap(LineUpSlot::getPlayerId, Function.identity()));
        List<MyCallUpEntry> entries = mine.stream().map(id -> {
            LineUpSlot slot = slots.get(id);
            return new MyCallUpEntry(id, names.get(id), called.contains(id),
                    slot == null ? null : slot.getRole(), slot == null ? null : slot.getPosition());
        }).toList();
        return new MyCallUp(eventId, true, callUp.getStatus(), callUp.getMeetingPoint(), callUp.getMeetingTime(),
                callUp.getFormation(), entries);
    }

    // ------------------------------------------------------------------ helpers

    /**
     * Players must belong to the squad. A not-available player or one without an answer
     * can only be selected with an explicit override (KPI of G4).
     */
    private Map<Long, Boolean> validateSelection(EventView event, List<Selection> selection) {
        Set<Long> squadIds = squad.playerIdsOfTeam(event.teamId());
        Map<Long, SquadStatus> statuses = availability.statusByPlayer(event.id(), squadIds);
        Map<Long, Boolean> result = new LinkedHashMap<>();
        List<Long> needOverride = new ArrayList<>();
        for (Selection s : selection) {
            if (!squadIds.contains(s.playerId())) {
                throw new NotFoundException("Player of the team", s.playerId());
            }
            boolean selectable = SELECTABLE.contains(statuses.get(s.playerId()));
            if (!selectable && !s.override()) {
                needOverride.add(s.playerId());
            }
            result.put(s.playerId(), !selectable && s.override());
        }
        if (!needOverride.isEmpty()) {
            Map<Long, String> names = squad.playerNames(needOverride);
            throw new BusinessRuleException("OVERRIDE_REQUIRED",
                    "These players are not available and need an explicit confirmation: "
                            + needOverride.stream().map(names::get).collect(Collectors.joining(", ")));
        }
        return result;
    }

    CallUp loadOrCreate(Long eventId) {
        return callUps.findByEventId(eventId).orElseGet(() -> callUps.saveAndFlush(new CallUp(eventId)));
    }

    EventView requireMatch(Long eventId) {
        EventView event = events.summary(eventId);
        if (!event.isMatch()) {
            throw new BusinessRuleException("NOT_A_MATCH", "Call-ups can only be made for matches.");
        }
        return event;
    }

    CallUpBoard toBoard(EventView event, Optional<CallUp> callUp) {
        List<SquadMember> members = squad.squad(event.teamId());
        Map<Long, SquadStatus> statuses = availability.statusByPlayer(event.id(),
                members.stream().map(SquadMember::playerId).collect(Collectors.toSet()));
        Map<Long, CallUpPlayer> selected = callUp.map(c -> c.getPlayers().stream()
                        .collect(Collectors.toMap(CallUpPlayer::getPlayerId, Function.identity())))
                .orElse(Map.of());
        Map<Long, LineUpSlot> slots = callUp.map(c -> c.getLineUp().stream()
                        .collect(Collectors.toMap(LineUpSlot::getPlayerId, Function.identity())))
                .orElse(Map.of());
        List<BoardPlayer> players = members.stream().map(m -> {
            CallUpPlayer cp = selected.get(m.playerId());
            LineUpSlot slot = slots.get(m.playerId());
            return new BoardPlayer(m.playerId(), m.fullName(), m.shirtNumber(), m.preferredPosition(),
                    statuses.get(m.playerId()), cp != null, cp != null && cp.isOverrideConfirmed(),
                    slot == null ? null : slot.getRole(), slot == null ? null : slot.getPosition());
        }).toList();
        return callUp.map(c -> new CallUpBoard(event.id(), c.getId(), c.getStatus(), c.getMeetingPoint(),
                        c.getMeetingTime(), event.startsAt(), c.getFormation(), c.getPublishedAt(), c.getVersion(),
                        selected.size(), players))
                .orElseGet(() -> new CallUpBoard(event.id(), null, null, null, null, event.startsAt(), null, null,
                        null, 0, players));
    }
}

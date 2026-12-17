package com.sportivo.availability.application;

import com.sportivo.availability.application.AvailabilityViews.AbsenceView;
import com.sportivo.availability.domain.Absence;
import com.sportivo.availability.domain.AbsenceCategory;
import com.sportivo.availability.domain.Availability;
import com.sportivo.availability.domain.AvailabilityChanged;
import com.sportivo.availability.domain.ReasonCategory;
import com.sportivo.availability.persistence.AbsenceRepository;
import com.sportivo.availability.persistence.AvailabilityRepository;
import com.sportivo.calendar.application.EventService;
import com.sportivo.calendar.application.EventView;
import com.sportivo.club.application.SquadService;
import com.sportivo.security.application.AuthorizationService;
import com.sportivo.security.application.CurrentUser;
import com.sportivo.shared.domain.NotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

/** UC-09 Register a date-range absence. */
@Service
public class AbsenceService {

    private final AbsenceRepository absences;
    private final AvailabilityRepository availability;
    private final EventService events;
    private final SquadService squad;
    private final AuthorizationService authz;
    private final CurrentUser currentUser;
    private final Clock clock;
    private final ZoneId zone;
    private final ApplicationEventPublisher publisher;

    public AbsenceService(AbsenceRepository absences, AvailabilityRepository availability, EventService events,
                          SquadService squad, AuthorizationService authz, CurrentUser currentUser, Clock clock,
                          ZoneId clubZone, ApplicationEventPublisher publisher) {
        this.absences = absences;
        this.availability = availability;
        this.events = events;
        this.squad = squad;
        this.authz = authz;
        this.currentUser = currentUser;
        this.clock = clock;
        this.zone = clubZone;
        this.publisher = publisher;
    }

    /** Marks every event of the player inside the range as "not available" (overriding earlier answers). */
    @Transactional
    public AbsenceView register(Long playerId, LocalDate start, LocalDate end, AbsenceCategory category, String note) {
        authz.requireFamilyOrStaffOfPlayer(playerId);
        Absence absence = absences.save(new Absence(playerId, start, end, category, note, currentUser.id()));
        markEvents(absence);
        return toView(absence, squad.playerNames(List.of(playerId)).get(playerId));
    }

    /**
     * Corrects an absence. The answers it had created are removed and the events of the new
     * range are marked again, so the result is the same as cancelling it and registering a new one.
     */
    @Transactional
    public AbsenceView update(Long absenceId, LocalDate start, LocalDate end, AbsenceCategory category,
                              String note) {
        Long playerId = authz.requireFamilyOrStaffOfAbsence(absenceId);
        availability.deleteRowsOfAbsence(absenceId);
        Absence absence = absences.findById(absenceId).orElseThrow(() -> new NotFoundException("Absence", absenceId));
        absence.change(start, end, category, note);
        absences.saveAndFlush(absence);
        markEvents(absence);
        return toView(absence, squad.playerNames(List.of(playerId)).get(playerId));
    }

    private void markEvents(Absence absence) {
        Long playerId = absence.getPlayerId();
        Instant from = absence.getStartDate().atStartOfDay(zone).toInstant();
        Instant to = absence.getEndDate().plusDays(1).atStartOfDay(zone).toInstant();
        Instant now = clock.instant();
        for (EventView event : events.scheduledEvents(squad.teamIdsOfPlayer(playerId), from, to)) {
            Availability row = availability.findById(new Availability.Id(event.id(), playerId))
                    .orElseGet(() -> new Availability(event.id(), playerId));
            row.markByAbsence(absence, now);
            availability.save(row);
            publisher.publishEvent(new AvailabilityChanged(event.id(), now));
        }
    }

    /** Cancelling the absence deletes the rows it created (ON DELETE CASCADE): back to "no response". */
    @Transactional
    public void cancel(Long absenceId) {
        authz.requireFamilyOrStaffOfAbsence(absenceId);
        absences.deleteById(absenceId);
    }

    @Transactional(readOnly = true)
    public List<AbsenceView> ofPlayer(Long playerId) {
        authz.requireFamilyOrStaffOfPlayer(playerId);
        String name = squad.playerNames(List.of(playerId)).get(playerId);
        return absences.findByPlayerIdOrderByStartDateDesc(playerId).stream().map(a -> toView(a, name)).toList();
    }

    @Transactional(readOnly = true)
    public List<AbsenceView> ofTeam(Long teamId) {
        authz.requireStaffOfTeam(teamId);
        var playerIds = squad.playerIdsOfTeam(teamId);
        if (playerIds.isEmpty()) {
            return List.of();
        }
        Map<Long, String> names = squad.playerNames(playerIds);
        return absences.findByPlayerIdInOrderByStartDateDesc(playerIds).stream()
                .map(a -> toView(a, names.get(a.getPlayerId()))).toList();
    }

    /**
     * Events created later inside the range are marked automatically (UC-09 step 3).
     * When an event is moved, the rows created by absences are recalculated.
     */
    @Transactional
    public void applyAbsencesToEvent(Long eventId) {
        EventView event = events.summary(eventId);
        availability.deleteAbsenceRowsOfEvent(eventId);
        if (event.isCancelled()) {
            return;
        }
        LocalDate day = event.startsAt().atZone(zone).toLocalDate();
        var players = squad.playerIdsOfTeam(event.teamId());
        if (players.isEmpty()) {
            return;
        }
        Instant now = clock.instant();
        for (Absence absence : absences.findCovering(players, day)) {
            Availability row = availability.findById(new Availability.Id(eventId, absence.getPlayerId()))
                    .orElseGet(() -> new Availability(eventId, absence.getPlayerId()));
            row.markByAbsence(absence, now);
            availability.save(row);
        }
    }

    /** NFR-L1: free-text notes of an erased player are removed. */
    @Transactional
    public void forgetNotesOfPlayer(Long playerId) {
        absences.findByPlayerIdOrderByStartDateDesc(playerId).forEach(Absence::clearNote);
        availability.findByPlayerId(playerId).forEach(Availability::clearNote);
    }

    private AbsenceView toView(Absence a, String playerName) {
        boolean medical = a.getCategory().toReason() == ReasonCategory.MEDICAL;
        boolean showNote = !medical || authz.canSeeMedicalReason(a.getPlayerId());
        return new AbsenceView(a.getId(), a.getPlayerId(), playerName, a.getStartDate(), a.getEndDate(),
                a.getCategory(), showNote ? a.getNote() : null);
    }
}

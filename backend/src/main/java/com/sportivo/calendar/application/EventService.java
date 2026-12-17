package com.sportivo.calendar.application;

import com.sportivo.calendar.domain.Event;
import com.sportivo.calendar.domain.EventCancelled;
import com.sportivo.calendar.domain.EventChanged;
import com.sportivo.calendar.domain.EventCreated;
import com.sportivo.calendar.domain.EventType;
import com.sportivo.calendar.persistence.EventRepository;
import com.sportivo.club.application.ClubViews.TeamView;
import com.sportivo.club.application.SquadService;
import com.sportivo.security.application.AuthorizationService;
import com.sportivo.security.application.CurrentUser;
import com.sportivo.shared.domain.BusinessRuleException;
import com.sportivo.shared.domain.NotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** UC-05 Create or edit an event, UC-07 View calendar. */
@Service
public class EventService {

    /** UC-05: weekly trainings can be repeated for at most one year. */
    public static final int MAX_REPEAT_WEEKS = 52;
    private static final int DAYS_PER_WEEK = 7;
    /** The calendar endpoint returns at most a little more than one year. */
    private static final int MAX_RANGE_DAYS = 400;

    private final EventRepository events;
    private final SquadService squad;
    private final AuthorizationService authz;
    private final CurrentUser currentUser;
    private final ApplicationEventPublisher publisher;
    private final Clock clock;
    private final ZoneId zone;

    public EventService(EventRepository events, SquadService squad, AuthorizationService authz,
                        CurrentUser currentUser, ApplicationEventPublisher publisher, Clock clock, ZoneId clubZone) {
        this.events = events;
        this.squad = squad;
        this.authz = authz;
        this.currentUser = currentUser;
        this.publisher = publisher;
        this.clock = clock;
        this.zone = clubZone;
    }

    @Transactional
    public List<EventView> create(Long teamId, EventCommand cmd) {
        authz.requireStaffOfTeam(teamId);
        squad.requireTeamHasCoach(teamId);
        TeamView team = squad.team(teamId);
        int repetitions = cmd.type() == EventType.TRAINING && cmd.repeatWeeks() != null
                ? Math.min(Math.max(cmd.repeatWeeks(), 1), MAX_REPEAT_WEEKS) : 1;
        Duration deadlineOffset = cmd.availabilityDeadline() == null ? null
                : Duration.between(cmd.availabilityDeadline(), cmd.startsAt());

        List<EventView> created = new ArrayList<>();
        for (int week = 0; week < repetitions; week++) {
            Duration shift = Duration.ofDays((long) DAYS_PER_WEEK * week);
            Instant start = cmd.startsAt().plus(shift);
            if (week > 0 && !inSeason(team, start)) { // recurrence stops at the end of the season
                break;
            }
            Instant deadline = deadlineOffset == null ? null : start.minus(deadlineOffset);
            Event event = newEvent(teamId, cmd, start, cmd.endsAt().plus(shift), deadline);
            checkRules(team, event, null);
            events.save(event);
            publisher.publishEvent(new EventCreated(event.getId(), teamId, week == 0, clock.instant()));
            created.add(EventView.of(event, team.name()));
        }
        return created;
    }

    /** Package-private so that the CSV import can reuse the same rules. */
    Event newEvent(Long teamId, EventCommand cmd, Instant start, Instant end, Instant deadline) {
        return cmd.type() == EventType.MATCH
                ? Event.match(teamId, start, end, cmd.venue(), deadline, cmd.opponent(), cmd.homeAway())
                : Event.training(teamId, start, end, cmd.venue(), deadline);
    }

    @Transactional
    public EventView update(Long eventId, EventCommand cmd) {
        Event event = load(eventId);
        authz.requireStaffOfTeam(event.getTeamId());
        TeamView team = squad.team(event.getTeamId());
        boolean changed = event.reschedule(cmd.startsAt(), cmd.endsAt(), cmd.venue(), cmd.availabilityDeadline());
        event.updateMatch(cmd.opponent(), cmd.homeAway());
        checkRules(team, event, event.getId());
        if (changed) {
            publisher.publishEvent(new EventChanged(event.getId(), event.getTeamId(), clock.instant()));
        }
        return EventView.of(event, team.name());
    }

    /** The coach records the final score of a played match. */
    @Transactional
    public EventView recordResult(Long eventId, int goalsFor, int goalsAgainst) {
        Event event = load(eventId);
        authz.requireStaffOfTeam(event.getTeamId());
        event.recordResult(goalsFor, goalsAgainst, clock.instant());
        return EventView.of(event, squad.team(event.getTeamId()).name());
    }

    @Transactional
    public EventView cancel(Long eventId) {
        Event event = load(eventId);
        authz.requireStaffOfTeam(event.getTeamId());
        event.cancel();
        publisher.publishEvent(new EventCancelled(event.getId(), event.getTeamId(), clock.instant()));
        return EventView.of(event, squad.team(event.getTeamId()).name());
    }

    @Transactional(readOnly = true)
    public EventView get(Long eventId) {
        Event event = load(eventId);
        authz.requireMemberOfTeam(event.getTeamId());
        return EventView.of(event, squad.team(event.getTeamId()).name());
    }

    /** UC-07: events of the user's teams (parents: teams of their children) in [from, to). */
    @Transactional(readOnly = true)
    public List<EventView> calendar(Instant from, Instant to, Long teamId) {
        if (!to.isAfter(from) || Duration.between(from, to).toDays() > MAX_RANGE_DAYS) {
            throw new BusinessRuleException("INVALID_RANGE", "Invalid date range.");
        }
        List<Long> teamIds;
        if (teamId != null) {
            authz.requireMemberOfTeam(teamId);
            teamIds = List.of(teamId);
        } else {
            teamIds = squad.teamIdsVisibleTo(currentUser.id());
        }
        if (teamIds.isEmpty()) {
            return List.of();
        }
        return toViews(events.findCalendar(teamIds, from, to));
    }

    // ------------------------------------------------------------ API for other modules (no authorisation)

    @Transactional(readOnly = true)
    public EventView summary(Long eventId) {
        Event event = load(eventId);
        return EventView.of(event, squad.team(event.getTeamId()).name());
    }

    @Transactional(readOnly = true)
    public List<EventView> scheduledEvents(Collection<Long> teamIds, Instant from, Instant to) {
        if (teamIds.isEmpty()) {
            return List.of();
        }
        return toViews(events.findScheduled(teamIds, from, to));
    }

    @Transactional(readOnly = true)
    public List<EventView> eventsWithDeadlineBetween(Instant from, Instant to) {
        return toViews(events.findWithDeadlineBetween(from, to));
    }

    // ------------------------------------------------------------ rules

    void checkRules(TeamView team, Event event, Long excludeId) {
        if (!inSeason(team, event.getStartsAt())) {
            throw new BusinessRuleException("OUTSIDE_SEASON",
                    "The event date must be within the season " + team.seasonLabel() + ".");
        }
        if (event.isMatch() && events.matchOverlaps(event.getTeamId(), event.getStartsAt(), event.getEndsAt(),
                excludeId == null ? -1L : excludeId)) {
            throw new BusinessRuleException("MATCH_OVERLAP", "The team already has a match at that time.");
        }
    }

    boolean inSeason(TeamView team, Instant instant) {
        LocalDate day = instant.atZone(zone).toLocalDate();
        return !day.isBefore(team.seasonStart()) && !day.isAfter(team.seasonEnd());
    }

    private List<EventView> toViews(List<Event> list) {
        Map<Long, String> teamNames = new HashMap<>();
        return list.stream().map(e -> EventView.of(e,
                teamNames.computeIfAbsent(e.getTeamId(), id -> squad.team(id).name()))).toList();
    }

    private Event load(Long eventId) {
        return events.findById(eventId).orElseThrow(() -> new NotFoundException("Event", eventId));
    }
}

package com.sportivo.calendar.domain;

import com.sportivo.shared.domain.FieldLimits;
import com.sportivo.shared.domain.BaseEntity;
import com.sportivo.shared.domain.BusinessRuleException;
import com.sportivo.shared.domain.ConflictException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/** A match or a training of a team (UC-05). */
@Entity
@Table(name = "event")
public class Event extends BaseEntity {

    /** UC-05: default availability deadline, 48 h before the start. */
    public static final Duration DEFAULT_DEADLINE = Duration.ofHours(48);

    @Column(name = "team_id", nullable = false)
    private Long teamId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = FieldLimits.ENUM)
    private EventType type;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    @Column(nullable = false, length = FieldLimits.VENUE)
    private String venue;

    @Column(name = "availability_deadline", nullable = false)
    private Instant availabilityDeadline;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = FieldLimits.ENUM)
    private EventStatus status = EventStatus.SCHEDULED;

    @OneToOne(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true)
    private MatchDetail matchDetail;

    protected Event() {
    }

    private Event(Long teamId, EventType type, Instant startsAt, Instant endsAt, String venue, Instant deadline) {
        this.teamId = teamId;
        this.type = type;
        setSchedule(startsAt, endsAt, venue, deadline);
    }

    public static Event match(Long teamId, Instant startsAt, Instant endsAt, String venue, Instant deadline,
                              String opponent, HomeAway homeAway) {
        Event event = new Event(teamId, EventType.MATCH, startsAt, endsAt, venue, deadline);
        if (opponent == null || opponent.isBlank() || homeAway == null) {
            throw new BusinessRuleException("MATCH_DATA_REQUIRED", "A match needs an opponent and home/away.");
        }
        event.matchDetail = new MatchDetail(event, opponent, homeAway);
        return event;
    }

    public static Event training(Long teamId, Instant startsAt, Instant endsAt, String venue, Instant deadline) {
        return new Event(teamId, EventType.TRAINING, startsAt, endsAt, venue, deadline);
    }

    /**
     * Changes date, time or venue. Returns true if something that the squad must know
     * has changed (UC-05: they are notified).
     */
    public boolean reschedule(Instant startsAt, Instant endsAt, String venue, Instant deadline) {
        requireNotCancelled();
        boolean changed = !startsAt.equals(this.startsAt) || !endsAt.equals(this.endsAt)
                || !Objects.equals(venue.trim(), this.venue);
        setSchedule(startsAt, endsAt, venue, deadline);
        return changed;
    }

    public void updateMatch(String opponent, HomeAway homeAway) {
        if (matchDetail != null && opponent != null && homeAway != null) {
            matchDetail.update(opponent, homeAway);
        }
    }

    /** The result can only be recorded for a match that has already started. */
    public void recordResult(int goalsFor, int goalsAgainst, Instant now) {
        requireNotCancelled();
        if (matchDetail == null) {
            throw new BusinessRuleException("NOT_A_MATCH", "Only matches have a result.");
        }
        if (now.isBefore(startsAt)) {
            throw new BusinessRuleException("MATCH_NOT_PLAYED", "The match has not started yet.");
        }
        matchDetail.recordResult(goalsFor, goalsAgainst);
    }

    public void cancel() {
        requireNotCancelled();
        this.status = EventStatus.CANCELLED;
    }

    public boolean overlaps(Instant otherStart, Instant otherEnd) {
        return startsAt.isBefore(otherEnd) && otherStart.isBefore(endsAt);
    }

    public boolean isCancelled() {
        return status == EventStatus.CANCELLED;
    }

    public boolean isMatch() {
        return type == EventType.MATCH;
    }

    public boolean acceptsAnswersAt(Instant now) {
        return !isCancelled() && now.isBefore(availabilityDeadline);
    }

    private void setSchedule(Instant startsAt, Instant endsAt, String venue, Instant deadline) {
        if (!endsAt.isAfter(startsAt)) {
            throw new BusinessRuleException("INVALID_TIMES", "The event must end after it starts.");
        }
        Instant effectiveDeadline = deadline == null ? startsAt.minus(DEFAULT_DEADLINE) : deadline;
        if (!effectiveDeadline.isBefore(startsAt)) {
            throw new BusinessRuleException("INVALID_DEADLINE", "The availability deadline must be before the start.");
        }
        if (venue == null || venue.isBlank()) {
            throw new BusinessRuleException("VENUE_REQUIRED", "The venue is required.");
        }
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.venue = venue.trim();
        this.availabilityDeadline = effectiveDeadline;
    }

    private void requireNotCancelled() {
        if (isCancelled()) {
            throw new ConflictException("EVENT_CANCELLED", "The event is cancelled.");
        }
    }

    public Long getTeamId() { return teamId; }
    public EventType getType() { return type; }
    public Instant getStartsAt() { return startsAt; }
    public Instant getEndsAt() { return endsAt; }
    public String getVenue() { return venue; }
    public Instant getAvailabilityDeadline() { return availabilityDeadline; }
    public EventStatus getStatus() { return status; }
    public String getOpponent() { return matchDetail == null ? null : matchDetail.getOpponent(); }
    public HomeAway getHomeAway() { return matchDetail == null ? null : matchDetail.getHomeAway(); }
    public Integer getGoalsFor() { return matchDetail == null ? null : matchDetail.getGoalsFor(); }
    public Integer getGoalsAgainst() { return matchDetail == null ? null : matchDetail.getGoalsAgainst(); }
}

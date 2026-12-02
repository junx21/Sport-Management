package com.sportivo.callup.domain;

import com.sportivo.club.domain.Position;
import com.sportivo.shared.domain.BaseEntity;
import com.sportivo.shared.domain.BusinessRuleException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PostLoad;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * JPA entity and "context" of the State pattern (Section 4.2.3). The status column
 * stores the name of the state; the state object is rebuilt after loading.
 * The line-up has no table of its own: the formation is a column and the players are
 * in line_up_slot (Section 4.3.1).
 */
@Entity
@Table(name = "call_up")
public class CallUp extends BaseEntity {

    public static final int MIN_PLAYERS = 11;
    public static final int MAX_PLAYERS = 18;
    public static final int STARTERS = 11;

    @Column(name = "event_id", nullable = false, unique = true)
    private Long eventId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CallUpStatus status = CallUpStatus.DRAFT;

    @Transient
    private CallUpState state = new Draft();

    @Column(name = "meeting_point", length = 150)
    private String meetingPoint;

    @Column(name = "meeting_time")
    private Instant meetingTime;

    @Column(length = 10)
    private String formation;

    @Column(name = "published_at")
    private Instant publishedAt;

    /** Optimistic locking: two coaches editing at the same time get a 409 (Table 4.5). */
    @Version
    private Integer version;

    /** The child rows own the call_up_id column through their composite key. */
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "call_up_id", referencedColumnName = "id", insertable = false, updatable = false)
    private List<CallUpPlayer> players = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "call_up_id", referencedColumnName = "id", insertable = false, updatable = false)
    private List<LineUpSlot> lineUp = new ArrayList<>();

    /** Kick-off of the match, provided by the service before publishing. Not stored here (3NF). */
    @Transient
    private Instant kickOff;

    protected CallUp() {
    }

    public CallUp(Long eventId) {
        this.eventId = eventId;
    }

    @PostLoad
    void restoreState() {
        state = status.toState();
    }

    // ------------------------------------------------------------------ operations

    public void saveDraft(Map<Long, Boolean> selection, String meetingPoint, Instant meetingTime) {
        changeState(state.saveDraft(this));
        replacePlayers(selection);
        this.meetingPoint = meetingPoint;
        this.meetingTime = meetingTime;
    }

    /**
     * Publishes (or republishes) the call-up and returns the players that must be
     * notified: everybody the first time; afterwards only the added and removed players,
     * or every called-up player if the meeting point or time changed (UC-10).
     */
    public Set<Long> publish(Map<Long, Boolean> selection, String meetingPoint, Instant meetingTime,
                             Instant kickOff, Instant now) {
        if (!state.canChangePlayers()) {
            throw new IllegalCallUpTransition("publish", status);
        }
        boolean firstPublication = status == CallUpStatus.DRAFT;
        Set<Long> before = firstPublication ? Set.of() : playerIds();
        boolean meetingChanged = !Objects.equals(this.meetingPoint, meetingPoint)
                || !Objects.equals(this.meetingTime, meetingTime);

        replacePlayers(selection);
        this.meetingPoint = meetingPoint;
        this.meetingTime = meetingTime;
        this.kickOff = kickOff;
        changeState(state.publish(this));
        this.publishedAt = now;

        Set<Long> after = playerIds();
        if (firstPublication || meetingChanged) {
            Set<Long> all = new HashSet<>(after);
            all.addAll(before); // removed players must know they are no longer called up
            return all;
        }
        Set<Long> affected = new HashSet<>(after);
        affected.removeAll(before);
        Set<Long> removed = new HashSet<>(before);
        removed.removeAll(after);
        affected.addAll(removed);
        return affected;
    }

    /** The command of a line-up slot. */
    public record SlotCommand(Long playerId, SlotRole role, Position position) {
    }

    public void publishLineUp(String formation, List<SlotCommand> slots) {
        lineUp.clear();
        Set<Long> seen = new HashSet<>();
        for (SlotCommand s : slots) {
            if (!seen.add(s.playerId())) {
                throw new BusinessRuleException("DUPLICATE_PLAYER", "A player appears twice in the line-up.");
            }
            lineUp.add(new LineUpSlot(getId(), s.playerId(), s.role(), s.position()));
        }
        this.formation = formation;
        changeState(state.publishLineUp(this));
    }

    /** Removes the previous line-up so that the service can flush before inserting a new one. */
    public void clearLineUp() {
        lineUp.clear();
    }

    public void cancel() {
        changeState(state.cancel(this));
    }

    // ------------------------------------------------------------------ rules used by the states

    void checkSquadSize(int min, int max) {
        int size = players.size();
        if (size < min || size > max) {
            throw new BusinessRuleException("CALL_UP_SIZE",
                    "A call-up must have between " + min + " and " + max + " players (now " + size + ").");
        }
    }

    void checkMeetingBeforeKickOff() {
        if (meetingPoint == null || meetingPoint.isBlank() || meetingTime == null) {
            throw new BusinessRuleException("MEETING_REQUIRED", "Meeting point and time are required.");
        }
        if (kickOff != null && !meetingTime.isBefore(kickOff)) {
            throw new BusinessRuleException("MEETING_AFTER_KICK_OFF", "The meeting time must be before kick-off.");
        }
    }

    void checkElevenStartersAndOneGoalkeeper() {
        long starters = lineUp.stream().filter(s -> s.getRole() == SlotRole.STARTER).count();
        long goalkeepers = lineUp.stream().filter(LineUpSlot::isStartingGoalkeeper).count();
        if (starters != STARTERS) {
            throw new BusinessRuleException("STARTERS", "The line-up needs exactly 11 starters (now " + starters + ").");
        }
        if (goalkeepers != 1) {
            throw new BusinessRuleException("GOALKEEPER", "The line-up needs exactly one starting goalkeeper.");
        }
    }

    void checkOnlyCalledUpPlayersInLineUp() {
        Set<Long> calledUp = playerIds();
        List<Long> outsiders = lineUp.stream().map(LineUpSlot::getPlayerId)
                .filter(id -> !calledUp.contains(id)).toList();
        if (!outsiders.isEmpty()) {
            throw new BusinessRuleException("NOT_CALLED_UP", "Only called-up players can be in the line-up.");
        }
    }

    // ------------------------------------------------------------------ helpers

    /** Keeps the rows of players that stay (no delete + insert of the same key in one flush). */
    private void replacePlayers(Map<Long, Boolean> selection) {
        Map<Long, Boolean> wanted = new LinkedHashMap<>(selection);
        players.removeIf(p -> !wanted.containsKey(p.getPlayerId()));
        for (CallUpPlayer p : players) {
            p.setOverrideConfirmed(Boolean.TRUE.equals(wanted.remove(p.getPlayerId())));
        }
        wanted.forEach((playerId, override) ->
                players.add(new CallUpPlayer(getId(), playerId, Boolean.TRUE.equals(override))));
    }

    private void changeState(CallUpState next) {
        this.state = next;
        this.status = next.status();
    }

    public Set<Long> playerIds() {
        return players.stream().map(CallUpPlayer::getPlayerId).collect(Collectors.toSet());
    }

    public boolean visibleToPlayers() {
        return state.visibleToPlayers();
    }

    public Long getEventId() { return eventId; }
    public CallUpStatus getStatus() { return status; }
    public String getMeetingPoint() { return meetingPoint; }
    public Instant getMeetingTime() { return meetingTime; }
    public String getFormation() { return formation; }
    public Instant getPublishedAt() { return publishedAt; }
    public Integer getVersion() { return version; }
    public List<CallUpPlayer> getPlayers() { return List.copyOf(players); }
    public List<LineUpSlot> getLineUp() { return List.copyOf(lineUp); }
}

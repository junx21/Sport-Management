package com.sportivo.calendar.domain;

import com.sportivo.shared.domain.BusinessRuleException;
import com.sportivo.shared.domain.FieldLimits;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/**
 * Attributes that only exist for matches, in a 1:1 table so trainings have no NULL
 * opponent column (3NF, Section 4.3.2).
 */
@Entity
@Table(name = "match_detail")
public class MatchDetail {

    public static final int MAX_GOALS = 99;

    @Id
    @Column(name = "event_id")
    private Long eventId;

    @MapsId
    @OneToOne
    @JoinColumn(name = "event_id")
    private Event event;

    @Column(nullable = false, length = FieldLimits.NAME)
    private String opponent;

    @Enumerated(EnumType.STRING)
    @Column(name = "home_away", nullable = false, length = FieldLimits.HOME_AWAY)
    private HomeAway homeAway;

    @Column(name = "goals_for")
    private Short goalsFor;

    @Column(name = "goals_against")
    private Short goalsAgainst;

    protected MatchDetail() {
    }

    MatchDetail(Event event, String opponent, HomeAway homeAway) {
        this.event = event;
        this.opponent = opponent.trim();
        this.homeAway = homeAway;
    }

    void update(String opponent, HomeAway homeAway) {
        this.opponent = opponent.trim();
        this.homeAway = homeAway;
    }

    void recordResult(int goalsFor, int goalsAgainst) {
        if (goalsFor < 0 || goalsFor > MAX_GOALS || goalsAgainst < 0 || goalsAgainst > MAX_GOALS) {
            throw new BusinessRuleException("INVALID_RESULT", "Goals must be between 0 and " + MAX_GOALS + ".");
        }
        this.goalsFor = (short) goalsFor;
        this.goalsAgainst = (short) goalsAgainst;
    }

    public Integer getGoalsFor() { return goalsFor == null ? null : goalsFor.intValue(); }
    public Integer getGoalsAgainst() { return goalsAgainst == null ? null : goalsAgainst.intValue(); }
    public String getOpponent() { return opponent; }
    public HomeAway getHomeAway() { return homeAway; }
}

package com.sportivo.calendar.domain;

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

    public String getOpponent() { return opponent; }
    public HomeAway getHomeAway() { return homeAway; }
}

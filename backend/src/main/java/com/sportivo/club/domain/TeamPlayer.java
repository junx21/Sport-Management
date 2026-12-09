package com.sportivo.club.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.io.Serializable;

/** Membership of a player in a team; the shirt number depends on both (2NF, Section 4.3.2). */
@Entity
@Table(name = "team_player")
public class TeamPlayer {

    @EmbeddedId
    private Id id;

    @Column(name = "shirt_number")
    private Short shirtNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_position", length = 2)
    private Position preferredPosition;

    protected TeamPlayer() {
    }

    public TeamPlayer(Long teamId, Long playerId) {
        this.id = new Id(teamId, playerId);
    }

    public void update(Short shirtNumber, Position preferredPosition) {
        this.shirtNumber = shirtNumber;
        this.preferredPosition = preferredPosition;
    }

    public Long getTeamId() { return id.teamId; }
    public Long getPlayerId() { return id.playerId; }
    public Short getShirtNumber() { return shirtNumber; }
    public Position getPreferredPosition() { return preferredPosition; }

    @Embeddable
    public record Id(@Column(name = "team_id") Long teamId, @Column(name = "player_id") Long playerId)
            implements Serializable {
    }
}

package com.sportivo.callup.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.io.Serializable;

/** A called-up player: one row per player, never a list in a text column (1NF, Section 4.3.2). */
@Entity
@Table(name = "call_up_player")
public class CallUpPlayer {

    @EmbeddedId
    private Id id;

    /** The coach explicitly confirmed selecting a player who was not available (UC-10). */
    @Column(name = "override_confirmed", nullable = false)
    private boolean overrideConfirmed;

    protected CallUpPlayer() {
    }

    CallUpPlayer(Long callUpId, Long playerId, boolean overrideConfirmed) {
        this.id = new Id(callUpId, playerId);
        this.overrideConfirmed = overrideConfirmed;
    }

    void setOverrideConfirmed(boolean overrideConfirmed) {
        this.overrideConfirmed = overrideConfirmed;
    }

    public Long getPlayerId() { return id.playerId(); }
    public boolean isOverrideConfirmed() { return overrideConfirmed; }

    @Embeddable
    public record Id(@Column(name = "call_up_id") Long callUpId, @Column(name = "player_id") Long playerId)
            implements Serializable {
    }
}

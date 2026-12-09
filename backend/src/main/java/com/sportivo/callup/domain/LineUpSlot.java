package com.sportivo.callup.domain;

import com.sportivo.shared.domain.FieldLimits;
import com.sportivo.club.domain.Position;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.io.Serializable;

/** A player of the line-up. A composite FK to call_up_player guarantees he or she was called up. */
@Entity
@Table(name = "line_up_slot")
public class LineUpSlot {

    @EmbeddedId
    private Id id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = FieldLimits.SHORT_ENUM)
    private SlotRole role;

    @Enumerated(EnumType.STRING)
    @Column(length = 2)
    private Position position;

    protected LineUpSlot() {
    }

    LineUpSlot(Long callUpId, Long playerId, SlotRole role, Position position) {
        this.id = new Id(callUpId, playerId);
        this.role = role;
        this.position = position;
    }

    public Long getPlayerId() { return id.playerId(); }
    public SlotRole getRole() { return role; }
    public Position getPosition() { return position; }

    public boolean isStartingGoalkeeper() {
        return role == SlotRole.STARTER && position == Position.GK;
    }

    @Embeddable
    public record Id(@Column(name = "call_up_id") Long callUpId, @Column(name = "player_id") Long playerId)
            implements Serializable {
    }
}

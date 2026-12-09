package com.sportivo.club.domain;

import com.sportivo.shared.domain.FieldLimits;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.io.Serializable;

@Entity
@Table(name = "team_staff")
public class TeamStaff {

    @EmbeddedId
    private Id id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = FieldLimits.ENUM)
    private StaffRole role;

    protected TeamStaff() {
    }

    public TeamStaff(Long teamId, Long userId, StaffRole role) {
        this.id = new Id(teamId, userId);
        this.role = role;
    }

    public Long getTeamId() { return id.teamId; }
    public Long getUserId() { return id.userId; }
    public StaffRole getRole() { return role; }

    @Embeddable
    public record Id(@Column(name = "team_id") Long teamId, @Column(name = "user_id") Long userId)
            implements Serializable {
    }
}

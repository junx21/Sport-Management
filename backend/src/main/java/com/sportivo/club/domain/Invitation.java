package com.sportivo.club.domain;

import com.sportivo.shared.domain.FieldLimits;
import com.sportivo.shared.domain.BaseEntity;
import com.sportivo.shared.domain.BusinessRuleException;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

/** UC-03: single-use invitation that expires after 7 days. Only the token hash is stored. */
@Entity
@Table(name = "invitation")
public class Invitation extends BaseEntity {

    public static final Duration VALIDITY = Duration.ofDays(7);

    @Column(name = "team_id", nullable = false)
    private Long teamId;

    @Column(nullable = false, length = FieldLimits.EMAIL)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = FieldLimits.ENUM)
    private InvitationRole role;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "token_hash", nullable = false, columnDefinition = "char(64)")
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    protected Invitation() {
    }

    public Invitation(Long teamId, String email, InvitationRole role, String tokenHash, Instant now) {
        this.teamId = teamId;
        this.email = email.trim().toLowerCase(Locale.ROOT);
        this.role = role;
        this.tokenHash = tokenHash;
        this.expiresAt = now.plus(VALIDITY);
    }

    public void checkUsable(Instant now) {
        if (usedAt != null) {
            throw new BusinessRuleException("INVITATION_USED", "This invitation has already been used.");
        }
        if (!expiresAt.isAfter(now)) {
            throw new BusinessRuleException("INVITATION_EXPIRED", "This invitation has expired.");
        }
    }

    public void markUsed(Instant now) {
        checkUsable(now);
        this.usedAt = now;
    }

    public Long getTeamId() { return teamId; }
    public String getEmail() { return email; }
    public InvitationRole getRole() { return role; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getUsedAt() { return usedAt; }
}

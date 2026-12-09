package com.sportivo.club.domain;

import com.sportivo.shared.domain.FieldLimits;
import com.sportivo.shared.domain.ConflictException;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;

/** Association class between a parent and a player (UC-04). Effective only after coach approval. */
@Entity
@Table(name = "parent_link")
public class ParentLink {

    @EmbeddedId
    private Id id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = FieldLimits.ENUM)
    private ParentLinkStatus status = ParentLinkStatus.PENDING;

    /** Guardian consent for the processing of the minor's data (NFR-L1). */
    @Column(name = "consent_at", nullable = false)
    private Instant consentAt;

    @Column(name = "approved_by")
    private Long approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    protected ParentLink() {
    }

    public ParentLink(Long parentUserId, Long playerId, Instant consentAt) {
        this.id = new Id(parentUserId, playerId);
        this.consentAt = consentAt;
    }

    public void approve(Long coachUserId, Instant now) {
        decide(ParentLinkStatus.APPROVED, coachUserId, now);
    }

    public void reject(Long coachUserId, Instant now) {
        decide(ParentLinkStatus.REJECTED, coachUserId, now);
    }

    private void decide(ParentLinkStatus newStatus, Long coachUserId, Instant now) {
        if (status != ParentLinkStatus.PENDING) {
            throw new ConflictException("LINK_ALREADY_DECIDED", "The link has already been " + status);
        }
        this.status = newStatus;
        this.approvedBy = coachUserId;
        this.approvedAt = now;
    }

    public boolean isApproved() {
        return status == ParentLinkStatus.APPROVED;
    }

    public Long getParentUserId() { return id.parentUserId; }
    public Long getPlayerId() { return id.playerId; }
    public ParentLinkStatus getStatus() { return status; }
    public Instant getConsentAt() { return consentAt; }

    @Embeddable
    public record Id(@Column(name = "parent_user_id") Long parentUserId, @Column(name = "player_id") Long playerId)
            implements Serializable {
    }
}

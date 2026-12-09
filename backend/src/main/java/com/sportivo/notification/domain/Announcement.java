package com.sportivo.notification.domain;

import com.sportivo.shared.domain.FieldLimits;
import com.sportivo.shared.domain.BaseEntity;
import com.sportivo.shared.domain.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;

/** UC-13: one-way announcement of the coach (chat is out of scope). */
@Entity
@Table(name = "announcement")
public class Announcement extends BaseEntity {

    public static final int MAX_BODY = 2000;
    public static final int MAX_PINNED = 3;

    @Column(name = "team_id", nullable = false)
    private Long teamId;

    @Column(name = "author_id", nullable = false)
    private Long authorId;

    @Column(nullable = false, length = FieldLimits.TITLE)
    private String title;

    @Column(nullable = false, length = MAX_BODY)
    private String body;

    @Column(nullable = false)
    private boolean pinned;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Announcement() {
    }

    public Announcement(Long teamId, Long authorId, String title, String body, boolean pinned, Instant now) {
        if (body == null || body.isBlank() || body.length() > MAX_BODY) {
            throw new BusinessRuleException("BODY_LENGTH", "The text must have between 1 and 2,000 characters.");
        }
        this.teamId = teamId;
        this.authorId = authorId;
        this.title = title.trim();
        this.body = body.trim();
        this.pinned = pinned;
        this.createdAt = now;
    }

    public void setPinned(boolean pinned) {
        this.pinned = pinned;
    }

    public Long getTeamId() { return teamId; }
    public Long getAuthorId() { return authorId; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public boolean isPinned() { return pinned; }
    public Instant getCreatedAt() { return createdAt; }
}

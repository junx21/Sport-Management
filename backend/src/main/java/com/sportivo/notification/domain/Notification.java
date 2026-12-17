package com.sportivo.notification.domain;

import com.sportivo.shared.domain.FieldLimits;
import com.sportivo.shared.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * In-app notification. It stores the final text on purpose: it is a record of what the
 * user was told at that moment (the only denormalisation, Section 4.3.2).
 */
@Entity
@Table(name = "notification")
public class Notification extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false, length = FieldLimits.NOTIFICATION_TYPE)
    private String type;

    @Column(nullable = false, length = FieldLimits.TITLE)
    private String title;

    @Column(nullable = false, length = FieldLimits.BODY)
    private String body;

    @Column(length = FieldLimits.LINK)
    private String link;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "read_at")
    private Instant readAt;

    protected Notification() {
    }

    public static Notification of(Long userId, RenderedMessage m, Instant now) {
        Notification n = new Notification();
        n.userId = userId;
        n.type = m.template().name();
        n.title = truncate(m.subject(), FieldLimits.TITLE);
        n.body = truncate(m.text(), FieldLimits.BODY);
        n.link = m.link() == null ? null : truncate(m.link(), FieldLimits.LINK);
        n.createdAt = now;
        return n;
    }

    public void markRead(Instant now) {
        if (readAt == null) {
            readAt = now;
        }
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    public Long getUserId() { return userId; }
    public String getType() { return type; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public String getLink() { return link; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getReadAt() { return readAt; }
}

package com.sportivo.notification.domain;

import com.sportivo.shared.domain.BaseEntity;
import com.sportivo.shared.domain.FieldLimits;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * A notification that a channel could not deliver (W3). It never stores the e-mail
 * address or the content of the message, only what is needed to compute the delivery
 * rate of G5 (>= 99 %).
 */
@Entity
@Table(name = "delivery_failure")
public class DeliveryFailure extends BaseEntity {

    public static final int MAX_ERROR_LENGTH = FieldLimits.NOTE;

    @Column(nullable = false, length = FieldLimits.ENUM)
    private String channel;

    @Column(name = "user_id")
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = FieldLimits.NOTIFICATION_TYPE)
    private NotificationTemplate template;

    @Column(nullable = false, length = MAX_ERROR_LENGTH)
    private String error;

    @Column(name = "failed_at", nullable = false)
    private Instant failedAt;

    protected DeliveryFailure() {
    }

    public DeliveryFailure(String channel, Long userId, NotificationTemplate template, String error, Instant failedAt) {
        this.channel = channel;
        this.userId = userId;
        this.template = template;
        String text = error == null ? "unknown" : error;
        this.error = text.length() > MAX_ERROR_LENGTH ? text.substring(0, MAX_ERROR_LENGTH) : text;
        this.failedAt = failedAt;
    }

    public String getChannel() { return channel; }
    public Long getUserId() { return userId; }
    public NotificationTemplate getTemplate() { return template; }
    public String getError() { return error; }
    public Instant getFailedAt() { return failedAt; }
}

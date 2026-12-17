package com.sportivo.notification.domain;

import com.sportivo.shared.domain.FieldLimits;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * Daily counters of delivered and failed notifications per channel (G5). The rows are
 * written with an atomic upsert (see DeliveryStatsRepository), never through this entity.
 */
@Entity
@Table(name = "delivery_stats")
public class DeliveryStats {

    @EmbeddedId
    private Id id;

    @Column(nullable = false)
    private int delivered;

    @Column(nullable = false)
    private int failed;

    protected DeliveryStats() {
    }

    public Id getId() { return id; }
    public int getDelivered() { return delivered; }
    public int getFailed() { return failed; }

    @Embeddable
    public record Id(@Column(name = "stat_date") LocalDate day,
                     @Column(name = "channel", length = FieldLimits.ENUM) String channel) implements Serializable {
    }
}

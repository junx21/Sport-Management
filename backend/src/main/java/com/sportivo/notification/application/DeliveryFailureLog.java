package com.sportivo.notification.application;

import com.sportivo.notification.domain.DeliveryFailure;
import com.sportivo.notification.domain.NotificationTemplate;
import com.sportivo.notification.persistence.DeliveryFailureRepository;
import com.sportivo.notification.persistence.DeliveryStatsRepository;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * Records delivered and failed notifications (W3, G5). Failures are stored in the
 * delivery_failure table and both are counted per day and channel in delivery_stats, so the
 * delivery rate survives restarts (DeliveryStatsService). They are also Micrometer counters
 * (sportivo.notifications.delivered / failed, tag channel).
 * Delivery rate = delivered / (delivered + failed).
 */
@Component
public class DeliveryFailureLog {

    static final String DELIVERED_METRIC = "sportivo.notifications.delivered";
    static final String FAILED_METRIC = "sportivo.notifications.failed";

    private final DeliveryFailureRepository failures;
    private final DeliveryStatsRepository stats;
    private final MeterRegistry meters;
    private final Clock clock;

    public DeliveryFailureLog(DeliveryFailureRepository failures, DeliveryStatsRepository stats, MeterRegistry meters,
                              Clock clock) {
        this.failures = failures;
        this.stats = stats;
        this.meters = meters;
        this.clock = clock;
    }

    @Transactional
    public void delivered(String channel) {
        meters.counter(DELIVERED_METRIC, "channel", channel).increment();
        stats.add(today(), channel, 1, 0);
    }

    /** Stored in its own transaction, so the failure is kept even if the caller rolls back. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String channel, Long userId, NotificationTemplate template, DeliveryException e) {
        meters.counter(FAILED_METRIC, "channel", channel).increment();
        failures.save(new DeliveryFailure(channel, userId, template, e.getMessage(), clock.instant()));
        stats.add(today(), channel, 0, 1);
    }

    private LocalDate today() {
        return LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);
    }
}

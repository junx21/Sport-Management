package com.sportivo.notification.application;

import com.sportivo.notification.domain.DeliveryFailure;
import com.sportivo.notification.domain.NotificationTemplate;
import com.sportivo.notification.persistence.DeliveryFailureRepository;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/**
 * Records delivered and failed notifications (W3, G5). Failures are stored in the
 * delivery_failure table; both are also Micrometer counters
 * (sportivo.notifications.delivered / failed, tag channel) at /actuator/metrics.
 * Delivery rate = delivered / (delivered + failed).
 */
@Component
public class DeliveryFailureLog {

    static final String DELIVERED_METRIC = "sportivo.notifications.delivered";
    static final String FAILED_METRIC = "sportivo.notifications.failed";

    private final DeliveryFailureRepository failures;
    private final MeterRegistry meters;
    private final Clock clock;

    public DeliveryFailureLog(DeliveryFailureRepository failures, MeterRegistry meters, Clock clock) {
        this.failures = failures;
        this.meters = meters;
        this.clock = clock;
    }

    public void delivered(String channel) {
        meters.counter(DELIVERED_METRIC, "channel", channel).increment();
    }

    /** Stored in its own transaction, so the failure is kept even if the caller rolls back. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String channel, Long userId, NotificationTemplate template, DeliveryException e) {
        meters.counter(FAILED_METRIC, "channel", channel).increment();
        failures.save(new DeliveryFailure(channel, userId, template, e.getMessage(), clock.instant()));
    }
}

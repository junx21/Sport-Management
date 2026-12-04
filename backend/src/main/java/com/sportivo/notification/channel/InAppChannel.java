package com.sportivo.notification.channel;

import com.sportivo.notification.domain.Notification;
import com.sportivo.notification.domain.NotificationTemplate;
import com.sportivo.notification.domain.Recipient;
import com.sportivo.notification.domain.RenderedMessage;
import com.sportivo.notification.persistence.NotificationRepository;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.Clock;

/** Runs first: the notification is saved in the database before any e-mail (ADR-06). */
@Component
@Order(1)
public class InAppChannel implements NotificationChannel {

    private final NotificationRepository repository;
    private final Clock clock;

    public InAppChannel(NotificationRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    public boolean supports(Recipient r, NotificationTemplate t) {
        return r.userId() != null; // in-app cannot be disabled; people without an account have no inbox
    }

    @Override
    public void deliver(Recipient r, RenderedMessage m) {
        repository.save(Notification.of(r.userId(), m, clock.instant()));
    }
}

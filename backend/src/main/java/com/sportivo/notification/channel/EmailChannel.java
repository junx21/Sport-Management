package com.sportivo.notification.channel;

import com.sportivo.notification.application.DeliveryException;
import com.sportivo.notification.application.NotificationChannel;
import com.sportivo.notification.domain.NotificationTemplate;
import com.sportivo.notification.domain.Recipient;
import com.sportivo.notification.domain.RenderedMessage;
import com.sportivo.shared.infrastructure.MailSender;
import org.springframework.core.annotation.Order;
import org.springframework.mail.MailException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;

/** NFR-R3: up to 3 attempts with exponential back-off; a failure never blocks the main operation. */
@Component
@Order(2)
public class EmailChannel implements NotificationChannel {

    public static final String CHANNEL_NAME = "email";
    /** NFR-R3: the e-mail is tried at most three times. */
    public static final int MAX_ATTEMPTS = 3;
    private static final String DELETED_DOMAIN = "@deleted.invalid";

    private final MailSender mailSender;

    public EmailChannel(MailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public String name() {
        return CHANNEL_NAME;
    }

    @Override
    public boolean supports(Recipient r, NotificationTemplate t) {
        if (r.email() == null || r.email().endsWith(DELETED_DOMAIN)) {
            return false;
        }
        return r.emailEnabled() || t.isMandatory(); // invitations are always sent
    }

    @Override
    @Retryable(retryFor = DeliveryException.class, maxAttempts = MAX_ATTEMPTS,
            backoff = @Backoff(delayExpression = "${sportivo.mail.retry-delay-ms:2000}", multiplier = 2))
    public void deliver(Recipient r, RenderedMessage m) {
        try {
            mailSender.send(r.email(), m.subject(), m.html());
        } catch (MailException e) {
            throw new DeliveryException("SMTP delivery failed: " + e.getMessage(), e);
        }
    }
}

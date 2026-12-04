package com.sportivo.notification.channel;

import com.sportivo.notification.domain.NotificationTemplate;
import com.sportivo.notification.domain.Recipient;
import com.sportivo.notification.domain.RenderedMessage;
import com.sportivo.shared.infrastructure.MailSender;
import org.springframework.core.annotation.Order;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;

/** NFR-R3: up to 3 attempts with exponential back-off; a failure never blocks the main operation. */
@Component
@Order(2)
public class EmailChannel implements NotificationChannel {

    private final MailSender mailSender;

    public EmailChannel(MailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Override
    public boolean supports(Recipient r, NotificationTemplate t) {
        if (r.email() == null || r.email().endsWith("@deleted.invalid")) return false;
        return r.emailEnabled() || t.isMandatory(); // invitations are always sent
    }

    @Override
    @Retryable(maxAttempts = 3,
            backoff = @Backoff(delayExpression = "${sportivo.mail.retry-delay-ms:2000}", multiplier = 2))
    public void deliver(Recipient r, RenderedMessage m) {
        mailSender.send(r.email(), m.subject(), m.html());
    }
}

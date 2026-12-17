package com.sportivo.notification.application;

import com.sportivo.notification.domain.NotificationTemplate;
import com.sportivo.notification.domain.Recipient;
import com.sportivo.notification.domain.RenderedMessage;

/**
 * Strategy (Section 4.2.2): each channel decides if it is used and how it delivers.
 * The interface is a port of the application layer; the implementations are in the
 * infrastructure package notification.channel (IT-14).
 */
public interface NotificationChannel {

    /** Short name used in logs and in the delivery failure log, for example "email". */
    String name();

    boolean supports(Recipient recipient, NotificationTemplate template);

    /**
     * Delivers the message.
     *
     * @throws DeliveryException if the message could not be delivered (after the retries, if any)
     */
    void deliver(Recipient recipient, RenderedMessage message);
}

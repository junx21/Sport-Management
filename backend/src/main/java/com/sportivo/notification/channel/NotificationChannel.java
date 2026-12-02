package com.sportivo.notification.channel;

import com.sportivo.notification.domain.NotificationTemplate;
import com.sportivo.notification.domain.Recipient;
import com.sportivo.notification.domain.RenderedMessage;

/** Strategy (Section 4.2.2): each channel decides if it is used and how it delivers. */
public interface NotificationChannel {

    boolean supports(Recipient recipient, NotificationTemplate template);

    void deliver(Recipient recipient, RenderedMessage message);
}

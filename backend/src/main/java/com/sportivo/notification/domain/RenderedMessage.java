package com.sportivo.notification.domain;

/** Final text of a notification in the language of the recipient (NFR-U3). */
public record RenderedMessage(NotificationTemplate template, String subject, String text, String html, String link) {
}

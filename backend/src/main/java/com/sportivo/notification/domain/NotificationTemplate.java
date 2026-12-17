package com.sportivo.notification.domain;

/** Kinds of notification. Mandatory ones are e-mailed even if the user disabled e-mails. */
public enum NotificationTemplate {
    CALL_UP_PUBLISHED(false),
    LINE_UP_PUBLISHED(false),
    EVENT_CREATED(false),
    EVENT_CHANGED(false),
    EVENT_CANCELLED(false),
    ANNOUNCEMENT(false),
    AVAILABILITY_REMINDER(false),
    PARENT_LINK_REQUESTED(false),
    INVITATION(true);

    private final boolean mandatory;

    NotificationTemplate(boolean mandatory) {
        this.mandatory = mandatory;
    }

    public boolean isMandatory() {
        return mandatory;
    }
}

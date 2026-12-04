package com.sportivo.notification.domain;

import java.util.Locale;

/** Who receives a notification. {@code userId} is null for people without an account (invitations). */
public record Recipient(Long userId, String email, Locale locale, boolean emailEnabled) {
}

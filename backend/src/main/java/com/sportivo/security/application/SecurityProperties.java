package com.sportivo.security.application;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** UC-01: account lock after 5 failed attempts, for 15 minutes. */
@ConfigurationProperties(prefix = "sportivo.security")
public record SecurityProperties(int maxFailedAttempts, int lockMinutes) {
}

package com.sportivo.security.application;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** NFR-S2: signed JWT with a 60-minute expiry. */
@Validated
@ConfigurationProperties(prefix = "sportivo.jwt")
public record JwtProperties(@NotBlank String secret, int accessTokenMinutes, int refreshTokenDays) {
}

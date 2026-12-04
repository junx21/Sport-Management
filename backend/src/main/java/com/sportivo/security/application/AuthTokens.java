package com.sportivo.security.application;

import com.sportivo.security.domain.Role;

import java.util.Set;

/** Result of a successful login, registration or refresh. */
public record AuthTokens(String accessToken, long expiresInSeconds, String refreshToken,
                         UserView user, Set<Role> roles) {
}

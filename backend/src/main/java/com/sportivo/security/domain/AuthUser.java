package com.sportivo.security.domain;

import java.util.Set;

/** Authenticated principal, rebuilt from the JWT claims on every request (stateless API, ADR-04). */
public record AuthUser(Long id, String email, Set<Role> roles) {

    public boolean has(Role role) {
        return roles.contains(role);
    }
}

package com.sportivo.security.domain;

/**
 * Roles of a user. They are not stored in a column: they are derived from the
 * relationships of the user (club manager, team staff, player profile, parent link)
 * and written as claims in the access token.
 */
public enum Role {
    MANAGER, COACH, PLAYER, PARENT
}

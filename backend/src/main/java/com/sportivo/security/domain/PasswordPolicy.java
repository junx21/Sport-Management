package com.sportivo.security.domain;

import com.sportivo.shared.domain.BusinessRuleException;

/** UC-01: passwords of at least 8 characters with letters and digits. */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;
    /** BCrypt only uses the first 72 bytes of a password. */
    public static final int MAX_LENGTH = 72;

    private PasswordPolicy() {
    }

    public static void check(String password) {
        if (password == null || password.length() < MIN_LENGTH
                || password.chars().noneMatch(Character::isLetter)
                || password.chars().noneMatch(Character::isDigit)) {
            throw new BusinessRuleException("WEAK_PASSWORD",
                    "The password must have at least 8 characters with letters and digits.");
        }
    }
}

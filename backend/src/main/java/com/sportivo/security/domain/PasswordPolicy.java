package com.sportivo.security.domain;

import com.sportivo.shared.domain.BusinessRuleException;

/** UC-01: passwords of at least 8 characters with letters and digits. */
public final class PasswordPolicy {

    private PasswordPolicy() {
    }

    public static void check(String password) {
        if (password == null || password.length() < 8
                || password.chars().noneMatch(Character::isLetter)
                || password.chars().noneMatch(Character::isDigit)) {
            throw new BusinessRuleException("WEAK_PASSWORD",
                    "The password must have at least 8 characters with letters and digits.");
        }
    }
}

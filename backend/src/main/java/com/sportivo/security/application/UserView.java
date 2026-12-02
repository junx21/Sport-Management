package com.sportivo.security.application;

import com.sportivo.security.domain.AppUser;

public record UserView(Long id, String email, String fullName, String locale, boolean emailReminders) {

    public static UserView of(AppUser u) {
        return new UserView(u.getId(), u.getEmail(), u.getFullName(), u.getLocale(), u.isEmailReminders());
    }
}

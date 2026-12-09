package com.sportivo.security.application;

import com.sportivo.security.domain.AppUser;
import com.sportivo.security.domain.AuthUser;
import com.sportivo.security.domain.PasswordPolicy;
import com.sportivo.security.domain.TokenHasher;
import com.sportivo.security.domain.UserErased;
import com.sportivo.security.persistence.AppUserRepository;
import com.sportivo.security.persistence.RefreshTokenRepository;
import com.sportivo.shared.domain.BusinessRuleException;
import com.sportivo.shared.domain.NotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

/** Profile, preferences (UC-14 e-mail opt-out, NFR-U3 language) and right to erasure (NFR-L1). */
@Service
public class AccountService {

    private final AppUserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUser currentUser;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public AccountService(AppUserRepository users, RefreshTokenRepository refreshTokens,
                          PasswordEncoder passwordEncoder, CurrentUser currentUser,
                          ApplicationEventPublisher events, Clock clock) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.currentUser = currentUser;
        this.events = events;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public UserView me() {
        return UserView.of(load());
    }

    public AuthUser principal() {
        return currentUser.get();
    }

    @Transactional
    public UserView updatePreferences(String locale, Boolean emailReminders, String fullName) {
        if (locale != null && !"es".equals(locale) && !"en".equals(locale)) {
            throw new BusinessRuleException("INVALID_LOCALE", "Supported languages are es and en.");
        }
        AppUser user = load();
        user.updatePreferences(locale, emailReminders, fullName);
        return UserView.of(user);
    }

    @Transactional
    public void changePassword(String currentPassword, String newPassword) {
        AppUser user = load();
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new BusinessRuleException("WRONG_PASSWORD", "The current password is not correct.");
        }
        PasswordPolicy.check(newPassword);
        user.changePassword(passwordEncoder.encode(newPassword));
        refreshTokens.revokeAllOfUser(user.getId(), clock.instant());
    }

    /**
     * Right to erasure: personal columns are anonymised instead of deleting the row,
     * so past call-ups and statistics stay consistent (Section 4.3.5).
     */
    @Transactional
    public void eraseMyAccount() {
        AppUser user = load();
        String randomEmail = "deleted-" + UUID.randomUUID() + "@deleted.invalid";
        user.anonymise(randomEmail, passwordEncoder.encode(UUID.randomUUID().toString()));
        refreshTokens.revokeAllOfUser(user.getId(), clock.instant());
        events.publishEvent(new UserErased(user.getId(), clock.instant()));
    }

    private AppUser load() {
        Long id = currentUser.id();
        return users.findById(id).orElseThrow(() -> new NotFoundException("User", id));
    }
}

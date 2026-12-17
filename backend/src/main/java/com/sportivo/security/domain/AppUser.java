package com.sportivo.security.domain;

import com.sportivo.shared.domain.FieldLimits;
import com.sportivo.shared.domain.BaseEntity;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

@Entity
@Table(name = "app_user")
public class AppUser extends BaseEntity {

    public static final String DELETED_NAME = "Deleted user";

    @Column(nullable = false, length = FieldLimits.EMAIL)
    private String email;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "password_hash", nullable = false, columnDefinition = "char(60)")
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = FieldLimits.NAME)
    private String fullName;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(nullable = false, columnDefinition = "char(2)")
    private String locale = "es";

    @Column(name = "email_reminders", nullable = false)
    private boolean emailReminders = true;

    @Column(name = "failed_attempts", nullable = false)
    private short failedAttempts;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AppUser() {
    }

    public AppUser(String email, String passwordHash, String fullName, String locale, Instant now) {
        this.email = email.trim().toLowerCase(Locale.ROOT);
        this.passwordHash = passwordHash;
        this.fullName = fullName.trim();
        this.locale = locale == null ? "es" : locale;
        this.createdAt = now;
    }

    public boolean isLocked(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    /** UC-01: the account is locked for {@code lockDuration} after {@code maxAttempts} failed attempts. */
    public void registerFailedAttempt(Instant now, int maxAttempts, Duration lockDuration) {
        failedAttempts++;
        if (failedAttempts >= maxAttempts) {
            lockedUntil = now.plus(lockDuration);
            failedAttempts = 0;
        }
    }

    public void registerSuccessfulLogin() {
        failedAttempts = 0;
        lockedUntil = null;
    }

    public void updatePreferences(String locale, Boolean emailReminders, String fullName) {
        if (locale != null) {
            this.locale = locale;
        }
        if (emailReminders != null) {
            this.emailReminders = emailReminders;
        }
        if (fullName != null && !fullName.isBlank()) {
            this.fullName = fullName.trim();
        }
    }

    public void changePassword(String newPasswordHash) {
        this.passwordHash = newPasswordHash;
    }

    /** Right to erasure (NFR-L1, Section 4.3.5): the row is kept so the club history stays consistent. */
    public void anonymise(String randomEmail, String unusablePasswordHash) {
        this.email = randomEmail;
        this.fullName = DELETED_NAME;
        this.passwordHash = unusablePasswordHash;
        this.emailReminders = false;
        this.lockedUntil = null;
        this.failedAttempts = 0;
    }

    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getFullName() { return fullName; }
    public String getLocale() { return locale; }
    public boolean isEmailReminders() { return emailReminders; }
    public short getFailedAttempts() { return failedAttempts; }
    public Instant getLockedUntil() { return lockedUntil; }
    public Instant getCreatedAt() { return createdAt; }
}

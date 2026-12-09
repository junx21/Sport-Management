package com.sportivo.security.application;

import com.sportivo.security.domain.AppUser;
import com.sportivo.security.domain.PasswordPolicy;
import com.sportivo.security.domain.RefreshToken;
import com.sportivo.security.domain.Role;
import com.sportivo.security.domain.TokenHasher;
import com.sportivo.security.persistence.AppUserRepository;
import com.sportivo.security.persistence.AuthorizationQueries;
import com.sportivo.security.persistence.RefreshTokenRepository;
import com.sportivo.shared.domain.BusinessRuleException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Set;

/** UC-01 Register and log in, with refresh-token rotation (ADR-04). */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    /** Used to spend the same time when the e-mail does not exist (no user enumeration). */
    private static final String DUMMY_HASH = "$2a$10$n.bVymtAi6fWPAB2bwPhsOHAEvUeEP80g5ojdnwlsulZOyCUlBdZm";

    private final AppUserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final AuthorizationQueries roles;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final SecurityProperties securityProperties;
    private final Clock clock;

    public AuthService(AppUserRepository users, RefreshTokenRepository refreshTokens, AuthorizationQueries roles,
                       PasswordEncoder passwordEncoder, JwtService jwtService, JwtProperties jwtProperties,
                       SecurityProperties securityProperties, Clock clock) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.jwtProperties = jwtProperties;
        this.securityProperties = securityProperties;
        this.clock = clock;
    }

    @Transactional
    public AuthTokens register(String email, String password, String fullName, String locale) {
        PasswordPolicy.check(password);
        if (users.existsByEmail(email.trim())) {
            throw new BusinessRuleException("EMAIL_TAKEN", "There is already an account with this e-mail.");
        }
        String hash = passwordEncoder.encode(password);
        AppUser user = users.save(new AppUser(email, hash, fullName, locale, clock.instant()));
        return issueTokens(user);
    }

    /** The failed-attempt counter must be saved even though an exception is thrown. */
    @Transactional(noRollbackFor = AuthenticationException.class)
    public AuthTokens login(String email, String password) {
        Instant now = clock.instant();
        AppUser user = users.findByEmail(email.trim()).orElse(null);
        if (user == null) {
            passwordEncoder.matches(password, DUMMY_HASH);
            throw new BadCredentialsException("Bad credentials");
        }
        if (user.isLocked(now)) {
            throw new LockedException("Too many failed attempts. Try again in "
                    + securityProperties.lockMinutes() + " minutes.");
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            user.registerFailedAttempt(now, securityProperties.maxFailedAttempts(),
                    Duration.ofMinutes(securityProperties.lockMinutes()));
            Long userId = user.getId();
            log.info("Failed login for user {}", userId);
            throw new BadCredentialsException("Bad credentials");
        }
        user.registerSuccessfulLogin();
        return issueTokens(user);
    }

    /**
     * Rotation: every refresh token can be used only once. If a revoked token is
     * presented again it has probably been stolen, so all the sessions of the user are closed.
     */
    @Transactional(noRollbackFor = AuthenticationException.class)
    public AuthTokens refresh(String rawRefreshToken) {
        Instant now = clock.instant();
        RefreshToken token = refreshTokens.findByTokenHash(TokenHasher.sha256(rawRefreshToken))
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));
        if (token.isRevoked()) {
            Long userId = token.getUserId();
            refreshTokens.revokeAllOfUser(userId, now);
            log.warn("Reuse of a revoked refresh token for user {}", userId);
            throw new BadCredentialsException("Invalid refresh token");
        }
        if (!token.isActive(now)) {
            throw new BadCredentialsException("Expired refresh token");
        }
        token.revoke(now);
        AppUser user = users.findById(token.getUserId())
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));
        return issueTokens(user);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokens.findByTokenHash(TokenHasher.sha256(rawRefreshToken))
                .ifPresent(t -> t.revoke(clock.instant()));
    }

    @Scheduled(cron = "0 30 3 * * *")
    @Transactional
    public void purgeExpiredRefreshTokens() {
        refreshTokens.deleteExpiredBefore(clock.instant().minus(Duration.ofDays(1)));
    }

    private AuthTokens issueTokens(AppUser user) {
        Set<Role> userRoles = roles.rolesOf(user.getId());
        String access = jwtService.createAccessToken(user, userRoles);
        String rawRefresh = TokenHasher.newToken();
        refreshTokens.save(new RefreshToken(user.getId(), TokenHasher.sha256(rawRefresh),
                clock.instant().plus(Duration.ofDays(jwtProperties.refreshTokenDays()))));
        return new AuthTokens(access, jwtService.getAccessTokenTtl().toSeconds(), rawRefresh,
                UserView.of(user), userRoles);
    }
}

package com.sportivo.security;

import com.sportivo.security.application.JwtProperties;
import com.sportivo.security.application.JwtService;
import com.sportivo.security.domain.AppUser;
import com.sportivo.security.domain.Role;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** UT-14: the access token expires after 60 minutes (NFR-S2). */
class JwtServiceTest {

    private static final String SECRET = "dGVzdC1zZWNyZXQtZm9yLXNwb3J0aXZvLWludGVncmF0aW9uLXRlc3RzLTEyMzQ1Ng==";

    /** A clock that the test can move. */
    private static final class MovableClock extends Clock {
        private final AtomicReference<Instant> now;

        MovableClock(Instant start) {
            this.now = new AtomicReference<>(start);
        }

        void set(Instant instant) {
            now.set(instant);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now.get();
        }
    }

    private static AppUser user() {
        AppUser user = new AppUser("coach@test.com", "hash", "Coach", "es", Instant.EPOCH);
        ReflectionTestUtils.setField(user, "id", 1L);
        return user;
    }

    @Test
    void tokenIsValidForSixtyMinutesAndRejectedAfterwards() {
        MovableClock clock = new MovableClock(Instant.parse("2026-12-01T10:00:00Z"));
        JwtService jwt = new JwtService(new JwtProperties(SECRET, 60, 14), clock);
        String token = jwt.createAccessToken(user(), EnumSet.of(Role.COACH));

        clock.set(Instant.parse("2026-12-01T10:59:00Z"));
        assertThat(jwt.parse(token)).hasValueSatisfying(u -> {
            assertThat(u.id()).isEqualTo(1L);
            assertThat(u.roles()).containsExactly(Role.COACH);
        });

        clock.set(Instant.parse("2026-12-01T11:01:00Z"));
        assertThat(jwt.parse(token)).isEmpty();
    }

    @Test
    void tamperedTokensAndShortKeysAreRejected() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);
        JwtService jwt = new JwtService(new JwtProperties(SECRET, 60, 14), clock);
        String token = jwt.createAccessToken(user(), EnumSet.of(Role.PARENT));
        assertThat(jwt.parse(token.substring(0, token.length() - 2) + "xx")).isEmpty();
        assertThatThrownBy(() -> new JwtService(new JwtProperties("c2hvcnQ=", 60, 14), clock))
                .isInstanceOf(IllegalStateException.class);
    }
}

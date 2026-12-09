package com.sportivo.security.application;

import com.sportivo.security.domain.AppUser;
import com.sportivo.security.domain.AuthUser;
import com.sportivo.security.domain.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Date;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

/** Issues and validates access tokens (ADR-04). */
@Service
public class JwtService {

    private static final String ISSUER = "sportivo";
    /** HS256 needs a key of at least 256 bits. */
    private static final int MIN_KEY_BYTES = 32;

    private final SecretKey key;
    private final Duration accessTokenTtl;
    private final Clock clock;

    public JwtService(JwtProperties properties, Clock clock) {
        byte[] bytes = Decoders.BASE64.decode(properties.secret());
        if (bytes.length < MIN_KEY_BYTES) {
            throw new IllegalStateException("JWT_SECRET must be a Base64 key of at least 256 bits");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.accessTokenTtl = Duration.ofMinutes(properties.accessTokenMinutes());
        this.clock = clock;
    }

    public Duration getAccessTokenTtl() {
        return accessTokenTtl;
    }

    public String createAccessToken(AppUser user, Set<Role> roles) {
        Instant now = clock.instant();
        return Jwts.builder()
                .issuer(ISSUER)
                .subject(String.valueOf(user.getId()))
                .claim("email", user.getEmail())
                .claim("roles", roles.stream().map(Enum::name).toList())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTokenTtl)))
                .signWith(key)
                .compact();
    }

    /** Returns the principal if the token is valid, signed by us and not expired. */
    public Optional<AuthUser> parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(ISSUER)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            Set<Role> roles = EnumSet.noneOf(Role.class);
            Object raw = claims.get("roles");
            if (raw instanceof Collection<?> list) {
                list.forEach(r -> roles.add(Role.valueOf(r.toString())));
            }
            return Optional.of(new AuthUser(Long.valueOf(claims.getSubject()),
                    claims.get("email", String.class), roles));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}

package com.mbevents._mb_events.security;

import com.mbevents._mb_events.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JwtService {

    public static final String PURPOSE_2FA_PENDING = "2fa_pending";

    private final AppProperties appProperties;

    /**
     * Parses simple duration strings like "15m", "7d", "2h", "30s".
     */
    public static Duration parseDuration(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Duration value must not be blank");
        }
        String trimmed = value.trim();
        char unit = trimmed.charAt(trimmed.length() - 1);
        long amount = Long.parseLong(trimmed.substring(0, trimmed.length() - 1));
        return switch (Character.toLowerCase(unit)) {
            case 's' -> Duration.ofSeconds(amount);
            case 'm' -> Duration.ofMinutes(amount);
            case 'h' -> Duration.ofHours(amount);
            case 'd' -> Duration.ofDays(amount);
            default -> throw new IllegalArgumentException("Unsupported duration unit: " + unit);
        };
    }

    public String createAccessToken(UserPrincipal principal) {
        Instant now = Instant.now();
        Duration ttl = parseDuration(appProperties.getJwt().getAccessTtl());

        return Jwts.builder()
                .subject(principal.getId().toString())
                .claim("email", principal.getEmail())
                .claim("role", principal.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ttl)))
                .signWith(signingKey(), Jwts.SIG.HS256)
                .compact();
    }

    public String createPreAuthToken(UUID userId) {
        Instant now = Instant.now();
        Duration ttl = parseDuration(appProperties.getTotp().getPreAuthTtl());

        return Jwts.builder()
                .subject(userId.toString())
                .claim("purpose", PURPOSE_2FA_PENDING)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ttl)))
                .signWith(signingKey(), Jwts.SIG.HS256)
                .compact();
    }

    public UUID parsePreAuthUserId(String token) {
        Claims claims = parseClaims(token);
        String purpose = claims.get("purpose", String.class);
        if (!PURPOSE_2FA_PENDING.equals(purpose)) {
            throw new JwtException("Not a 2FA pre-auth token");
        }
        return UUID.fromString(claims.getSubject());
    }

    public boolean isAccessToken(String token) {
        try {
            Claims claims = parseClaims(token);
            String purpose = claims.get("purpose", String.class);
            return !StringUtils.hasText(purpose);
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    public UUID extractUserId(String token) {
        return UUID.fromString(parseClaims(token).getSubject());
    }

    public String extractEmail(String token) {
        return parseClaims(token).get("email", String.class);
    }

    public boolean isValid(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    private Claims parseClaims(String token) {
    // Accepter uniquement les jetons JWS à trois segments.
    if (token == null ||
            token.chars().filter(ch -> ch == '.').count() != 2) {
        throw new JwtException("Only signed JWTs are supported");
    }

    return Jwts.parser()
            .verifyWith(signingKey())
            .zip().clear().and()
            .enc().clear().and()
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }
    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(appProperties.getJwt().getSecret().getBytes(StandardCharsets.UTF_8));
    }
}

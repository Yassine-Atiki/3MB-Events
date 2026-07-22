package com.mbevents._mb_events.security;

import com.mbevents._mb_events.config.AppProperties;
import com.mbevents._mb_events.enums.UserRole;
import com.mbevents._mb_events.enums.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        AppProperties appProperties = new AppProperties();
        appProperties.getJwt().setSecret("test-secret-must-be-at-least-256-bits-long-for-hs256-alg!!");
        appProperties.getJwt().setAccessTtl("15m");
        appProperties.getRefresh().setTtl("7d");
        jwtService = new JwtService(appProperties);
    }

    @Test
    void parseDuration_supportsMinutesHoursAndDaysSuffixes() {
        assertEquals(Duration.ofMinutes(15), JwtService.parseDuration("15m"));
        assertEquals(Duration.ofHours(2), JwtService.parseDuration("2h"));
        assertEquals(Duration.ofDays(7), JwtService.parseDuration("7d"));
    }

    @Test
    void parseDuration_rejectsUnsupportedSuffix() {
        assertThrows(IllegalArgumentException.class, () -> JwtService.parseDuration("7x"));
    }

    @Test
    void createAccessToken_producesTokenThatRoundTripsClaims() {
        UUID userId = UUID.randomUUID();
        UserPrincipal principal = new UserPrincipal(
                userId, "user@example.com", "hashed-password", UserRole.ORGANIZER, UserStatus.ACTIVE
        );

        String token = jwtService.createAccessToken(principal);

        assertTrue(jwtService.isValid(token));
        assertEquals(userId, jwtService.extractUserId(token));
        assertEquals("user@example.com", jwtService.extractEmail(token));
    }

    @Test
    void isValid_returnsFalseForGarbageToken() {
        assertFalse(jwtService.isValid("not-a-real-token"));
    }
}

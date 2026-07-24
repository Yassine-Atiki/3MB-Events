package com.mbevents._mb_events.service.auth;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.mbevents._mb_events.config.AppProperties;
import com.mbevents._mb_events.exception.UnauthorizedException;
import com.mbevents._mb_events.exception.ValidationException;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Collections;

@Slf4j
@Service
@RequiredArgsConstructor
public class GoogleIdTokenService {

    private final AppProperties appProperties;
    private GoogleIdTokenVerifier verifier;

    @PostConstruct
    void init() {
        String clientId = appProperties.getGoogle().getClientId();
        if (!StringUtils.hasText(clientId)) {
            log.warn("app.google.client-id is not set — Google login is disabled until configured");
            return;
        }
        verifier = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), GsonFactory.getDefaultInstance())
                .setAudience(Collections.singletonList(clientId))
                .build();
    }

    public GoogleProfile verify(String idToken) {
        if (verifier == null) {
            throw new ValidationException(
                    "Google login is not configured (APP_GOOGLE_CLIENT_ID missing)",
                    "GOOGLE_NOT_CONFIGURED");
        }
        if (!StringUtils.hasText(idToken)) {
            throw new ValidationException("Google ID token is required", "INVALID_GOOGLE_TOKEN");
        }

        try {
            GoogleIdToken token = verifier.verify(idToken);
            if (token == null) {
                throw new UnauthorizedException("Invalid Google ID token", "INVALID_GOOGLE_TOKEN");
            }

            GoogleIdToken.Payload payload = token.getPayload();
            if (!Boolean.TRUE.equals(payload.getEmailVerified())) {
                throw new UnauthorizedException("Google email is not verified", "EMAIL_NOT_VERIFIED");
            }

            String email = payload.getEmail();
            if (!StringUtils.hasText(email)) {
                throw new UnauthorizedException("Google token has no email", "INVALID_GOOGLE_TOKEN");
            }

            return new GoogleProfile(
                    payload.getSubject(),
                    email.trim().toLowerCase(),
                    (String) payload.get("given_name"),
                    (String) payload.get("family_name"),
                    (String) payload.get("picture")
            );
        } catch (GeneralSecurityException | IOException ex) {
            throw new UnauthorizedException("Failed to verify Google ID token", "INVALID_GOOGLE_TOKEN");
        }
    }

    public record GoogleProfile(
            String subject,
            String email,
            String givenName,
            String familyName,
            String pictureUrl
    ) {
    }
}

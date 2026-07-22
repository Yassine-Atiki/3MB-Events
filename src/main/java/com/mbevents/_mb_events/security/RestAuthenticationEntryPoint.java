package com.mbevents._mb_events.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

/**
 * Unauthenticated API calls must return 401 (not Spring's default 403 for anonymous users),
 * so the SPA can refresh the access token instead of wiping the session.
 */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException {
        writeJson(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required", "UNAUTHORIZED");
    }

    static void writeJson(HttpServletResponse response, int status, String message, String code) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        String body = """
                {"status":%d,"message":"%s","code":"%s","errors":null,"timestamp":"%s"}
                """.formatted(status, message, code, Instant.now().toString()).trim();
        response.getOutputStream().write(body.getBytes(StandardCharsets.UTF_8));
    }
}

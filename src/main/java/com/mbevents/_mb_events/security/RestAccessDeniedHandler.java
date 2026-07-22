package com.mbevents._mb_events.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Anonymous "access denied" is really unauthenticated (expired/missing JWT) → 401.
 * Authenticated users lacking permission still get 403.
 */
@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException
    ) throws IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean anonymous =
                authentication == null
                        || !authentication.isAuthenticated()
                        || authentication instanceof AnonymousAuthenticationToken;

        if (anonymous) {
            RestAuthenticationEntryPoint.writeJson(
                    response,
                    HttpServletResponse.SC_UNAUTHORIZED,
                    "Authentication required",
                    "UNAUTHORIZED"
            );
            return;
        }

        RestAuthenticationEntryPoint.writeJson(
                response,
                HttpServletResponse.SC_FORBIDDEN,
                "Access denied",
                "FORBIDDEN"
        );
    }
}

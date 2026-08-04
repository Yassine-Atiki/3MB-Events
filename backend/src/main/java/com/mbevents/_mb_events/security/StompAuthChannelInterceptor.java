package com.mbevents._mb_events.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.security.Principal;

/**
 * Authenticates STOMP CONNECT with the same JWT access token used by the REST API
 * ({@code Authorization: Bearer …} header). Restricts SUBSCRIBE to the caller's own
 * organizer topic so organizers cannot listen to other accounts.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StompAuthChannelInterceptor implements ChannelInterceptor {

    public static final String ORGANIZER_TOPIC_PREFIX = "/topic/organizer.";
    public static final String VIP_CHECKINS_SUFFIX = ".vip-checkins";

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    @Override
    public Message<?> preSend(@NonNull Message<?> message, @NonNull MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            authenticateConnect(accessor);
        } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            authorizeSubscribe(accessor);
        }

        return message;
    }

    private void authenticateConnect(StompHeaderAccessor accessor) {
        String authHeader = accessor.getFirstNativeHeader("Authorization");
        if (!StringUtils.hasText(authHeader) || !authHeader.startsWith("Bearer ")) {
            throw new IllegalArgumentException("Missing Bearer token for WebSocket CONNECT");
        }
        String token = authHeader.substring(7).trim();
        if (!jwtService.isValid(token) || !jwtService.isAccessToken(token)) {
            throw new IllegalArgumentException("Invalid access token for WebSocket CONNECT");
        }

        String email = jwtService.extractEmail(token);
        UserPrincipal principal = (UserPrincipal) userDetailsService.loadUserByUsername(email);
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                principal,
                null,
                principal.getAuthorities()
        );
        // Required so the Principal is kept on the WebSocket session for later SUBSCRIBE frames.
        accessor.setLeaveMutable(true);
        accessor.setUser(authentication);
        log.debug("STOMP CONNECT authenticated for organizer {}", principal.getId());
    }

    private void authorizeSubscribe(StompHeaderAccessor accessor) {
        UserPrincipal principal = resolvePrincipal(accessor.getUser());
        if (principal == null) {
            throw new IllegalArgumentException("Unauthenticated WebSocket SUBSCRIBE");
        }

        String destination = accessor.getDestination();
        if (!StringUtils.hasText(destination)) {
            throw new IllegalArgumentException("Missing STOMP destination");
        }

        String expected = ORGANIZER_TOPIC_PREFIX + principal.getId() + VIP_CHECKINS_SUFFIX;
        if (!expected.equals(destination)) {
            log.warn("Rejected STOMP SUBSCRIBE to {} (expected {})", destination, expected);
            throw new IllegalArgumentException("Forbidden WebSocket subscription");
        }
    }

    private static UserPrincipal resolvePrincipal(Principal user) {
        if (user instanceof Authentication authentication
                && authentication.getPrincipal() instanceof UserPrincipal principal) {
            return principal;
        }
        if (user instanceof UserPrincipal principal) {
            return principal;
        }
        return null;
    }
}

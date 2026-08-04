package com.mbevents._mb_events.controller.realtime;

import com.mbevents._mb_events.security.OwnershipGuard;
import com.mbevents._mb_events.security.UserPrincipal;
import com.mbevents._mb_events.service.realtime.VipCheckInSseHub;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/organizer/vip-checkins")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ORGANIZER')")
public class OrganizerVipCheckInController {

    private final VipCheckInSseHub sseHub;
    private final OwnershipGuard ownershipGuard;

    /**
     * Server-Sent Events stream for VIP/VVIP door scans.
     * Uses the normal {@code /api} proxy path (JWT Authorization header) so it works
     * when the host nginx does not forward WebSocket Upgrade headers.
     */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public ResponseEntity<SseEmitter> stream() {
        UserPrincipal user = ownershipGuard.currentUser();
        SseEmitter emitter = sseHub.subscribe(user.getId());
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-cache")
                .header("X-Accel-Buffering", "no")
                .contentType(MediaType.TEXT_EVENT_STREAM)
                .body(emitter);
    }
}

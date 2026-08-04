package com.mbevents._mb_events.service.realtime;

import com.mbevents._mb_events.dto.response.realtime.VipCheckInNotification;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * In-memory SSE subscriptions for organizer VIP/VVIP door alerts.
 * Prefer SSE over SockJS/WebSocket when the host TLS proxy strips Upgrade headers.
 */
@Slf4j
@Component
public class VipCheckInSseHub {

    private final Map<UUID, CopyOnWriteArrayList<SseEmitter>> emittersByOrganizer = new ConcurrentHashMap<>();

    public SseEmitter subscribe(UUID organizerId) {
        // 0 = no timeout; heartbeats keep the proxy connection alive.
        SseEmitter emitter = new SseEmitter(0L);
        emittersByOrganizer.computeIfAbsent(organizerId, id -> new CopyOnWriteArrayList<>()).add(emitter);

        emitter.onCompletion(() -> remove(organizerId, emitter));
        emitter.onTimeout(() -> remove(organizerId, emitter));
        emitter.onError(ex -> remove(organizerId, emitter));

        try {
            emitter.send(SseEmitter.event().name("connected").data("ok"));
        } catch (IOException ex) {
            remove(organizerId, emitter);
            emitter.completeWithError(ex);
        }
        return emitter;
    }

    public void publish(UUID organizerId, VipCheckInNotification payload) {
        List<SseEmitter> emitters = emittersByOrganizer.get(organizerId);
        if (emitters == null || emitters.isEmpty()) {
            return;
        }
        for (SseEmitter emitter : List.copyOf(emitters)) {
            try {
                emitter.send(SseEmitter.event().name("vip-checkin").data(payload));
            } catch (Exception ex) {
                log.debug("Removing dead VIP SSE emitter for organizer {}", organizerId);
                remove(organizerId, emitter);
                try {
                    emitter.completeWithError(ex);
                } catch (Exception ignored) {
                    /* already dead */
                }
            }
        }
    }

    /** Comment heartbeat so nginx / browsers keep the stream open. */
    public void heartbeat() {
        emittersByOrganizer.forEach((organizerId, emitters) -> {
            for (SseEmitter emitter : List.copyOf(emitters)) {
                try {
                    emitter.send(SseEmitter.event().comment("ping"));
                } catch (Exception ex) {
                    remove(organizerId, emitter);
                }
            }
        });
    }

    private void remove(UUID organizerId, SseEmitter emitter) {
        CopyOnWriteArrayList<SseEmitter> emitters = emittersByOrganizer.get(organizerId);
        if (emitters == null) {
            return;
        }
        emitters.remove(emitter);
        if (emitters.isEmpty()) {
            emittersByOrganizer.remove(organizerId, emitters);
        }
    }
}

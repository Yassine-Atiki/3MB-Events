package com.mbevents._mb_events.service.realtime;

import com.mbevents._mb_events.dto.response.realtime.VipCheckInNotification;
import com.mbevents._mb_events.event.VipCheckInOccurredEvent;
import com.mbevents._mb_events.security.StompAuthChannelInterceptor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class VipCheckInRealtimePublisher {

    private final SimpMessagingTemplate messagingTemplate;
    private final VipCheckInSseHub sseHub;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onVipCheckIn(VipCheckInOccurredEvent event) {
        VipCheckInNotification payload = new VipCheckInNotification(
                event.eventId(),
                event.eventTitle(),
                event.participantFirstName(),
                event.participantLastName(),
                event.ticketTypeName(),
                event.kind(),
                event.checkedInAt()
        );

        // Primary path in production: SSE over /api (works behind TLS proxies without Upgrade).
        sseHub.publish(event.organizerId(), payload);

        // Optional STOMP/SockJS path when the client can open /ws.
        String destination = StompAuthChannelInterceptor.ORGANIZER_TOPIC_PREFIX
                + event.organizerId()
                + StompAuthChannelInterceptor.VIP_CHECKINS_SUFFIX;
        try {
            messagingTemplate.convertAndSend(destination, payload);
        } catch (Exception ex) {
            log.debug("STOMP publish skipped/failed for {}: {}", destination, ex.toString());
        }

        log.info("Published VIP/VVIP check-in for organizer {} (event={}, kind={})",
                event.organizerId(), event.eventId(), event.kind());
    }

    @Scheduled(fixedRate = 15_000)
    public void sseHeartbeat() {
        sseHub.heartbeat();
    }
}

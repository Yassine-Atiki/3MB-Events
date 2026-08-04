package com.mbevents._mb_events.service.realtime;

import com.mbevents._mb_events.dto.response.realtime.VipCheckInNotification;
import com.mbevents._mb_events.event.VipCheckInOccurredEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class VipCheckInRealtimePublisher {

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
        sseHub.publish(event.organizerId(), payload);
        log.info("Published VIP/VVIP check-in via SSE for organizer {} (event={}, kind={})",
                event.organizerId(), event.eventId(), event.kind());
    }

    @Scheduled(fixedRate = 15_000)
    public void sseHeartbeat() {
        sseHub.heartbeat();
    }
}

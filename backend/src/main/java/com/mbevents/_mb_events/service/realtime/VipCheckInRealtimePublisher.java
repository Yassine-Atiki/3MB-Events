package com.mbevents._mb_events.service.realtime;

import com.mbevents._mb_events.dto.response.realtime.VipCheckInNotification;
import com.mbevents._mb_events.event.VipCheckInOccurredEvent;
import com.mbevents._mb_events.security.StompAuthChannelInterceptor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class VipCheckInRealtimePublisher {

    private final SimpMessagingTemplate messagingTemplate;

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
        String destination = StompAuthChannelInterceptor.ORGANIZER_TOPIC_PREFIX
                + event.organizerId()
                + StompAuthChannelInterceptor.VIP_CHECKINS_SUFFIX;
        messagingTemplate.convertAndSend(destination, payload);
        log.info("Published VIP/VVIP check-in to {} (event={}, kind={})",
                destination, event.eventId(), event.kind());
    }
}

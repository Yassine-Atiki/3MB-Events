package com.mbevents._mb_events.mapper;

import com.mbevents._mb_events.dto.response.refund.RefundResponse;
import com.mbevents._mb_events.entity.Registration;
import com.mbevents._mb_events.entity.RefundRequest;
import org.springframework.stereotype.Component;

@Component
public class RefundMapper {

    public RefundResponse toResponse(RefundRequest refundRequest) {
        if (refundRequest == null) {
            return null;
        }
        Registration registration = refundRequest.getRegistration();
        return RefundResponse.builder()
                .id(refundRequest.getId().toString())
                .registrationId(registration.getId().toString())
                .eventId(refundRequest.getEvent().getId().toString())
                .amount(refundRequest.getAmount())
                .currency(refundRequest.getCurrency())
                .reason(refundRequest.getReason())
                .status(refundRequest.getStatus())
                .requestedAt(refundRequest.getRequestedAt())
                .processedAt(refundRequest.getProcessedAt())
                .adminNote(refundRequest.getAdminNote())
                .participantFirstName(registration.getParticipantFirstName())
                .participantLastName(registration.getParticipantLastName())
                .participantEmail(registration.getParticipantEmail())
                .build();
    }
}

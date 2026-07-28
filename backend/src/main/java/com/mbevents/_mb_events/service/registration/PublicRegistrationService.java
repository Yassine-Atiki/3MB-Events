package com.mbevents._mb_events.service.registration;

import com.mbevents._mb_events.dto.request.registration.PublicCreateRegistrationRequest;
import com.mbevents._mb_events.dto.response.registration.PublicRegistrationInfoResponse;
import com.mbevents._mb_events.dto.response.registration.PublicRegistrationResultResponse;
import com.mbevents._mb_events.dto.response.registration.RegistrationResponse;
import com.mbevents._mb_events.entity.Event;
import com.mbevents._mb_events.entity.PaymentIntent;
import com.mbevents._mb_events.entity.Registration;
import com.mbevents._mb_events.entity.TicketType;
import com.mbevents._mb_events.enums.PaymentIntentStatus;
import com.mbevents._mb_events.enums.RegistrationStatus;
import com.mbevents._mb_events.enums.TicketTypeKind;
import com.mbevents._mb_events.exception.ConflictException;
import com.mbevents._mb_events.exception.ResourceNotFoundException;
import com.mbevents._mb_events.exception.ValidationException;
import com.mbevents._mb_events.mapper.RegistrationMapper;
import com.mbevents._mb_events.mapper.TicketTypeMapper;
import com.mbevents._mb_events.repository.EventRepository;
import com.mbevents._mb_events.repository.PaymentIntentRepository;
import com.mbevents._mb_events.repository.RegistrationRepository;
import com.mbevents._mb_events.repository.TicketTypeRepository;
import com.mbevents._mb_events.service.payment.StripeCheckoutService;
import com.stripe.model.checkout.Session;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PublicRegistrationService {

    private static final EnumSet<RegistrationStatus> INACTIVE_STATUSES =
            EnumSet.of(RegistrationStatus.CANCELLED, RegistrationStatus.REFUNDED);

    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final TicketTypeRepository ticketTypeRepository;
    private final PaymentIntentRepository paymentIntentRepository;
    private final TicketTypeMapper ticketTypeMapper;
    private final RegistrationService registrationService;
    private final RegistrationMapper registrationMapper;
    private final StripeCheckoutService stripeCheckoutService;

    @Transactional(readOnly = true)
    public PublicRegistrationInfoResponse getByToken(String token) {
        Event event = findPublicEvent(token);
        List<TicketType> types = ticketTypeRepository.findByEventId(event.getId());
        return PublicRegistrationInfoResponse.builder()
                .eventId(event.getId().toString())
                .eventTitle(event.getTitle())
                .eventSlug(event.getSlug())
                .shortDescription(event.getShortDescription())
                .coverImageUrl(event.getCoverImageUrl())
                .startAt(event.getStartAt())
                .endAt(event.getEndAt())
                .city(event.getCity())
                .isFree(event.isFree())
                .ticketTypes(types.stream().map(ticketTypeMapper::toResponse).toList())
                .build();
    }

    @Transactional
    public PublicRegistrationResultResponse register(String token, PublicCreateRegistrationRequest request) {
        Event event = findPublicEvent(token);
        String email = request.getParticipantEmail() == null ? "" : request.getParticipantEmail().trim();
        TicketType ticketType = resolveTicketType(event, request.getTicketTypeId());

        if (StringUtils.hasText(email)) {
            Registration existingPending = registrationRepository
                    .findByEvent_IdAndParticipantEmailIgnoreCaseAndStatus(
                            event.getId(), email, RegistrationStatus.PENDING)
                    .orElse(null);
            if (existingPending != null) {
                return startCheckout(existingPending, token.trim());
            }
            if (registrationRepository.existsByEvent_IdAndParticipantEmailIgnoreCaseAndStatusNotIn(
                    event.getId(), email, INACTIVE_STATUSES)) {
                throw new ConflictException(
                        "Vous êtes déjà inscrit à cet événement avec cet email.",
                        "ALREADY_REGISTERED");
            }
        }

        Registration registration = registrationService.createPublic(
                event,
                ticketType,
                request.getParticipantFirstName(),
                request.getParticipantLastName(),
                request.getParticipantEmail(),
                request.getParticipantPhone()
        );

        if (registration.getStatus() == RegistrationStatus.PENDING
                && registration.getTotalPrice() != null
                && registration.getTotalPrice().signum() > 0) {
            return startCheckout(registration, token.trim());
        }

        return toResult(registration, null);
    }

    private PublicRegistrationResultResponse startCheckout(Registration registration, String publicToken) {
        Session session = stripeCheckoutService.createCheckoutSession(registration, publicToken);
        PaymentIntent intent = PaymentIntent.builder()
                .registration(registration)
                .amount(registration.getTotalPrice())
                .currency(registration.getCurrency())
                .status(PaymentIntentStatus.REQUIRES_PAYMENT)
                .stripeCheckoutSessionId(session.getId())
                .clientSecret(session.getId())
                .build();
        paymentIntentRepository.save(intent);
        return toResult(registration, session.getUrl());
    }

    @Transactional
    public RegistrationResponse confirmCheckout(String token, String sessionId) {
        if (!StringUtils.hasText(sessionId)) {
            throw new ValidationException("session_id is required", "VALIDATION_ERROR");
        }
        Event event = findPublicEvent(token);
        Session session = stripeCheckoutService.retrieveSession(sessionId.trim());
        if (!stripeCheckoutService.isPaid(session)) {
            throw new ConflictException("Payment is not completed yet", "PAYMENT_INCOMPLETE");
        }

        PaymentIntent intent = paymentIntentRepository.findByStripeCheckoutSessionIdWithDetails(session.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment session not found"));

        Registration registration = intent.getRegistration();
        if (registration == null || registration.getEvent() == null
                || !registration.getEvent().getId().equals(event.getId())) {
            throw new ValidationException("Payment session does not match this registration link", "SESSION_MISMATCH");
        }

        String metadataRegistrationId = session.getMetadata() == null
                ? null
                : session.getMetadata().get("registrationId");
        if (StringUtils.hasText(metadataRegistrationId)
                && !metadataRegistrationId.equals(registration.getId().toString())) {
            throw new ValidationException("Payment session does not match this registration", "SESSION_MISMATCH");
        }

        if (intent.getStatus() != PaymentIntentStatus.SUCCEEDED) {
            intent.setStatus(PaymentIntentStatus.SUCCEEDED);
            paymentIntentRepository.save(intent);
        }

        Registration confirmed = registrationService.confirmPaidPublicRegistration(registration);
        return registrationMapper.toResponse(confirmed);
    }

    private PublicRegistrationResultResponse toResult(Registration registration, String checkoutUrl) {
        return PublicRegistrationResultResponse.builder()
                .id(registration.getId().toString())
                .eventId(registration.getEvent().getId().toString())
                .ticketTypeId(registration.getTicketType().getId().toString())
                .status(registration.getStatus())
                .source(registration.getSource())
                .quantity(registration.getQuantity())
                .totalPrice(registration.getTotalPrice())
                .currency(registration.getCurrency())
                .participantFirstName(registration.getParticipantFirstName())
                .participantLastName(registration.getParticipantLastName())
                .participantEmail(registration.getParticipantEmail())
                .participantPhone(registration.getParticipantPhone())
                .createdAt(registration.getCreatedAt())
                .updatedAt(registration.getUpdatedAt())
                .checkedInAt(registration.getCheckedInAt())
                .checkoutUrl(checkoutUrl)
                .build();
    }

    private Event findPublicEvent(String token) {
        if (!StringUtils.hasText(token)) {
            throw new ResourceNotFoundException("Registration link not found");
        }
        return eventRepository.findByPublicRegistrationTokenAndPublicRegistrationEnabledTrue(token.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Registration link not found"));
    }

    private TicketType resolveTicketType(Event event, String ticketTypeId) {
        if (StringUtils.hasText(ticketTypeId)) {
            TicketType ticketType = ticketTypeRepository.findById(parseUuid(ticketTypeId))
                    .orElseThrow(() -> new ResourceNotFoundException("Ticket type not found"));
            if (!ticketType.getEvent().getId().equals(event.getId())) {
                throw new ValidationException("Ticket type does not belong to this event", "VALIDATION_ERROR");
            }
            return ticketType;
        }

        List<TicketType> types = ticketTypeRepository.findByEventId(event.getId());
        return types.stream()
                .filter(t -> t.getKind() == TicketTypeKind.STANDARD)
                .findFirst()
                .or(() -> types.stream().findFirst())
                .orElseThrow(() -> new ValidationException(
                        "No ticket type available for this event", "NO_TICKET_TYPE"));
    }

    private UUID parseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ex) {
            throw new ResourceNotFoundException("Ticket type not found");
        }
    }
}

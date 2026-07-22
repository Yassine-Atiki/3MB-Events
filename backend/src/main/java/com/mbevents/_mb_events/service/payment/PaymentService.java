package com.mbevents._mb_events.service.payment;

import com.mbevents._mb_events.dto.request.payment.CreatePaymentIntentRequest;
import com.mbevents._mb_events.dto.response.payment.PaymentIntentResponse;
import com.mbevents._mb_events.entity.PaymentIntent;
import com.mbevents._mb_events.entity.Registration;
import com.mbevents._mb_events.entity.TicketType;
import com.mbevents._mb_events.enums.PaymentIntentStatus;
import com.mbevents._mb_events.enums.RegistrationStatus;
import com.mbevents._mb_events.exception.ForbiddenException;
import com.mbevents._mb_events.exception.ResourceNotFoundException;
import com.mbevents._mb_events.mapper.PaymentIntentMapper;
import com.mbevents._mb_events.repository.PaymentIntentRepository;
import com.mbevents._mb_events.repository.RegistrationRepository;
import com.mbevents._mb_events.repository.TicketTypeRepository;
import com.mbevents._mb_events.security.OwnershipGuard;
import com.mbevents._mb_events.service.ticket.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentIntentRepository paymentIntentRepository;
    private final RegistrationRepository registrationRepository;
    private final TicketTypeRepository ticketTypeRepository;
    private final TicketService ticketService;
    private final PaymentIntentMapper paymentIntentMapper;
    private final OwnershipGuard ownershipGuard;

    @Transactional
    public PaymentIntentResponse createIntent(CreatePaymentIntentRequest request) {
        Registration registration = loadRegistration(request.getRegistrationId());
        requireRegistrationAccess(registration);

        PaymentIntent intent = PaymentIntent.builder()
                .registration(registration)
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .status(PaymentIntentStatus.REQUIRES_PAYMENT)
                .build();
        intent = paymentIntentRepository.save(intent);

        intent.setClientSecret("mock_secret_" + intent.getId());
        intent = paymentIntentRepository.save(intent);

        return paymentIntentMapper.toResponse(intent);
    }

    public PaymentIntentResponse getById(String id) {
        PaymentIntent intent = loadIntent(id);
        requireRegistrationAccess(intent.getRegistration());
        return paymentIntentMapper.toResponse(intent);
    }

    @Transactional
    public PaymentIntentResponse confirm(String id) {
        PaymentIntent intent = loadIntent(id);
        Registration registration = intent.getRegistration();
        requireRegistrationAccess(registration);

        intent.setStatus(PaymentIntentStatus.SUCCEEDED);
        intent = paymentIntentRepository.save(intent);

        registration.setStatus(RegistrationStatus.CONFIRMED);
        registration = registrationRepository.save(registration);

        ticketService.issueTicketsForRegistration(registration);

        TicketType ticketType = registration.getTicketType();
        ticketType.setQuantitySold(ticketType.getQuantitySold() + registration.getQuantity());
        ticketTypeRepository.save(ticketType);

        return paymentIntentMapper.toResponse(intent);
    }

    private void requireRegistrationAccess(Registration registration) {
        if (!ownershipGuard.isOrganizerOrAdmin()) {
            throw new ForbiddenException("Organizer or admin access required", "FORBIDDEN");
        }
        ownershipGuard.requireEventReadAccess(registration.getEvent());
    }

    private Registration loadRegistration(String id) {
        UUID uuid = parseUuid(id, "Registration");
        return registrationRepository.findById(uuid)
                .orElseThrow(() -> new ResourceNotFoundException("Registration not found"));
    }

    private PaymentIntent loadIntent(String id) {
        UUID uuid = parseUuid(id, "Payment intent");
        return paymentIntentRepository.findById(uuid)
                .orElseThrow(() -> new ResourceNotFoundException("Payment intent not found"));
    }

    private UUID parseUuid(String value, String label) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ex) {
            throw new ResourceNotFoundException(label + " not found");
        }
    }
}

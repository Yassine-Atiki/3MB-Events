package com.mbevents._mb_events.service.registration;

import com.mbevents._mb_events.dto.request.registration.ChangeRegistrationStatusRequest;
import com.mbevents._mb_events.dto.request.registration.ChangeRegistrationTicketTypeRequest;
import com.mbevents._mb_events.dto.request.registration.CreateRegistrationRequest;
import com.mbevents._mb_events.dto.request.registration.RegistrationSearchParams;
import com.mbevents._mb_events.dto.response.common.PageResponse;
import com.mbevents._mb_events.dto.response.registration.RegistrationResponse;
import com.mbevents._mb_events.entity.Event;
import com.mbevents._mb_events.entity.PaymentIntent;
import com.mbevents._mb_events.entity.Registration;
import com.mbevents._mb_events.entity.Ticket;
import com.mbevents._mb_events.entity.TicketType;
import com.mbevents._mb_events.enums.PaymentIntentStatus;
import com.mbevents._mb_events.enums.RegistrationSource;
import com.mbevents._mb_events.enums.RegistrationStatus;
import com.mbevents._mb_events.exception.ConflictException;
import com.mbevents._mb_events.exception.ForbiddenException;
import com.mbevents._mb_events.exception.ResourceNotFoundException;
import com.mbevents._mb_events.exception.ValidationException;
import com.mbevents._mb_events.mapper.RegistrationMapper;
import com.mbevents._mb_events.repository.EventRepository;
import com.mbevents._mb_events.repository.PaymentIntentRepository;
import com.mbevents._mb_events.repository.RegistrationRepository;
import com.mbevents._mb_events.repository.TicketRepository;
import com.mbevents._mb_events.repository.TicketTypeRepository;
import com.mbevents._mb_events.security.OwnershipGuard;
import com.mbevents._mb_events.service.admin.AdminService;
import com.mbevents._mb_events.service.ticket.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    /** Business rule: one participant (email) = one registration = one ticket. */
    private static final int REGISTRATION_QUANTITY = 1;
    private static final EnumSet<RegistrationStatus> INACTIVE_STATUSES =
            EnumSet.of(RegistrationStatus.CANCELLED);

    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final TicketTypeRepository ticketTypeRepository;
    private final TicketRepository ticketRepository;
    private final PaymentIntentRepository paymentIntentRepository;
    private final RegistrationMapper registrationMapper;
    private final OwnershipGuard ownershipGuard;
    private final TicketService ticketService;
    private final AdminService adminService;

    public PageResponse<RegistrationResponse> search(RegistrationSearchParams params) {
        if (!ownershipGuard.isOrganizerOrAdmin()) {
            throw new ForbiddenException("Organizer or admin access required", "FORBIDDEN");
        }
        boolean admin = ownershipGuard.isAdmin();
        UUID currentUserId = ownershipGuard.currentUserId();

        Specification<Registration> spec = (root, query, cb) -> cb.conjunction();
        if (params.getEventId() != null) {
            UUID eventId = parseUuid(params.getEventId(), "Event");
            spec = spec.and((root, query, cb) -> cb.equal(root.get("event").get("id"), eventId));
        }
        if (StringUtils.hasText(params.getParticipantEmail())) {
            String email = params.getParticipantEmail().trim().toLowerCase();
            spec = spec.and((root, query, cb) ->
                    cb.equal(cb.lower(root.get("participantEmail")), email));
        }
        if (StringUtils.hasText(params.getQuery())) {
            String q = "%" + params.getQuery().trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> {
                var fullName = cb.lower(cb.concat(
                        cb.concat(root.get("participantFirstName"), " "),
                        root.get("participantLastName")));
                return cb.or(
                        cb.like(cb.lower(root.get("participantFirstName")), q),
                        cb.like(cb.lower(root.get("participantLastName")), q),
                        cb.like(cb.lower(root.get("participantEmail")), q),
                        cb.like(fullName, q)
                );
            });
        }
        if (params.getStatus() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), params.getStatus()));
        }
        if (!admin) {
            UUID orgId = ownershipGuard.currentOrganizationId();
            if (orgId != null) {
                spec = spec.and((root, query, cb) ->
                        cb.equal(root.get("event").get("organizer").get("organizationEntity").get("id"), orgId));
            } else {
                spec = spec.and((root, query, cb) ->
                        cb.equal(root.get("event").get("organizer").get("id"), currentUserId));
            }
        }

        Pageable pageable = buildPageable(params.getPage(), params.getSize(), params.getSort());
        Page<Registration> page = registrationRepository.findAll(spec, pageable);
        return PageResponse.from(page.map(registrationMapper::toResponse));
    }

    public RegistrationResponse getById(String id) {
        Registration registration = loadRegistration(id);
        requireOrganizerAccess(registration.getEvent());
        return registrationMapper.toResponse(registration);
    }

    @Transactional
    public RegistrationResponse create(CreateRegistrationRequest request) {
        if (!ownershipGuard.isOrganizerOrAdmin()) {
            throw new ForbiddenException("Organizer or admin access required", "FORBIDDEN");
        }

        Event event = eventRepository.findById(parseUuid(request.getEventId(), "Event"))
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        ownershipGuard.requireEventReadAccess(event);

        TicketType ticketType = ticketTypeRepository.findById(parseUuid(request.getTicketTypeId(), "Ticket type"))
                .orElseThrow(() -> new ResourceNotFoundException("Ticket type not found"));

        if (!ticketType.getEvent().getId().equals(event.getId())) {
            throw new ValidationException("Ticket type does not belong to the given event", "VALIDATION_ERROR");
        }

        requireUniqueActiveEmail(event.getId(), request.getParticipantEmail());

        RegistrationSource source = request.getSource() == RegistrationSource.IMPORT
                ? RegistrationSource.IMPORT
                : RegistrationSource.MANUAL;

        int quantity = REGISTRATION_QUANTITY;
        if (ticketType.getQuantitySold() + quantity > ticketType.getQuantityTotal()) {
            throw new ConflictException("Ticket type is sold out", "SOLD_OUT");
        }

        BigDecimal totalPrice = BigDecimal.ZERO;

        Registration registration = Registration.builder()
                .event(event)
                .participantFirstName(request.getParticipantFirstName().trim())
                .participantLastName(request.getParticipantLastName().trim())
                .participantEmail(request.getParticipantEmail().trim().toLowerCase())
                .participantPhone(StringUtils.hasText(request.getParticipantPhone())
                        ? request.getParticipantPhone().trim() : null)
                .ticketType(ticketType)
                .status(RegistrationStatus.CONFIRMED)
                .source(source)
                .quantity(quantity)
                .totalPrice(totalPrice)
                .currency(ticketType.getCurrency())
                .build();
        registration = registrationRepository.save(registration);

        ticketService.issueTicketsForRegistration(registration);
        ticketType.setQuantitySold(ticketType.getQuantitySold() + quantity);
        ticketTypeRepository.save(ticketType);
        adminService.log(ownershipGuard.currentUserEntity(), "REGISTRATION_CREATED", "Registration",
                registration.getId().toString(),
                Map.of(
                        "eventId", event.getId().toString(),
                        "eventTitle", event.getTitle(),
                        "participantEmail", registration.getParticipantEmail(),
                        "source", source.name().toLowerCase()
                ));

        return registrationMapper.toResponse(registration);
    }

    @Transactional
    public RegistrationResponse cancel(String id) {
        Registration registration = loadRegistration(id);
        requireOrganizerAccess(registration.getEvent());
        RegistrationStatus previous = registration.getStatus();
        registration.setStatus(RegistrationStatus.CANCELLED);
        registration = registrationRepository.save(registration);
        ticketService.cancelTicketsForRegistration(registration);
        if (holdsReservedCapacity(previous)) {
            releaseSoldCapacity(registration);
        }
        adminService.log(ownershipGuard.currentUserEntity(), "REGISTRATION_CANCELLED", "Registration",
                registration.getId().toString(),
                Map.of(
                        "eventId", registration.getEvent().getId().toString(),
                        "eventTitle", registration.getEvent().getTitle(),
                        "participantEmail", registration.getParticipantEmail()
                ));
        return registrationMapper.toResponse(registration);
    }

    @Transactional
    public RegistrationResponse checkIn(String id) {
        Registration registration = loadRegistration(id);
        requireOrganizerAccess(registration.getEvent());
        registration.setStatus(RegistrationStatus.ATTENDED);
        registration.setCheckedInAt(Instant.now());
        registration = registrationRepository.save(registration);
        adminService.log(ownershipGuard.currentUserEntity(), "REGISTRATION_CHECKED_IN", "Registration",
                registration.getId().toString(),
                Map.of(
                        "eventId", registration.getEvent().getId().toString(),
                        "eventTitle", registration.getEvent().getTitle(),
                        "participantEmail", registration.getParticipantEmail()
                ));
        return registrationMapper.toResponse(registration);
    }

    @Transactional
    public RegistrationResponse changeStatus(String id, ChangeRegistrationStatusRequest request) {
        Registration registration = loadRegistration(id);
        requireOrganizerAccess(registration.getEvent());
        RegistrationStatus previous = registration.getStatus();
        registration.setStatus(request.getStatus());
        registration = registrationRepository.save(registration);
        if (request.getStatus() == RegistrationStatus.CANCELLED
                && previous != RegistrationStatus.CANCELLED) {
            ticketService.cancelTicketsForRegistration(registration);
            if (holdsReservedCapacity(previous)) {
                releaseSoldCapacity(registration);
            }
        }
        adminService.log(ownershipGuard.currentUserEntity(), "REGISTRATION_STATUS_CHANGED", "Registration",
                registration.getId().toString(),
                Map.of(
                        "eventId", registration.getEvent().getId().toString(),
                        "participantEmail", registration.getParticipantEmail(),
                        "from", previous.name(),
                        "to", registration.getStatus().name()
                ));
        return registrationMapper.toResponse(registration);
    }

    @Transactional
    public RegistrationResponse changeTicketType(String id, ChangeRegistrationTicketTypeRequest request) {
        Registration registration = loadRegistration(id);
        requireOrganizerAccess(registration.getEvent());

        if (registration.getStatus() == RegistrationStatus.CANCELLED) {
            throw new ValidationException(
                    "Cannot change ticket type for a cancelled registration",
                    "INVALID_STATUS");
        }

        TicketType newType = ticketTypeRepository.findById(parseUuid(request.getTicketTypeId(), "Ticket type"))
                .orElseThrow(() -> new ResourceNotFoundException("Ticket type not found"));

        if (!newType.getEvent().getId().equals(registration.getEvent().getId())) {
            throw new ValidationException("Ticket type does not belong to the given event", "VALIDATION_ERROR");
        }

        TicketType oldType = registration.getTicketType();
        if (oldType.getId().equals(newType.getId())) {
            return registrationMapper.toResponse(registration);
        }

        int quantity = registration.getQuantity();
        if (newType.getQuantitySold() + quantity > newType.getQuantityTotal()) {
            throw new ConflictException("Ticket type is sold out", "SOLD_OUT");
        }

        oldType.setQuantitySold(Math.max(0, oldType.getQuantitySold() - quantity));
        newType.setQuantitySold(newType.getQuantitySold() + quantity);
        ticketTypeRepository.save(oldType);
        ticketTypeRepository.save(newType);

        registration.setTicketType(newType);
        if (registration.getSource() == RegistrationSource.MANUAL
                || registration.getSource() == RegistrationSource.IMPORT) {
            registration.setTotalPrice(BigDecimal.ZERO);
        } else {
            registration.setTotalPrice(newType.getPrice().multiply(BigDecimal.valueOf(quantity)));
        }
        registration.setCurrency(newType.getCurrency());
        registration = registrationRepository.save(registration);

        List<Ticket> tickets = ticketRepository.findByRegistrationId(registration.getId());
        for (Ticket ticket : tickets) {
            ticket.setTicketType(newType);
        }
        if (!tickets.isEmpty()) {
            ticketRepository.saveAll(tickets);
        }
        adminService.log(ownershipGuard.currentUserEntity(), "REGISTRATION_TICKET_TYPE_CHANGED", "Registration",
                registration.getId().toString(),
                Map.of(
                        "eventId", registration.getEvent().getId().toString(),
                        "participantEmail", registration.getParticipantEmail(),
                        "fromTicketTypeId", oldType.getId().toString(),
                        "toTicketTypeId", newType.getId().toString()
                ));

        return registrationMapper.toResponse(registration);
    }

    @Transactional
    public void delete(String id) {
        Registration registration = loadRegistration(id);
        requireOrganizerAccess(registration.getEvent());

        String participantEmail = registration.getParticipantEmail();
        String eventId = registration.getEvent().getId().toString();
        String eventTitle = registration.getEvent().getTitle();
        int quantity = registration.getQuantity();
        TicketType ticketType = registration.getTicketType();

        RegistrationStatus statusBeforeDelete = registration.getStatus();
        paymentIntentRepository.deleteByRegistrationId(registration.getId());
        ticketRepository.deleteByRegistrationId(registration.getId());

        // Only release if the row still held a seat (cancel already released CANCELLED ones).
        if (ticketType != null && holdsReservedCapacity(statusBeforeDelete)) {
            ticketType.setQuantitySold(Math.max(0, ticketType.getQuantitySold() - quantity));
            ticketTypeRepository.save(ticketType);
        }

        registrationRepository.delete(registration);
        adminService.log(ownershipGuard.currentUserEntity(), "REGISTRATION_DELETED", "Registration",
                id,
                Map.of(
                        "eventId", eventId,
                        "eventTitle", eventTitle,
                        "participantEmail", participantEmail
                ));
    }

    /**
     * Guest self-registration via public event token (no auth).
     * Free tickets → CONFIRMED + tickets issued.
     * Paid tickets → PENDING (capacity reserved) until Stripe Checkout succeeds.
     */
    @Transactional
    public Registration createPublic(
            Event event,
            TicketType ticketType,
            String firstName,
            String lastName,
            String email,
            String phone
    ) {
        requireUniqueActiveEmail(event.getId(), email);

        int resolvedQuantity = REGISTRATION_QUANTITY;
        if (ticketType.getQuantitySold() + resolvedQuantity > ticketType.getQuantityTotal()) {
            throw new ConflictException("Ticket type is sold out", "SOLD_OUT");
        }

        BigDecimal totalPrice = ticketType.getPrice().multiply(BigDecimal.valueOf(resolvedQuantity));
        boolean requiresPayment = totalPrice.signum() > 0;
        RegistrationStatus status = requiresPayment
                ? RegistrationStatus.PENDING
                : RegistrationStatus.CONFIRMED;

        Registration registration = Registration.builder()
                .event(event)
                .participantFirstName(firstName.trim())
                .participantLastName(lastName.trim())
                .participantEmail(email.trim().toLowerCase())
                .participantPhone(StringUtils.hasText(phone) ? phone.trim() : null)
                .ticketType(ticketType)
                .status(status)
                .source(RegistrationSource.PUBLIC)
                .quantity(resolvedQuantity)
                .totalPrice(totalPrice)
                .currency(ticketType.getCurrency())
                .build();
        registration = registrationRepository.save(registration);

        // Reserve capacity immediately (released if PENDING expires unpaid).
        ticketType.setQuantitySold(ticketType.getQuantitySold() + resolvedQuantity);
        ticketTypeRepository.save(ticketType);

        if (!requiresPayment) {
            ticketService.issueTicketsForRegistration(registration);
        }

        adminService.log(event.getOrganizer(), "PUBLIC_REGISTRATION_CREATED", "Registration",
                registration.getId().toString(),
                Map.of(
                        "eventId", event.getId().toString(),
                        "eventTitle", event.getTitle(),
                        "participantEmail", registration.getParticipantEmail(),
                        "source", "public",
                        "status", status.name()
                ));

        return registration;
    }

    @Transactional
    public Registration confirmPaidPublicRegistration(Registration registration) {
        if (registration.getStatus() == RegistrationStatus.CONFIRMED
                || registration.getStatus() == RegistrationStatus.ATTENDED) {
            return registration;
        }
        if (registration.getStatus() != RegistrationStatus.PENDING) {
            throw new ConflictException(
                    "Registration cannot be confirmed from status " + registration.getStatus(),
                    "INVALID_STATUS"
            );
        }

        registration.setStatus(RegistrationStatus.CONFIRMED);
        registration = registrationRepository.save(registration);
        ticketService.issueTicketsForRegistration(registration);

        adminService.log(registration.getEvent().getOrganizer(), "PUBLIC_REGISTRATION_PAID", "Registration",
                registration.getId().toString(),
                Map.of(
                        "eventId", registration.getEvent().getId().toString(),
                        "eventTitle", registration.getEvent().getTitle(),
                        "participantEmail", registration.getParticipantEmail()
                ));
        return registration;
    }

    @Transactional
    public void expirePendingPublicRegistration(UUID registrationId) {
        Registration registration = registrationRepository.findById(registrationId).orElse(null);
        if (registration == null || registration.getStatus() != RegistrationStatus.PENDING) {
            return;
        }

        registration.setStatus(RegistrationStatus.CANCELLED);
        registrationRepository.save(registration);

        TicketType ticketType = registration.getTicketType();
        if (ticketType != null) {
            ticketType.setQuantitySold(Math.max(0, ticketType.getQuantitySold() - registration.getQuantity()));
            ticketTypeRepository.save(ticketType);
        }

        List<PaymentIntent> intents = paymentIntentRepository.findByRegistrationId(registration.getId());
        for (PaymentIntent intent : intents) {
            if (intent.getStatus() == PaymentIntentStatus.REQUIRES_PAYMENT
                    || intent.getStatus() == PaymentIntentStatus.PROCESSING) {
                intent.setStatus(PaymentIntentStatus.CANCELLED);
                paymentIntentRepository.save(intent);
            }
        }
    }

    private void requireUniqueActiveEmail(UUID eventId, String email) {
        if (StringUtils.hasText(email)
                && registrationRepository.existsByEvent_IdAndParticipantEmailIgnoreCaseAndStatusNotIn(
                        eventId, email, INACTIVE_STATUSES)) {
            throw new ConflictException(
                    "Ce participant est déjà inscrit à cet événement avec cet email.",
                    "ALREADY_REGISTERED");
        }
    }

    /** Statuses that already incremented ticket_type.quantity_sold (reserved or sold seats). */
    private static boolean holdsReservedCapacity(RegistrationStatus status) {
        return status == RegistrationStatus.CONFIRMED
                || status == RegistrationStatus.ATTENDED
                || status == RegistrationStatus.PENDING;
    }

    private void releaseSoldCapacity(Registration registration) {
        TicketType ticketType = registration.getTicketType();
        if (ticketType == null) {
            return;
        }
        int quantity = registration.getQuantity() == null ? 0 : registration.getQuantity();
        if (quantity <= 0) {
            return;
        }
        ticketType.setQuantitySold(Math.max(0, ticketType.getQuantitySold() - quantity));
        ticketTypeRepository.save(ticketType);
    }

    private void requireOrganizerAccess(Event event) {
        if (!ownershipGuard.isOrganizerOrAdmin()) {
            throw new ForbiddenException("Organizer or admin access required", "FORBIDDEN");
        }
        ownershipGuard.requireEventReadAccess(event);
    }

    private Registration loadRegistration(String id) {
        UUID uuid = parseUuid(id, "Registration");
        return registrationRepository.findById(uuid)
                .orElseThrow(() -> new ResourceNotFoundException("Registration not found"));
    }

    private UUID parseUuid(String value, String label) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ex) {
            throw new ResourceNotFoundException(label + " not found");
        }
    }

    private Pageable buildPageable(Integer page, Integer size, String sort) {
        int pageNumber = (page == null || page < 0) ? 0 : page;
        int pageSize = (size == null || size <= 0) ? 20 : size;
        if (sort == null || sort.isBlank()) {
            return PageRequest.of(pageNumber, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        }
        String[] parts = sort.split(",");
        String property = parts[0].trim();
        Sort.Direction direction = parts.length > 1 && "asc".equalsIgnoreCase(parts[1].trim())
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        return PageRequest.of(pageNumber, pageSize, Sort.by(direction, property));
    }
}

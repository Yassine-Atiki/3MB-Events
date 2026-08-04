package com.mbevents._mb_events.service.ticket;

import com.mbevents._mb_events.dto.request.ticket.ValidateTicketRequest;
import com.mbevents._mb_events.dto.response.ticket.EventScanStatsResponse;
import com.mbevents._mb_events.dto.response.ticket.TicketInfoResponse;
import com.mbevents._mb_events.dto.response.ticket.TicketResponse;
import com.mbevents._mb_events.entity.Event;
import com.mbevents._mb_events.entity.Registration;
import com.mbevents._mb_events.entity.Ticket;
import com.mbevents._mb_events.enums.RegistrationStatus;
import com.mbevents._mb_events.enums.TicketStatus;
import com.mbevents._mb_events.enums.TicketTypeKind;
import com.mbevents._mb_events.event.VipCheckInOccurredEvent;
import com.mbevents._mb_events.exception.ConflictException;
import com.mbevents._mb_events.exception.ForbiddenException;
import com.mbevents._mb_events.exception.ResourceNotFoundException;
import com.mbevents._mb_events.exception.ValidationException;
import com.mbevents._mb_events.mapper.TicketMapper;
import com.mbevents._mb_events.repository.EventRepository;
import com.mbevents._mb_events.repository.RegistrationRepository;
import com.mbevents._mb_events.repository.TicketRepository;
import com.mbevents._mb_events.repository.TicketTypeRepository;
import com.mbevents._mb_events.security.OwnershipGuard;
import com.mbevents._mb_events.service.host.HostService;
import com.mbevents._mb_events.util.QrCodeGenerator;
import com.mbevents._mb_events.util.QrCodePayloadParser;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TicketService {

    public static final String MODE_PARTICIPANT_VIEW = "PARTICIPANT_VIEW";
    public static final String MODE_ORGANIZER_VIEW = "ORGANIZER_VIEW";

    private final TicketRepository ticketRepository;
    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final TicketTypeRepository ticketTypeRepository;
    private final QrCodeGenerator qrCodeGenerator;
    private final QrCodePayloadParser qrCodePayloadParser;
    private final TicketMapper ticketMapper;
    private final OwnershipGuard ownershipGuard;
    private final HostService hostService;
    private final ApplicationEventPublisher eventPublisher;

    public TicketResponse getById(String id) {
        Ticket ticket = loadTicket(id);
        requireOrganizerAccess(ticket);
        return ticketMapper.toResponse(ticket);
    }

    /**
     * Read-only ticket lookup (never marks USED). May persist EXPIRED lazily after event end.
     * Role is inferred from the JWT when present:
     * - ORGANIZER/ADMIN with event access → ORGANIZER_VIEW (preview only, canValidate=true)
     * - anonymous / no access → PARTICIPANT_VIEW
     * {@code eventId} is required to prevent looking up a ticket outside the intended event context.
     */
    @Transactional
    public TicketInfoResponse getInfo(String rawQrCode, String eventId) {
        if (!StringUtils.hasText(eventId)) {
            throw new ValidationException("Event id is required", "EVENT_REQUIRED");
        }

        String qrCode = qrCodePayloadParser.extractQrCode(rawQrCode);
        if (!StringUtils.hasText(qrCode)) {
            throw new ValidationException("QR code is required", "INVALID_TICKET");
        }

        Ticket ticket = ticketRepository.findByQrCode(qrCode)
                .orElseThrow(() -> new ValidationException("Invalid ticket", "INVALID_TICKET"));

        requireTicketBelongsToEvent(ticket, eventId);
        expireIfPastEventEnd(ticket);

        Event event = ticket.getEvent();
        boolean organizerView = ownershipGuard.isAuthenticated()
                && ownershipGuard.isOrganizerOrAdmin()
                && ownershipGuard.hasEventReadAccess(event);
        boolean hostView = ownershipGuard.isAuthenticated()
                && ownershipGuard.isHost()
                && hostService.hasActiveAssignment(ownershipGuard.currentUserId(), event.getId());

        Registration registration = ticket.getRegistration();
        String ticketTypeName = ticket.getTicketType() != null ? ticket.getTicketType().getName() : null;

        if (organizerView || hostView) {
            return TicketInfoResponse.builder()
                    .mode(MODE_ORGANIZER_VIEW)
                    .eventId(event.getId().toString())
                    .eventTitle(event.getTitle())
                    .city(event.getCity())
                    .ticketId(ticket.getId().toString())
                    .participantFirstName(registration.getParticipantFirstName())
                    .participantLastName(registration.getParticipantLastName())
                    .participantEmail(registration.getParticipantEmail())
                    .ticketTypeName(ticketTypeName)
                    .status(ticket.getStatus())
                    .issuedAt(ticket.getIssuedAt())
                    .usedAt(ticket.getUsedAt())
                    .eventStartAt(event.getStartAt())
                    .eventEndAt(event.getEndAt())
                    .canValidate(ticket.getStatus() == TicketStatus.VALID)
                    .message(statusMessageForOrganizer(ticket.getStatus()))
                    .build();
        }

        return TicketInfoResponse.builder()
                .mode(MODE_PARTICIPANT_VIEW)
                .eventId(event.getId().toString())
                .eventTitle(event.getTitle())
                .city(event.getCity())
                .ticketId(ticket.getId().toString())
                .participantFirstName(registration.getParticipantFirstName())
                .participantLastName(registration.getParticipantLastName())
                .participantEmail(maskEmail(registration.getParticipantEmail()))
                .ticketTypeName(ticketTypeName)
                .status(ticket.getStatus())
                .issuedAt(ticket.getIssuedAt())
                .usedAt(null)
                .eventStartAt(event.getStartAt())
                .eventEndAt(event.getEndAt())
                .canValidate(false)
                .message(statusMessageForParticipant(ticket.getStatus()))
                .build();
    }

    @Transactional(readOnly = true)
    public EventScanStatsResponse getScanStats(UUID eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        if (ownershipGuard.isHost()) {
            hostService.requireHostAssignedToEvent(event);
        } else {
            ownershipGuard.requireEventReadAccess(event);
        }
        return buildScanStats(event);
    }

    /**
     * Host-only door stats (assignment checked). Same payload as {@link #getScanStats(UUID)}.
     */
    @Transactional(readOnly = true)
    public EventScanStatsResponse getScanStatsForCurrentHost(UUID eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        hostService.requireHostAssignedToEvent(event);
        return buildScanStats(event);
    }

    public EventScanStatsResponse buildScanStats(Event event) {
        UUID eventId = event.getId();
        long scanned = ticketRepository.countByEvent_IdAndStatus(eventId, TicketStatus.USED);
        long registeredCount = ticketRepository.countByEvent_Id(eventId);
        // Align with organizer web: occupied seats = sum of ticket-type quantitySold.
        long issued = ticketTypeRepository.sumQuantitySoldByEventId(eventId);
        int capacity = event.getCapacity() != null ? event.getCapacity() : 0;
        double occupancyRate = capacity <= 0 ? 0.0 : (double) issued / (double) capacity;
        return EventScanStatsResponse.builder()
                .eventId(eventId.toString())
                .scanned(scanned)
                .issued(issued)
                .capacity(capacity)
                .registeredQuantity(issued)
                .registeredCount(registeredCount)
                .occupancyRate(occupancyRate)
                .build();
    }

    /**
     * Organizer/admin door validation: marks ticket USED.
     * Requires {@code eventId} matching the ticket's event (URL/scan context).
     */
    @Transactional
    public TicketResponse validate(ValidateTicketRequest request) {
        if (!ownershipGuard.isHostOrOrganizerOrAdmin()) {
            throw new ForbiddenException("Organizer, host or admin access required", "FORBIDDEN");
        }
        if (!StringUtils.hasText(request.getEventId())) {
            throw new ValidationException("Event id is required", "EVENT_REQUIRED");
        }

        String qrCode = qrCodePayloadParser.extractQrCode(request.getQrCode());
        Ticket ticket = ticketRepository.findByQrCode(qrCode)
                .orElseThrow(() -> new ValidationException("Invalid ticket", "INVALID_TICKET"));

        requireTicketBelongsToEvent(ticket, request.getEventId());
        if (ownershipGuard.isHost()) {
            hostService.requireHostCanScanEvent(ticket.getEvent());
        } else {
            ownershipGuard.requireEventReadAccess(ticket.getEvent());
        }
        expireIfPastEventEnd(ticket);

        if (ticket.getStatus() == TicketStatus.USED) {
            throw new ConflictException("Ticket has already been scanned", "ALREADY_SCANNED");
        }
        if (ticket.getStatus() == TicketStatus.EXPIRED) {
            throw new ValidationException("Ticket has expired", "TICKET_EXPIRED");
        }
        if (ticket.getStatus() == TicketStatus.CANCELLED) {
            throw new ValidationException("Ticket has been cancelled", "TICKET_CANCELLED");
        }
        if (ticket.getStatus() != TicketStatus.VALID) {
            throw new ValidationException("Ticket is not valid", "INVALID_TICKET");
        }

        ticket.setStatus(TicketStatus.USED);
        ticket.setUsedAt(Instant.now());
        ticket = ticketRepository.save(ticket);

        Registration registration = ticket.getRegistration();
        if (registration != null && registration.getCheckedInAt() == null) {
            registration.setCheckedInAt(Instant.now());
            if (registration.getStatus() == RegistrationStatus.CONFIRMED
                    || registration.getStatus() == RegistrationStatus.WAITLIST) {
                registration.setStatus(RegistrationStatus.ATTENDED);
            }
            registrationRepository.save(registration);
        }

        publishVipCheckInIfNeeded(ticket);

        return ticketMapper.toResponse(ticket);
    }

    private void publishVipCheckInIfNeeded(Ticket ticket) {
        var ticketType = ticket.getTicketType();
        if (ticketType == null) {
            return;
        }
        TicketTypeKind kind = ticketType.getKind();
        if (kind != TicketTypeKind.VIP && kind != TicketTypeKind.VVIP) {
            return;
        }

        Event event = ticket.getEvent();
        if (event == null || event.getOrganizer() == null) {
            return;
        }

        Registration registration = ticket.getRegistration();
        String firstName = registration != null ? registration.getParticipantFirstName() : "";
        String lastName = registration != null ? registration.getParticipantLastName() : "";

        eventPublisher.publishEvent(new VipCheckInOccurredEvent(
                event.getOrganizer().getId(),
                event.getId(),
                event.getTitle(),
                firstName != null ? firstName : "",
                lastName != null ? lastName : "",
                ticketType.getName(),
                kind,
                ticket.getUsedAt() != null ? ticket.getUsedAt() : Instant.now()
        ));
    }

    /**
     * Invalidate scannable tickets for a cancelled registration.
     * Leaves USED / already CANCELLED tickets unchanged.
     */
    @Transactional
    public void cancelTicketsForRegistration(Registration registration) {
        List<Ticket> tickets = ticketRepository.findByRegistrationId(registration.getId());
        boolean changed = false;
        for (Ticket ticket : tickets) {
            if (ticket.getStatus() == TicketStatus.VALID || ticket.getStatus() == TicketStatus.EXPIRED) {
                ticket.setStatus(TicketStatus.CANCELLED);
                changed = true;
            }
        }
        if (changed) {
            ticketRepository.saveAll(tickets);
        }
    }

    /**
     * Called when a registration is confirmed (manual add, public link, or payment),
     * to issue physical tickets with opaque access tokens + QR payloads.
     */
    @Transactional
    public List<Ticket> issueTicketsForRegistration(Registration registration) {
        List<Ticket> tickets = new ArrayList<>();
        for (int i = 0; i < registration.getQuantity(); i++) {
            String accessToken = UUID.randomUUID().toString().replace("-", "");
            String qrPayload = qrCodeGenerator.generatePayload(UUID.randomUUID());
            Ticket ticket = Ticket.builder()
                    .ticketType(registration.getTicketType())
                    .registration(registration)
                    .event(registration.getEvent())
                    .accessToken(accessToken)
                    .status(TicketStatus.VALID)
                    .qrCode(qrPayload)
                    .build();
            tickets.add(ticketRepository.save(ticket));
        }
        return tickets;
    }

    /** Public deep-link encoding the opaque payload (for QR image rendering). */
    public String buildPublicTicketUrl(Ticket ticket) {
        return ticketMapper.toResponse(ticket).publicQrUrl();
    }

    /**
     * After event {@code endAt}, VALID tickets become EXPIRED (persisted lazily on access).
     */
    private void expireIfPastEventEnd(Ticket ticket) {
        if (ticket.getStatus() != TicketStatus.VALID) {
            return;
        }
        Event event = ticket.getEvent();
        Instant endAt = event.getEndAt();
        if (endAt != null && Instant.now().isAfter(endAt)) {
            ticket.setStatus(TicketStatus.EXPIRED);
            ticketRepository.save(ticket);
        }
    }

    private void requireTicketBelongsToEvent(Ticket ticket, String eventId) {
        UUID expected = parseUuid(eventId, "Event");
        if (!ticket.getEvent().getId().equals(expected)) {
            throw new ValidationException("Ticket does not belong to this event", "WRONG_EVENT");
        }
    }

    private void requireOrganizerAccess(Ticket ticket) {
        if (!ownershipGuard.isOrganizerOrAdmin()) {
            throw new ForbiddenException("Organizer or admin access required", "FORBIDDEN");
        }
        ownershipGuard.requireEventReadAccess(ticket.getEvent());
    }

    private Ticket loadTicket(String id) {
        UUID uuid = parseUuid(id, "Ticket");
        return ticketRepository.findById(uuid)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
    }

    private UUID parseUuid(String value) {
        return parseUuid(value, "Ticket");
    }

    private UUID parseUuid(String value, String label) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ex) {
            throw new ResourceNotFoundException(label + " not found");
        }
    }

    private String maskEmail(String email) {
        if (!StringUtils.hasText(email) || !email.contains("@")) {
            return email;
        }
        String[] parts = email.split("@", 2);
        String local = parts[0];
        String domain = parts[1];
        String visible = local.length() <= 1 ? local : local.substring(0, 1);
        return visible + "***@" + domain;
    }

    private String statusMessageForParticipant(TicketStatus status) {
        return switch (status) {
            case VALID -> "Votre billet est valide. Présentez-le à l'entrée.";
            case USED -> "Ce billet a déjà été utilisé pour entrer.";
            case CANCELLED -> "Ce billet a été annulé.";
            case EXPIRED -> "Ce billet a expiré.";
        };
    }

    private String statusMessageForOrganizer(TicketStatus status) {
        return switch (status) {
            case VALID -> "Billet valide — prêt à être scanné à l'entrée.";
            case USED -> "Billet déjà scanné.";
            case CANCELLED -> "Billet annulé — entrée refusée.";
            case EXPIRED -> "Billet expiré — entrée refusée.";
        };
    }
}

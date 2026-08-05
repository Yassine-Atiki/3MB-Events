package com.mbevents._mb_events.service.host;

import com.mbevents._mb_events.config.AppProperties;
import com.mbevents._mb_events.dto.request.host.ActivateHostRequest;
import com.mbevents._mb_events.dto.request.host.CreateHostRequest;
import com.mbevents._mb_events.dto.request.host.UpdateHostAssignmentsRequest;
import com.mbevents._mb_events.dto.request.host.UpdateHostRequest;
import com.mbevents._mb_events.dto.request.host.UpdateHostStatusRequest;
import com.mbevents._mb_events.dto.response.event.EventResponse;
import com.mbevents._mb_events.dto.response.host.HostActivationInfoResponse;
import com.mbevents._mb_events.dto.response.host.HostResponse;
import com.mbevents._mb_events.entity.Event;
import com.mbevents._mb_events.entity.EventHostAssignment;
import com.mbevents._mb_events.entity.HostActivationToken;
import com.mbevents._mb_events.entity.Organization;
import com.mbevents._mb_events.entity.User;
import com.mbevents._mb_events.enums.EventStatus;
import com.mbevents._mb_events.enums.TicketStatus;
import com.mbevents._mb_events.enums.UserRole;
import com.mbevents._mb_events.enums.UserStatus;
import com.mbevents._mb_events.exception.ConflictException;
import com.mbevents._mb_events.exception.ForbiddenException;
import com.mbevents._mb_events.exception.ResourceNotFoundException;
import com.mbevents._mb_events.exception.ValidationException;
import com.mbevents._mb_events.mapper.EventMapper;
import com.mbevents._mb_events.repository.AuditLogRepository;
import com.mbevents._mb_events.repository.EventHostAssignmentRepository;
import com.mbevents._mb_events.repository.EventRepository;
import com.mbevents._mb_events.repository.HostActivationTokenRepository;
import com.mbevents._mb_events.repository.PasswordResetTokenRepository;
import com.mbevents._mb_events.repository.RefreshTokenRepository;
import com.mbevents._mb_events.repository.TicketRepository;
import com.mbevents._mb_events.repository.TicketTypeRepository;
import com.mbevents._mb_events.repository.TotpRecoveryCodeRepository;
import com.mbevents._mb_events.repository.UserRepository;
import com.mbevents._mb_events.security.OwnershipGuard;
import com.mbevents._mb_events.service.admin.AdminService;
import com.mbevents._mb_events.service.auth.EmailSender;
import com.mbevents._mb_events.util.TokenHashing;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class HostService {

    private static final Set<EventStatus> ASSIGNABLE_STATUSES = EnumSet.of(
            EventStatus.PUBLIE,
            EventStatus.COMPLET
    );

    private static final Set<EventStatus> HOST_SCANNABLE_STATUSES = EnumSet.of(
            EventStatus.PUBLIE,
            EventStatus.COMPLET
    );

    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final EventHostAssignmentRepository assignmentRepository;
    private final HostActivationTokenRepository activationTokenRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final TotpRecoveryCodeRepository totpRecoveryCodeRepository;
    private final AuditLogRepository auditLogRepository;
    private final OwnershipGuard ownershipGuard;
    private final AdminService adminService;
    private final EmailSender emailSender;
    private final AppProperties appProperties;
    private final PasswordEncoder passwordEncoder;
    private final EventMapper eventMapper;
    private final TicketRepository ticketRepository;
    private final TicketTypeRepository ticketTypeRepository;

    @Transactional(readOnly = true)
    public List<HostResponse> listOrganizationHosts() {
        UUID orgId = requireOrganizerOrganizationId();
        return userRepository.findByOrganizationEntity_IdAndRole(orgId, UserRole.HOST).stream()
                .map(this::toHostResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<HostResponse> listHostsForEvent(UUID eventId) {
        Event event = findEventOrThrow(eventId);
        ownershipGuard.requireEventReadAccess(event);
        return assignmentRepository.findActiveByEventId(eventId).stream()
                .map(EventHostAssignment::getHost)
                .map(this::toHostResponse)
                .toList();
    }

    @Transactional
    public HostResponse createHost(CreateHostRequest request) {
        User organizer = ownershipGuard.currentUserEntity();
        Organization organization = requireOrganization(organizer);

        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            User existing = userRepository.findByEmailIgnoreCase(email)
                    .orElseThrow(() -> new ConflictException("Email already registered", "EMAIL_TAKEN"));
            throw conflictForExistingUser(existing, organization);
        }

        Set<UUID> eventIds = parseEventIds(request.getEventIds());
        List<Event> events = resolveAssignableEvents(eventIds, organization.getId());

        User host = User.builder()
                .email(email)
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName().trim())
                .role(UserRole.HOST)
                .status(UserStatus.PENDING_VERIFICATION)
                .organization(organization.getName())
                .organizationEntity(organization)
                .build();
        host = userRepository.save(host);

        assignEvents(host, organizer, events);

        sendActivationInvitation(host, organizer, events);

        adminService.log(organizer, "HOST_CREATED", "User", host.getId().toString(),
                Map.of("email", host.getEmail(), "eventCount", events.size()));

        return toHostResponse(host);
    }

    @Transactional
    public HostResponse updateAssignments(UUID hostId, UpdateHostAssignmentsRequest request) {
        User host = findHostInMyOrganization(hostId);
        User organizer = ownershipGuard.currentUserEntity();
        Organization organization = requireOrganization(organizer);

        Set<UUID> eventIds = parseEventIds(request.getEventIds() == null ? List.of() : request.getEventIds());
        List<Event> desiredEvents = eventIds.isEmpty()
                ? List.of()
                : resolveEventsForAssignmentUpdate(eventIds, organization.getId(), host.getId());

        revokeAllActiveAssignments(host);
        if (!desiredEvents.isEmpty()) {
            assignEvents(host, organizer, desiredEvents);
        }

        adminService.log(organizer, "HOST_ASSIGNMENTS_UPDATED", "User", host.getId().toString(),
                Map.of("eventCount", desiredEvents.size()));

        return toHostResponse(host);
    }

    @Transactional
    public HostResponse updateHost(UUID hostId, UpdateHostRequest request) {
        User host = findHostInMyOrganization(hostId);
        User organizer = ownershipGuard.currentUserEntity();

        String firstName = request.getFirstName().trim();
        String lastName = request.getLastName().trim();
        String email = request.getEmail().trim().toLowerCase();

        boolean emailChanged = !host.getEmail().equalsIgnoreCase(email);
        if (emailChanged) {
            if (userRepository.existsByEmailIgnoreCase(email)) {
                User existing = userRepository.findByEmailIgnoreCase(email)
                        .orElseThrow(() -> new ConflictException("Email already registered", "EMAIL_TAKEN"));
                throw conflictForExistingUser(existing, requireOrganization(organizer));
            }
            host.setEmail(email);
            refreshTokenRepository.revokeAllByUserId(host.getId());
        }

        host.setFirstName(firstName);
        host.setLastName(lastName);
        host = userRepository.save(host);

        if (emailChanged && host.getStatus() == UserStatus.PENDING_VERIFICATION) {
            List<Event> events = assignmentRepository.findActiveByHostId(host.getId()).stream()
                    .map(EventHostAssignment::getEvent)
                    .toList();
            sendActivationInvitation(host, organizer, events);
        }

        adminService.log(organizer, "HOST_UPDATED", "User", host.getId().toString(),
                Map.of("email", host.getEmail(), "emailChanged", emailChanged));

        return toHostResponse(host);
    }

    @Transactional
    public void deleteHost(UUID hostId) {
        User host = findHostInMyOrganization(hostId);
        User organizer = ownershipGuard.currentUserEntity();

        refreshTokenRepository.deleteAllByUserId(host.getId());
        passwordResetTokenRepository.deleteAllByUserId(host.getId());
        activationTokenRepository.deleteAllByUserId(host.getId());
        totpRecoveryCodeRepository.deleteAllByUserId(host.getId());
        assignmentRepository.deleteAllByHostId(host.getId());
        auditLogRepository.deleteAllByActorId(host.getId());

        adminService.log(organizer, "HOST_DELETED", "User", host.getId().toString(),
                Map.of("email", host.getEmail()));

        userRepository.delete(host);
    }

    @Transactional
    public HostResponse updateStatus(UUID hostId, UpdateHostStatusRequest request) {
        User host = findHostInMyOrganization(hostId);
        if (request.getStatus() != UserStatus.ACTIVE && request.getStatus() != UserStatus.INACTIVE) {
            throw new ValidationException("Hosts can only be set to ACTIVE or INACTIVE", "INVALID_STATUS");
        }
        host.setStatus(request.getStatus());
        host = userRepository.save(host);
        if (request.getStatus() == UserStatus.INACTIVE) {
            refreshTokenRepository.revokeAllByUserId(host.getId());
        }
        adminService.log(ownershipGuard.currentUserEntity(), "HOST_STATUS_UPDATED", "User", host.getId().toString(),
                Map.of("status", request.getStatus().name()));
        return toHostResponse(host);
    }

    @Transactional
    public void resendInvitation(UUID hostId) {
        User host = findHostInMyOrganization(hostId);
        if (host.getStatus() != UserStatus.PENDING_VERIFICATION) {
            throw new ValidationException("This host has already activated their account", "HOST_ALREADY_ACTIVE");
        }
        User organizer = ownershipGuard.currentUserEntity();
        List<Event> events = assignmentRepository.findActiveByHostId(host.getId()).stream()
                .map(EventHostAssignment::getEvent)
                .toList();
        sendActivationInvitation(host, organizer, events);
        adminService.log(organizer, "HOST_INVITATION_RESENT", "User", host.getId().toString(), Map.of());
    }

    @Transactional(readOnly = true)
    public HostActivationInfoResponse getActivationInfo(String token) {
        HostActivationToken activation = findValidActivationToken(token);
        User host = activation.getUser();
        return HostActivationInfoResponse.builder()
                .email(host.getEmail())
                .firstName(host.getFirstName())
                .lastName(host.getLastName())
                .organizationName(host.getOrganization())
                .build();
    }

    @Transactional
    public void activateHost(ActivateHostRequest request) {
        HostActivationToken activation = findValidActivationToken(request.getToken());
        User host = activation.getUser();
        if (host.getRole() != UserRole.HOST) {
            throw new ValidationException("Invalid activation token", "INVALID_ACTIVATION_TOKEN");
        }
        host.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        host.setStatus(UserStatus.ACTIVE);
        userRepository.save(host);

        activation.setUsed(true);
        activationTokenRepository.save(activation);

        adminService.log(host, "HOST_ACTIVATED", "User", host.getId().toString(), Map.of());
    }

    @Transactional(readOnly = true)
    public List<EventResponse> listScannableEventsForCurrentHost() {
        User host = ownershipGuard.currentUserEntity();
        if (host.getRole() != UserRole.HOST) {
            throw new ForbiddenException("Host access required", "FORBIDDEN");
        }
        return assignmentRepository.findActiveByHostId(host.getId()).stream()
                .map(EventHostAssignment::getEvent)
                .filter(this::isHostScannableEvent)
                .map(this::toHostDoorEventResponse)
                .toList();
    }

    private EventResponse toHostDoorEventResponse(Event event) {
        long scanned = ticketRepository.countByEvent_IdAndStatus(event.getId(), TicketStatus.USED);
        long quantitySold = ticketTypeRepository.sumQuantitySoldByEventId(event.getId());
        int capacity = event.getCapacity() != null ? event.getCapacity() : 0;
        double occupancyRate = capacity <= 0 ? 0.0 : (double) quantitySold / (double) capacity;
        return eventMapper.toResponse(event).toBuilder()
                .scanned(scanned)
                .quantitySold(quantitySold)
                .occupancyRate(occupancyRate)
                .build();
    }

    public boolean hasActiveAssignment(UUID hostId, UUID eventId) {
        return assignmentRepository.existsActiveAssignment(hostId, eventId);
    }

    public void requireHostAssignedToEvent(Event event) {
        User host = ownershipGuard.currentUserEntity();
        if (host.getRole() != UserRole.HOST) {
            throw new ForbiddenException("Host access required", "FORBIDDEN");
        }
        if (event == null || event.getId() == null || !hasActiveAssignment(host.getId(), event.getId())) {
            throw new ForbiddenException("You are not assigned to this event", "FORBIDDEN");
        }
    }

    public void requireHostCanScanEvent(Event event) {
        requireHostAssignedToEvent(event);
        if (!isHostScannableEvent(event)) {
            throw new ValidationException("This event is not open for scanning", "EVENT_NOT_SCANNABLE");
        }
    }

    private boolean isHostScannableEvent(Event event) {
        return event.getStatus() != null && HOST_SCANNABLE_STATUSES.contains(event.getStatus());
    }

    private HostResponse toHostResponse(User host) {
        List<String> eventIds = assignmentRepository.findActiveByHostId(host.getId()).stream()
                .map(a -> a.getEvent().getId().toString())
                .toList();
        return HostResponse.builder()
                .id(host.getId().toString())
                .email(host.getEmail())
                .firstName(host.getFirstName())
                .lastName(host.getLastName())
                .status(host.getStatus())
                .invitationPending(host.getStatus() == UserStatus.PENDING_VERIFICATION)
                .assignedEventIds(eventIds)
                .createdAt(host.getCreatedAt())
                .build();
    }

    private User findHostInMyOrganization(UUID hostId) {
        UUID orgId = requireOrganizerOrganizationId();
        User host = userRepository.findById(hostId)
                .orElseThrow(() -> new ResourceNotFoundException("Host not found"));
        if (host.getRole() != UserRole.HOST) {
            throw new ResourceNotFoundException("Host not found");
        }
        if (host.getOrganizationEntity() == null || !host.getOrganizationEntity().getId().equals(orgId)) {
            throw new ForbiddenException("You do not have access to this host", "FORBIDDEN");
        }
        return host;
    }

    private UUID requireOrganizerOrganizationId() {
        User organizer = ownershipGuard.currentUserEntity();
        Organization org = requireOrganization(organizer);
        return org.getId();
    }

    private Organization requireOrganization(User organizer) {
        if (!ownershipGuard.isOrganizerOrAdmin()) {
            throw new ForbiddenException("Organizer access required", "FORBIDDEN");
        }
        Organization org = organizer.getOrganizationEntity();
        if (org == null) {
            throw new ValidationException("Organization is required", "ORGANIZATION_REQUIRED");
        }
        return org;
    }

    private ConflictException conflictForExistingUser(User existing, Organization organization) {
        if (existing.getRole() == UserRole.HOST
                && existing.getOrganizationEntity() != null
                && existing.getOrganizationEntity().getId().equals(organization.getId())) {
            return new ConflictException("This email is already a host in your team", "HOST_ALREADY_EXISTS");
        }
        if (existing.getRole() == UserRole.ORGANIZER || existing.getRole() == UserRole.ADMIN) {
            return new ConflictException("This email belongs to an organizer account", "EMAIL_IS_ORGANIZER");
        }
        return new ConflictException("Email is already registered", "EMAIL_TAKEN");
    }

    private Set<UUID> parseEventIds(List<String> rawIds) {
        if (rawIds == null || rawIds.isEmpty()) {
            return Set.of();
        }
        Set<UUID> ids = new LinkedHashSet<>();
        for (String raw : rawIds) {
            if (!StringUtils.hasText(raw)) {
                continue;
            }
            try {
                ids.add(UUID.fromString(raw.trim()));
            } catch (IllegalArgumentException ex) {
                throw new ValidationException("Invalid event id: " + raw, "VALIDATION_ERROR");
            }
        }
        return ids;
    }

    private List<Event> resolveAssignableEvents(Set<UUID> eventIds, UUID organizationId) {
        if (eventIds.isEmpty()) {
            throw new ValidationException("At least one event is required", "EVENT_REQUIRED");
        }
        List<Event> events = new ArrayList<>();
        for (UUID eventId : eventIds) {
            Event event = findEventInOrganization(eventId, organizationId);
            if (!ASSIGNABLE_STATUSES.contains(event.getStatus())) {
                throw new ValidationException(
                        "Seuls les événements publiés ou complets peuvent être assignés aux hôtes",
                        "EVENT_NOT_ASSIGNABLE");
            }
            events.add(event);
        }
        return events;
    }

    /**
     * For assignment updates: new events must be PUBLIE/COMPLET.
     * Events already assigned to this host may stay in the payload even if their
     * status changed later (ARCHIVE, ANNULE, …) so organizers can still unassign
     * or save without a spurious validation error.
     */
    private List<Event> resolveEventsForAssignmentUpdate(
            Set<UUID> eventIds,
            UUID organizationId,
            UUID hostId
    ) {
        List<Event> events = new ArrayList<>();
        for (UUID eventId : eventIds) {
            Event event = findEventInOrganization(eventId, organizationId);
            boolean alreadyAssigned = hasActiveAssignment(hostId, eventId);
            if (!alreadyAssigned && !ASSIGNABLE_STATUSES.contains(event.getStatus())) {
                throw new ValidationException(
                        "Seuls les événements publiés ou complets peuvent être assignés aux hôtes",
                        "EVENT_NOT_ASSIGNABLE");
            }
            events.add(event);
        }
        return events;
    }

    private Event findEventInOrganization(UUID eventId, UUID organizationId) {
        Event event = findEventOrThrow(eventId);
        if (event.getOrganizer() == null
                || event.getOrganizer().getOrganizationEntity() == null
                || !event.getOrganizer().getOrganizationEntity().getId().equals(organizationId)) {
            throw new ForbiddenException("Event does not belong to your organization", "FORBIDDEN");
        }
        return event;
    }

    private void assignEvents(User host, User organizer, List<Event> events) {
        Instant now = Instant.now();
        for (Event event : events) {
            assignmentRepository.findByHost_IdAndEvent_Id(host.getId(), event.getId())
                    .ifPresentOrElse(
                            existing -> {
                                if (existing.getRevokedAt() != null) {
                                    existing.setRevokedAt(null);
                                    existing.setAssignedBy(organizer);
                                    existing.setAssignedAt(now);
                                    assignmentRepository.save(existing);
                                }
                            },
                            () -> assignmentRepository.save(EventHostAssignment.builder()
                                    .host(host)
                                    .event(event)
                                    .assignedBy(organizer)
                                    .build()));
        }
    }

    private void revokeAllActiveAssignments(User host) {
        List<EventHostAssignment> active = assignmentRepository.findActiveByHostId(host.getId());
        Instant now = Instant.now();
        for (EventHostAssignment assignment : active) {
            assignment.setRevokedAt(now);
        }
        assignmentRepository.saveAll(active);
    }

    private void sendActivationInvitation(User host, User organizer, List<Event> events) {
        String plaintext = UUID.randomUUID().toString().replace("-", "")
                + UUID.randomUUID().toString().replace("-", "");
        HostActivationToken token = HostActivationToken.builder()
                .user(host)
                .tokenHash(TokenHashing.sha256Hex(plaintext))
                .expiresAt(Instant.now().plus(48, ChronoUnit.HOURS))
                .build();
        activationTokenRepository.save(token);

        String activationLink = appProperties.getFrontendUrl() + "/auth/activer-hote/" + plaintext;
        String eventLines = events.stream()
                .map(e -> "- " + e.getTitle())
                .collect(Collectors.joining("\n"));

        String organizerName = organizer.getFirstName() + " " + organizer.getLastName();
        String body = """
                Bonjour %s %s,

                %s (%s) vous a ajouté comme hôte d'accueil sur 3MB Events.

                Événement(s) assigné(s) :
                %s

                Activez votre compte pour valider les billets depuis l'application mobile :
                %s

                Ce lien expire dans 48 heures.

                — 3MB Events
                """.formatted(
                host.getFirstName(),
                host.getLastName(),
                organizerName,
                host.getOrganization(),
                eventLines,
                activationLink
        );

        emailSender.send(host.getEmail(), "Invitation hôte — 3MB Events", body);
    }

    private HostActivationToken findValidActivationToken(String rawToken) {
        if (!StringUtils.hasText(rawToken)) {
            throw new ValidationException("Invalid activation token", "INVALID_ACTIVATION_TOKEN");
        }
        String hash = TokenHashing.sha256Hex(rawToken.trim());
        HostActivationToken token = activationTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new ValidationException("Invalid or expired activation link", "INVALID_ACTIVATION_TOKEN"));
        if (token.isUsed() || token.getExpiresAt().isBefore(Instant.now())) {
            throw new ValidationException("Invalid or expired activation link", "INVALID_ACTIVATION_TOKEN");
        }
        return token;
    }

    private Event findEventOrThrow(UUID id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
    }
}

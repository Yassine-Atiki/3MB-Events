package com.mbevents._mb_events.service.refund;

import com.mbevents._mb_events.dto.request.refund.CreateRefundRequest;
import com.mbevents._mb_events.dto.request.refund.RefundDecisionRequest;
import com.mbevents._mb_events.dto.request.refund.RefundSearchParams;
import com.mbevents._mb_events.dto.response.common.PageResponse;
import com.mbevents._mb_events.dto.response.refund.RefundResponse;
import com.mbevents._mb_events.entity.Registration;
import com.mbevents._mb_events.entity.RefundRequest;
import com.mbevents._mb_events.entity.Ticket;
import com.mbevents._mb_events.enums.RegistrationStatus;
import com.mbevents._mb_events.enums.RefundStatus;
import com.mbevents._mb_events.enums.TicketStatus;
import com.mbevents._mb_events.enums.UserRole;
import com.mbevents._mb_events.exception.ForbiddenException;
import com.mbevents._mb_events.exception.ResourceNotFoundException;
import com.mbevents._mb_events.mapper.RefundMapper;
import com.mbevents._mb_events.repository.RegistrationRepository;
import com.mbevents._mb_events.repository.RefundRequestRepository;
import com.mbevents._mb_events.repository.TicketRepository;
import com.mbevents._mb_events.repository.UserRepository;
import com.mbevents._mb_events.security.OwnershipGuard;
import com.mbevents._mb_events.security.UserPrincipal;
import com.mbevents._mb_events.service.admin.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefundService {

    private final RefundRequestRepository refundRequestRepository;
    private final RegistrationRepository registrationRepository;
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final RefundMapper refundMapper;
    private final OwnershipGuard ownershipGuard;
    private final AdminService adminService;

    @Transactional
    public RefundResponse create(CreateRefundRequest request) {
        requireOrganizer();

        Registration registration = loadRegistration(request.getRegistrationId());
        ownershipGuard.requireEventReadAccess(registration.getEvent());

        RefundRequest refundRequest = RefundRequest.builder()
                .registration(registration)
                .event(registration.getEvent())
                .amount(registration.getTotalPrice())
                .currency(registration.getCurrency())
                .reason(request.getReason())
                .status(RefundStatus.REQUESTED)
                .build();
        refundRequest = refundRequestRepository.save(refundRequest);
        adminService.log(ownershipGuard.currentUserEntity(), "REFUND_REQUESTED", "RefundRequest",
                refundRequest.getId().toString(),
                Map.of(
                        "registrationId", registration.getId().toString(),
                        "eventId", registration.getEvent().getId().toString(),
                        "participantEmail", registration.getParticipantEmail(),
                        "amount", registration.getTotalPrice(),
                        "currency", registration.getCurrency()
                ));
        return refundMapper.toResponse(refundRequest);
    }

    public PageResponse<RefundResponse> search(RefundSearchParams params) {
        requireOrganizer();
        UUID currentUserId = ownershipGuard.currentUserId();

        Specification<RefundRequest> spec = (root, query, cb) -> cb.conjunction();
        if (params.getStatus() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), params.getStatus()));
        }
        if (params.getEventId() != null) {
            UUID eventId = parseUuid(params.getEventId(), "Event");
            spec = spec.and((root, query, cb) -> cb.equal(root.get("event").get("id"), eventId));
        }
        UUID orgId = ownershipGuard.currentOrganizationId();
        if (orgId != null) {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("event").get("organizer").get("organizationEntity").get("id"), orgId));
        } else {
            spec = spec.and((root, query, cb) ->
                    cb.equal(root.get("event").get("organizer").get("id"), currentUserId));
        }

        Pageable pageable = buildPageable(params.getPage(), params.getSize(), params.getSort());
        Page<RefundRequest> page = refundRequestRepository.findAll(spec, pageable);
        return PageResponse.from(page.map(refundMapper::toResponse));
    }

    @Transactional
    public RefundResponse approve(String id, RefundDecisionRequest request) {
        RefundRequest refundRequest = loadRefundRequest(id);
        requireDecisionAccess(refundRequest);

        refundRequest.setStatus(RefundStatus.APPROVED);
        refundRequest = refundRequestRepository.save(refundRequest);

        refundRequest.setStatus(RefundStatus.PROCESSED);
        refundRequest.setProcessedAt(Instant.now());
        if (request != null && request.getAdminNote() != null) {
            refundRequest.setAdminNote(request.getAdminNote());
        }
        refundRequest = refundRequestRepository.save(refundRequest);

        Registration registration = refundRequest.getRegistration();
        registration.setStatus(RegistrationStatus.REFUNDED);
        registrationRepository.save(registration);

        List<Ticket> tickets = ticketRepository.findByRegistrationId(registration.getId());
        for (Ticket ticket : tickets) {
            ticket.setStatus(TicketStatus.REFUNDED);
        }
        ticketRepository.saveAll(tickets);

        logAdminAction("APPROVE_REFUND", refundRequest.getId().toString(), registration.getId().toString());

        return refundMapper.toResponse(refundRequest);
    }

    @Transactional
    public RefundResponse reject(String id, RefundDecisionRequest request) {
        RefundRequest refundRequest = loadRefundRequest(id);
        requireDecisionAccess(refundRequest);

        refundRequest.setStatus(RefundStatus.REJECTED);
        refundRequest.setProcessedAt(Instant.now());
        if (request != null && request.getAdminNote() != null) {
            refundRequest.setAdminNote(request.getAdminNote());
        }
        refundRequest = refundRequestRepository.save(refundRequest);

        logAdminAction("REJECT_REFUND", refundRequest.getId().toString(),
                refundRequest.getRegistration().getId().toString());

        return refundMapper.toResponse(refundRequest);
    }

    private void requireDecisionAccess(RefundRequest refundRequest) {
        requireOrganizer();
        // Organizer must own/access the event — no admin bypass for refund decisions.
        UserPrincipal current = ownershipGuard.currentUser();
        var event = refundRequest.getEvent();
        if (event.getOrganizer() == null || !event.getOrganizer().getId().equals(current.getId())) {
            UUID orgId = ownershipGuard.currentOrganizationId();
            if (orgId == null
                    || event.getOrganizer() == null
                    || event.getOrganizer().getOrganizationEntity() == null
                    || !orgId.equals(event.getOrganizer().getOrganizationEntity().getId())) {
                throw new ForbiddenException("You do not have access to this event", "FORBIDDEN");
            }
        }
    }

    private void requireOrganizer() {
        UserPrincipal current = ownershipGuard.currentUser();
        if (current.getRole() != UserRole.ORGANIZER) {
            throw new ForbiddenException("Only event organizers can manage refunds", "FORBIDDEN");
        }
    }

    private void logAdminAction(String action, String refundRequestId, String registrationId) {
        userRepository.findById(ownershipGuard.currentUserId()).ifPresent(actor ->
                adminService.log(actor, action, "RefundRequest", refundRequestId,
                        Map.of("registrationId", registrationId)));
    }

    private Registration loadRegistration(String id) {
        UUID uuid = parseUuid(id, "Registration");
        return registrationRepository.findById(uuid)
                .orElseThrow(() -> new ResourceNotFoundException("Registration not found"));
    }

    private RefundRequest loadRefundRequest(String id) {
        UUID uuid = parseUuid(id, "Refund request");
        return refundRequestRepository.findById(uuid)
                .orElseThrow(() -> new ResourceNotFoundException("Refund request not found"));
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
            return PageRequest.of(pageNumber, pageSize, Sort.by(Sort.Direction.DESC, "requestedAt"));
        }
        String[] parts = sort.split(",");
        String property = parts[0].trim();
        Sort.Direction direction = parts.length > 1 && "asc".equalsIgnoreCase(parts[1].trim())
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        return PageRequest.of(pageNumber, pageSize, Sort.by(direction, property));
    }
}

package com.mbevents._mb_events.service.admin;

import com.mbevents._mb_events.dto.request.admin.AuditLogSearchParams;
import com.mbevents._mb_events.dto.request.admin.SuspendUserRequest;
import com.mbevents._mb_events.dto.response.admin.AuditLogResponse;
import com.mbevents._mb_events.dto.response.admin.ImpersonateResponse;
import com.mbevents._mb_events.dto.response.common.PageResponse;
import com.mbevents._mb_events.dto.response.user.UserResponse;
import com.mbevents._mb_events.entity.AuditLogEntry;
import com.mbevents._mb_events.entity.User;
import com.mbevents._mb_events.enums.UserStatus;
import com.mbevents._mb_events.exception.ResourceNotFoundException;
import com.mbevents._mb_events.mapper.AuditLogMapper;
import com.mbevents._mb_events.mapper.UserMapper;
import com.mbevents._mb_events.repository.AuditLogRepository;
import com.mbevents._mb_events.repository.RefreshTokenRepository;
import com.mbevents._mb_events.repository.UserRepository;
import com.mbevents._mb_events.security.JwtService;
import com.mbevents._mb_events.security.OwnershipGuard;
import com.mbevents._mb_events.security.UserPrincipal;
import com.mbevents._mb_events.util.PageableUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AuditLogMapper auditLogMapper;
    private final UserMapper userMapper;
    private final JwtService jwtService;
    private final OwnershipGuard ownershipGuard;
    private final ReportExportService reportExportService;

    @Transactional
    public void log(User actor, String action, String targetType, String targetId, Map<String, Object> metadata) {
        AuditLogEntry entry = AuditLogEntry.builder()
                .actor(actor)
                .actorName(actorDisplayName(actor))
                .action(action)
                .targetType(targetType)
                .targetId(targetId)
                .metadata(metadata)
                .build();
        auditLogRepository.save(entry);
    }

    public PageResponse<AuditLogResponse> searchAuditLogs(AuditLogSearchParams params) {
        Specification<AuditLogEntry> spec = (root, query, cb) -> cb.conjunction();
        if (StringUtils.hasText(params.getActorUserId())) {
            UUID actorId = parseUuid(params.getActorUserId(), "actorUserId");
            spec = spec.and((root, query, cb) -> cb.equal(root.get("actor").get("id"), actorId));
        }
        if (StringUtils.hasText(params.getTargetType())) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("targetType"), params.getTargetType()));
        }
        if (params.getFrom() != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("createdAt"), params.getFrom()));
        }
        if (params.getTo() != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("createdAt"), params.getTo()));
        }

        Pageable pageable = PageableUtils.of(params.getPage(), params.getSize(), params.getSort(), "createdAt");
        Page<AuditLogEntry> page = auditLogRepository.findAll(spec, pageable);
        return PageResponse.from(page.map(auditLogMapper::toResponse));
    }

    @Transactional
    public ImpersonateResponse impersonate(String userId) {
        User target = findUserOrThrow(userId);
        String accessToken = jwtService.createAccessToken(UserPrincipal.from(target));

        log(currentActor(), "IMPERSONATE_USER", "User", target.getId().toString(),
                Map.of("targetEmail", target.getEmail()));

        return ImpersonateResponse.builder().accessToken(accessToken).build();
    }

    @Transactional
    public UserResponse suspendUser(String userId, SuspendUserRequest request) {
        User target = findUserOrThrow(userId);
        target.setStatus(UserStatus.SUSPENDED);
        target = userRepository.save(target);
        refreshTokenRepository.revokeAllByUserId(target.getId());

        log(currentActor(), "SUSPEND_USER", "User", target.getId().toString(),
                Map.of("reason", request.getReason()));

        return userMapper.toResponse(target);
    }

    @Transactional
    public UserResponse reactivateUser(String userId) {
        User target = findUserOrThrow(userId);
        target.setStatus(UserStatus.ACTIVE);
        target = userRepository.save(target);

        log(currentActor(), "REACTIVATE_USER", "User", target.getId().toString(), Map.of());

        return userMapper.toResponse(target);
    }

    @Transactional
    public ReportExportService.ExportFile exportReport(String type, String format) {
        ReportExportService.ExportFile file = reportExportService.export(type, format);
        log(currentActor(), "REPORT_EXPORTED", "Report", type,
                Map.of("format", format == null ? "" : format));
        return file;
    }

    private User currentActor() {
        return userRepository.findById(ownershipGuard.currentUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private User findUserOrThrow(String id) {
        UUID uuid = parseUuid(id, "userId");
        return userRepository.findById(uuid)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private UUID parseUuid(String value, String fieldName) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ex) {
            throw new ResourceNotFoundException("Invalid " + fieldName);
        }
    }

    private String actorDisplayName(User actor) {
        if (actor == null) {
            return null;
        }
        String first = actor.getFirstName() == null ? "" : actor.getFirstName();
        String last = actor.getLastName() == null ? "" : actor.getLastName();
        return (first + " " + last).trim();
    }
}

package com.mbevents._mb_events.controller.admin;

import com.mbevents._mb_events.dto.request.admin.AuditLogSearchParams;
import com.mbevents._mb_events.dto.request.admin.SuspendUserRequest;
import com.mbevents._mb_events.dto.response.admin.AuditLogResponse;
import com.mbevents._mb_events.dto.response.admin.ImpersonateResponse;
import com.mbevents._mb_events.dto.response.common.PageResponse;
import com.mbevents._mb_events.dto.response.user.UserResponse;
import com.mbevents._mb_events.service.admin.AdminService;
import com.mbevents._mb_events.service.admin.ReportExportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/audit-logs")
    public PageResponse<AuditLogResponse> auditLogs(AuditLogSearchParams params) {
        return adminService.searchAuditLogs(params);
    }

    @GetMapping("/reports/{type}")
    public ResponseEntity<byte[]> exportReport(
            @PathVariable String type,
            @RequestParam String format) {
        ReportExportService.ExportFile file = adminService.exportReport(type, format);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.filename() + "\"")
                .contentType(MediaType.parseMediaType(file.contentType()))
                .body(file.content());
    }

    @PostMapping("/impersonate/{userId}")
    public ImpersonateResponse impersonate(@PathVariable String userId) {
        return adminService.impersonate(userId);
    }

    @PatchMapping("/users/{userId}/suspend")
    public UserResponse suspend(@PathVariable String userId, @Valid @RequestBody SuspendUserRequest request) {
        return adminService.suspendUser(userId, request);
    }

    @PatchMapping("/users/{userId}/reactivate")
    public UserResponse reactivate(@PathVariable String userId) {
        return adminService.reactivateUser(userId);
    }
}

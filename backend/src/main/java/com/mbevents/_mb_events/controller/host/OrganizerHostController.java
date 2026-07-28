package com.mbevents._mb_events.controller.host;

import com.mbevents._mb_events.dto.request.host.CreateHostRequest;
import com.mbevents._mb_events.dto.request.host.UpdateHostAssignmentsRequest;
import com.mbevents._mb_events.dto.request.host.UpdateHostRequest;
import com.mbevents._mb_events.dto.request.host.UpdateHostStatusRequest;
import com.mbevents._mb_events.dto.response.host.HostResponse;
import com.mbevents._mb_events.service.host.HostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/organizer/hosts")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
public class OrganizerHostController {

    private final HostService hostService;

    @GetMapping
    public List<HostResponse> listHosts() {
        return hostService.listOrganizationHosts();
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public HostResponse createHost(@Valid @RequestBody CreateHostRequest request) {
        return hostService.createHost(request);
    }

    @PutMapping("/{hostId}")
    public HostResponse updateHost(
            @PathVariable UUID hostId,
            @Valid @RequestBody UpdateHostRequest request) {
        return hostService.updateHost(hostId, request);
    }

    @DeleteMapping("/{hostId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteHost(@PathVariable UUID hostId) {
        hostService.deleteHost(hostId);
    }

    @PutMapping("/{hostId}/assignments")
    public HostResponse updateAssignments(
            @PathVariable UUID hostId,
            @Valid @RequestBody UpdateHostAssignmentsRequest request) {
        return hostService.updateAssignments(hostId, request);
    }

    @PatchMapping("/{hostId}/status")
    public HostResponse updateStatus(
            @PathVariable UUID hostId,
            @Valid @RequestBody UpdateHostStatusRequest request) {
        return hostService.updateStatus(hostId, request);
    }

    @PostMapping("/{hostId}/resend-invitation")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resendInvitation(@PathVariable UUID hostId) {
        hostService.resendInvitation(hostId);
    }
}

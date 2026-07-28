package com.mbevents._mb_events.controller.host;

import com.mbevents._mb_events.dto.response.event.EventResponse;
import com.mbevents._mb_events.service.host.HostService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/host")
@RequiredArgsConstructor
@PreAuthorize("hasRole('HOST')")
public class HostMobileController {

    private final HostService hostService;

    @GetMapping("/events")
    public List<EventResponse> listAssignedEvents() {
        return hostService.listScannableEventsForCurrentHost();
    }
}

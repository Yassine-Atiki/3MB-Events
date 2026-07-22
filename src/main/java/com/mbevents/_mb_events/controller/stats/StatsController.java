package com.mbevents._mb_events.controller.stats;

import com.mbevents._mb_events.dto.response.stats.AdminStatsResponse;
import com.mbevents._mb_events.dto.response.stats.EventAuditResponse;
import com.mbevents._mb_events.dto.response.stats.OrganizerStatsResponse;
import com.mbevents._mb_events.service.stats.StatsService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    @GetMapping("/organizer/{organizerId}")
    public OrganizerStatsResponse organizerStats(@PathVariable UUID organizerId) {
        return statsService.getOrganizerStats(organizerId);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin")
    public AdminStatsResponse adminStats() {
        return statsService.getAdminStats();
    }

    @GetMapping("/events/{eventId}")
    public OrganizerStatsResponse eventStats(@PathVariable UUID eventId) {
        return statsService.getEventStats(eventId);
    }

    @GetMapping("/events/{eventId}/audit")
    public EventAuditResponse eventAudit(@PathVariable UUID eventId) {
        return statsService.getEventAudit(eventId);
    }
}

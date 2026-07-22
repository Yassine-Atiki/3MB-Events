package com.mbevents._mb_events.dto.response.stats;

import lombok.Builder;

import java.math.BigDecimal;
import java.util.List;

@Builder
public record OrganizerStatsResponse(
        long totalEvents, long totalRegistrations, BigDecimal totalRevenue, long totalTicketsSold,
        List<ChartPointResponse> registrationsOverTime, List<ChartPointResponse> revenueOverTime,
        List<TopEventResponse> topEvents
) {
    @Builder
    public record TopEventResponse(String eventId, String title, long registrations) {
    }
}

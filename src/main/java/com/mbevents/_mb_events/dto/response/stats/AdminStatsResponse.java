package com.mbevents._mb_events.dto.response.stats;

import lombok.Builder;

import java.math.BigDecimal;
import java.util.List;

@Builder
public record AdminStatsResponse(
        long totalUsers, long totalOrganizers, long totalEvents, BigDecimal totalRevenue,
        List<ChartPointResponse> usersOverTime, List<ChartPointResponse> eventsByCategory,
        List<ChartPointResponse> eventsByStatus
) {
}

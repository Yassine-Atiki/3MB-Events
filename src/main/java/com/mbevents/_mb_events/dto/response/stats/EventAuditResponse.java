package com.mbevents._mb_events.dto.response.stats;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Builder
public record EventAuditResponse(
        String eventId,
        String title,
        /** BEFORE when event endAt is still in the future; AFTER once the event has ended. */
        String phase,
        Instant startAt,
        Instant endAt,
        int capacity,
        long registeredCount,
        long registeredQuantity,
        double occupancyRate,
        List<BreakdownItem> registrationsByTicketType,
        List<ChartPointResponse> registrationTrend,
        BigDecimal revenueCollected,
        long waitlistCount,
        long pendingRefundsCount,
        long attendedCount,
        double attendanceRate,
        long noShowCount,
        double noShowRate,
        List<BreakdownItem> attendeesByTicketType,
        BigDecimal finalRevenue,
        BigDecimal refundsProcessedAmount,
        long refundsProcessedCount
) {
    @Builder
    public record BreakdownItem(String ticketTypeId, String ticketTypeName, long count, long quantity) {
    }
}

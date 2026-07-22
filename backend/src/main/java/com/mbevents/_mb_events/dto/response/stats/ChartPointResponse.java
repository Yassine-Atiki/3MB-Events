package com.mbevents._mb_events.dto.response.stats;

import lombok.Builder;

import java.math.BigDecimal;

@Builder
public record ChartPointResponse(String label, BigDecimal value) {
}

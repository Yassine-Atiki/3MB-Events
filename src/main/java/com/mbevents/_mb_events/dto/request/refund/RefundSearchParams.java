package com.mbevents._mb_events.dto.request.refund;

import com.mbevents._mb_events.enums.RefundStatus;
import lombok.Data;

@Data
public class RefundSearchParams {
    private Integer page;
    private Integer size;
    private String sort;
    private RefundStatus status;
    private String eventId;
}

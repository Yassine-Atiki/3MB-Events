package com.mbevents._mb_events.controller.refund;

import com.mbevents._mb_events.dto.request.refund.CreateRefundRequest;
import com.mbevents._mb_events.dto.request.refund.RefundDecisionRequest;
import com.mbevents._mb_events.dto.request.refund.RefundSearchParams;
import com.mbevents._mb_events.dto.response.common.PageResponse;
import com.mbevents._mb_events.dto.response.refund.RefundResponse;
import com.mbevents._mb_events.service.refund.RefundService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/refunds")
@RequiredArgsConstructor
public class RefundController {

    private final RefundService refundService;

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public RefundResponse create(@Valid @RequestBody CreateRefundRequest request) {
        return refundService.create(request);
    }

    @GetMapping
    public PageResponse<RefundResponse> search(RefundSearchParams params) {
        return refundService.search(params);
    }

    @PatchMapping("/{id}/approve")
    public RefundResponse approve(@PathVariable String id,
                                   @RequestBody(required = false) RefundDecisionRequest request) {
        return refundService.approve(id, request);
    }

    @PatchMapping("/{id}/reject")
    public RefundResponse reject(@PathVariable String id,
                                  @RequestBody(required = false) RefundDecisionRequest request) {
        return refundService.reject(id, request);
    }
}

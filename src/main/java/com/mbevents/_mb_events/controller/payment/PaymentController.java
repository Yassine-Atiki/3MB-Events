package com.mbevents._mb_events.controller.payment;

import com.mbevents._mb_events.dto.request.payment.CreatePaymentIntentRequest;
import com.mbevents._mb_events.dto.response.payment.PaymentIntentResponse;
import com.mbevents._mb_events.service.payment.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/intents")
    public PaymentIntentResponse createIntent(@Valid @RequestBody CreatePaymentIntentRequest request) {
        return paymentService.createIntent(request);
    }

    @GetMapping("/intents/{id}")
    public PaymentIntentResponse getById(@PathVariable String id) {
        return paymentService.getById(id);
    }

    @PostMapping("/intents/{id}/confirm")
    public PaymentIntentResponse confirm(@PathVariable String id) {
        return paymentService.confirm(id);
    }
}

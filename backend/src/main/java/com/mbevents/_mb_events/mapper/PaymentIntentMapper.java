package com.mbevents._mb_events.mapper;

import com.mbevents._mb_events.dto.response.payment.PaymentIntentResponse;
import com.mbevents._mb_events.entity.PaymentIntent;
import org.springframework.stereotype.Component;

@Component
public class PaymentIntentMapper {

    public PaymentIntentResponse toResponse(PaymentIntent paymentIntent) {
        if (paymentIntent == null) {
            return null;
        }
        return PaymentIntentResponse.builder()
                .id(paymentIntent.getId().toString())
                .registrationId(paymentIntent.getRegistration().getId().toString())
                .amount(paymentIntent.getAmount())
                .currency(paymentIntent.getCurrency())
                .status(paymentIntent.getStatus())
                .clientSecret(paymentIntent.getClientSecret())
                .createdAt(paymentIntent.getCreatedAt())
                .build();
    }
}

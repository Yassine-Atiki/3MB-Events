package com.mbevents._mb_events.config;

import com.mbevents._mb_events.config.AppProperties.Stripe;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Slf4j
@Component
@RequiredArgsConstructor
public class StripeConfig {

    private final AppProperties appProperties;

    @PostConstruct
    void init() {
        Stripe stripe = appProperties.getStripe();
        if (StringUtils.hasText(stripe.getSecretKey())) {
            com.stripe.Stripe.apiKey = stripe.getSecretKey().trim();
            log.info("Stripe API key configured (Checkout enabled)");
        } else {
            log.warn("Stripe secret key is empty — paid public registration Checkout will fail until configured");
        }
    }
}

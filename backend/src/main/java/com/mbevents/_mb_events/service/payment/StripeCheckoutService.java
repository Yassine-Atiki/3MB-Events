package com.mbevents._mb_events.service.payment;

import com.mbevents._mb_events.config.AppProperties;
import com.mbevents._mb_events.entity.Event;
import com.mbevents._mb_events.entity.Registration;
import com.mbevents._mb_events.entity.TicketType;
import com.mbevents._mb_events.exception.ValidationException;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
public class StripeCheckoutService {

    private final AppProperties appProperties;

    public Session createCheckoutSession(Registration registration, String publicToken) {
        requireConfigured();
        Event event = registration.getEvent();
        TicketType ticketType = registration.getTicketType();
        String currency = normalizeCurrency(registration.getCurrency());
        long unitAmount = toMinorUnits(registration.getTotalPrice());

        String frontend = trimTrailingSlash(appProperties.getFrontendUrl());
        String successUrl = frontend + "/inscription/" + publicToken
                + "?session_id={CHECKOUT_SESSION_ID}";
        String cancelUrl = frontend + "/inscription/" + publicToken + "?cancelled=1";

        String productName = event.getTitle() + " — " + ticketType.getName();

        SessionCreateParams params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setSuccessUrl(successUrl)
                .setCancelUrl(cancelUrl)
                .setCustomerEmail(registration.getParticipantEmail())
                .addLineItem(
                        SessionCreateParams.LineItem.builder()
                                .setQuantity(1L)
                                .setPriceData(
                                        SessionCreateParams.LineItem.PriceData.builder()
                                                .setCurrency(currency)
                                                .setUnitAmount(unitAmount)
                                                .setProductData(
                                                        SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                                                .setName(productName)
                                                                .build()
                                                )
                                                .build()
                                )
                                .build()
                )
                .putMetadata("registrationId", registration.getId().toString())
                .putMetadata("publicToken", publicToken)
                .putMetadata("eventId", event.getId().toString())
                .build();

        try {
            return Session.create(params);
        } catch (StripeException ex) {
            throw new ValidationException(
                    "Impossible de démarrer le paiement Stripe : " + ex.getMessage(),
                    "STRIPE_CHECKOUT_FAILED"
            );
        }
    }

    public Session retrieveSession(String sessionId) {
        requireConfigured();
        try {
            return Session.retrieve(sessionId);
        } catch (StripeException ex) {
            throw new ValidationException(
                    "Session de paiement introuvable ou invalide.",
                    "STRIPE_SESSION_INVALID"
            );
        }
    }

    public boolean isPaid(Session session) {
        if (session == null) {
            return false;
        }
        String status = session.getStatus();
        String paymentStatus = session.getPaymentStatus();
        return "complete".equalsIgnoreCase(status) && "paid".equalsIgnoreCase(paymentStatus);
    }

    private void requireConfigured() {
        if (!StringUtils.hasText(appProperties.getStripe().getSecretKey())) {
            throw new ValidationException(
                    "Paiement Stripe non configuré côté serveur.",
                    "STRIPE_NOT_CONFIGURED"
            );
        }
    }

    private static String normalizeCurrency(String currency) {
        if (!StringUtils.hasText(currency)) {
            return "mad";
        }
        return currency.trim().toLowerCase();
    }

    /** MAD and most Stripe currencies use 2 decimal places. */
    static long toMinorUnits(BigDecimal amount) {
        if (amount == null) {
            return 0L;
        }
        return amount.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();
    }

    private static String trimTrailingSlash(String url) {
        if (!StringUtils.hasText(url)) {
            return "http://localhost:4200";
        }
        String trimmed = url.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }
}

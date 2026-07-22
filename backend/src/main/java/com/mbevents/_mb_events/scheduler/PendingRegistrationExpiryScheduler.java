package com.mbevents._mb_events.scheduler;

import com.mbevents._mb_events.config.AppProperties;
import com.mbevents._mb_events.entity.Registration;
import com.mbevents._mb_events.enums.RegistrationStatus;
import com.mbevents._mb_events.repository.RegistrationRepository;
import com.mbevents._mb_events.service.registration.RegistrationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Cancels unpaid public registrations left in PENDING after the configured TTL (default 15 minutes).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PendingRegistrationExpiryScheduler {

    private final AppProperties appProperties;
    private final RegistrationRepository registrationRepository;
    private final RegistrationService registrationService;

    @Scheduled(fixedDelayString = "60000")
    public void expirePendingRegistrations() {
        Duration ttl = parseTtl(appProperties.getStripe().getPendingTtl());
        Instant cutoff = Instant.now().minus(ttl);
        List<Registration> expired = registrationRepository.findByStatusAndCreatedAtBefore(
                RegistrationStatus.PENDING,
                cutoff
        );
        if (expired.isEmpty()) {
            return;
        }
        log.info("Expiring {} pending registration(s) older than {}", expired.size(), ttl);
        for (Registration registration : expired) {
            try {
                registrationService.expirePendingPublicRegistration(registration.getId());
            } catch (Exception ex) {
                log.warn("Failed to expire pending registration {}: {}", registration.getId(), ex.getMessage());
            }
        }
    }

    private static Duration parseTtl(String value) {
        if (value == null || value.isBlank()) {
            return Duration.ofMinutes(15);
        }
        String trimmed = value.trim().toLowerCase();
        try {
            if (trimmed.endsWith("m")) {
                return Duration.ofMinutes(Long.parseLong(trimmed.substring(0, trimmed.length() - 1)));
            }
            if (trimmed.endsWith("s")) {
                return Duration.ofSeconds(Long.parseLong(trimmed.substring(0, trimmed.length() - 1)));
            }
            if (trimmed.endsWith("h")) {
                return Duration.ofHours(Long.parseLong(trimmed.substring(0, trimmed.length() - 1)));
            }
            return Duration.parse("PT" + trimmed.toUpperCase());
        } catch (Exception ex) {
            return Duration.ofMinutes(15);
        }
    }
}

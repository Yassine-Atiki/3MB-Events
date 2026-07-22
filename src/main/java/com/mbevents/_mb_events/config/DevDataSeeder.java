package com.mbevents._mb_events.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Lightweight bootstrap is no longer needed: demo data is loaded by Flyway
 * {@code V2__seed_demo_data.sql} (ported from the Angular mock-data.ts).
 * <p>
 * Demo accounts (password {@code Password123!}):
 * <ul>
 *   <li>admin@3mb.com</li>
 *   <li>organizer@3mb.com</li>
 *   <li>organizer2@3mb.com</li>
 *   <li>participant@3mb.com</li>
 * </ul>
 * To regenerate the SQL: {@code node scripts/generate-demo-seed.mjs}
 */
@Configuration
@Profile("dev")
@Slf4j
public class DevDataSeeder {

    @Bean
    CommandLineRunner seedDevDataNotice() {
        return args -> log.info(
                "Demo seed is managed by Flyway V2__seed_demo_data.sql (admin@3mb.com / Password123!)"
        );
    }
}

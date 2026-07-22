package com.mbevents._mb_events.scheduler;

import com.mbevents._mb_events.entity.Event;
import com.mbevents._mb_events.entity.Registration;
import com.mbevents._mb_events.enums.EventStatus;
import com.mbevents._mb_events.enums.RegistrationStatus;
import com.mbevents._mb_events.repository.EventRepository;
import com.mbevents._mb_events.repository.RegistrationRepository;
import com.mbevents._mb_events.service.auth.EmailSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Sends a daily reminder for events starting in the next 24-48h so organizers/participants
 * aren't caught off guard.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EventReminderScheduler {

    private static final Set<RegistrationStatus> NOTIFIABLE_STATUSES =
            EnumSet.of(RegistrationStatus.CONFIRMED, RegistrationStatus.ATTENDED);

    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final EmailSender emailSender;

    @Scheduled(cron = "0 0 9 * * *")
    public void sendUpcomingEventReminders() {
        Instant now = Instant.now();
        Instant windowStart = now.plus(Duration.ofHours(24));
        Instant windowEnd = now.plus(Duration.ofHours(48));

        List<Event> upcomingEvents =
                eventRepository.findByStatusAndStartAtBetween(EventStatus.PUBLIE, windowStart, windowEnd);

        for (Event event : upcomingEvents) {
            log.info("Reminder: event {} starts at {}", event.getTitle(), event.getStartAt());
            notifyRegisteredParticipants(event);
        }
    }

    private void notifyRegisteredParticipants(Event event) {
        List<Registration> registrations = registrationRepository.findByEventId(event.getId());
        for (Registration registration : registrations) {
            if (!NOTIFIABLE_STATUSES.contains(registration.getStatus())) {
                continue;
            }
            emailSender.send(
                    registration.getParticipantEmail(),
                    "Reminder: " + event.getTitle() + " starts soon",
                    "Reminder: event " + event.getTitle() + " starts at " + event.getStartAt()
            );
        }
    }
}

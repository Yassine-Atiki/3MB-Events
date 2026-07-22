package com.mbevents._mb_events.service.ticket;

import com.mbevents._mb_events.dto.response.ticket.TicketEmailSendResponse;
import com.mbevents._mb_events.entity.Event;
import com.mbevents._mb_events.entity.Registration;
import com.mbevents._mb_events.entity.Ticket;
import com.mbevents._mb_events.entity.User;
import com.mbevents._mb_events.entity.Venue;
import com.mbevents._mb_events.enums.RegistrationStatus;
import com.mbevents._mb_events.enums.TicketStatus;
import com.mbevents._mb_events.exception.ResourceNotFoundException;
import com.mbevents._mb_events.exception.ValidationException;
import com.mbevents._mb_events.repository.EventRepository;
import com.mbevents._mb_events.repository.RegistrationRepository;
import com.mbevents._mb_events.repository.TicketRepository;
import com.mbevents._mb_events.security.OwnershipGuard;
import com.mbevents._mb_events.service.auth.EmailAttachment;
import com.mbevents._mb_events.service.auth.EmailSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TicketEmailService {

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH).withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("HH:mm", Locale.FRENCH).withZone(ZoneId.systemDefault());

    private final RegistrationRepository registrationRepository;
    private final TicketRepository ticketRepository;
    private final EventRepository eventRepository;
    private final TicketPdfService ticketPdfService;
    private final OwnershipGuard ownershipGuard;
    private final EmailSender emailSender;

    @Transactional(readOnly = true)
    public TicketEmailSendResponse sendForRegistration(String registrationId) {
        Registration registration = loadRegistration(registrationId);
        ownershipGuard.requireEventReadAccess(registration.getEvent());

        if (registration.getStatus() == RegistrationStatus.CANCELLED
                || registration.getStatus() == RegistrationStatus.REFUNDED) {
            throw new ValidationException(
                    "Cannot send tickets for a cancelled or refunded registration",
                    "INVALID_STATUS");
        }

        List<Ticket> tickets = validTickets(registration.getId());
        if (tickets.isEmpty()) {
            throw new ValidationException("No valid tickets to send", "NO_TICKETS");
        }

        sendTicketEmail(registration, tickets);
        return TicketEmailSendResponse.builder()
                .sent(1)
                .skipped(0)
                .message("Billet(s) envoyé(s) à " + registration.getParticipantEmail())
                .build();
    }

    @Transactional(readOnly = true)
    public TicketEmailSendResponse sendForEvent(UUID eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        ownershipGuard.requireEventReadAccess(event);

        List<Registration> registrations = registrationRepository.findByEventId(eventId);
        int sent = 0;
        int skipped = 0;

        for (Registration registration : registrations) {
            if (registration.getStatus() == RegistrationStatus.CANCELLED
                    || registration.getStatus() == RegistrationStatus.REFUNDED
                    || registration.getStatus() == RegistrationStatus.PENDING) {
                skipped++;
                continue;
            }
            if (!StringUtils.hasText(registration.getParticipantEmail())) {
                skipped++;
                continue;
            }
            List<Ticket> tickets = validTickets(registration.getId());
            if (tickets.isEmpty()) {
                skipped++;
                continue;
            }
            try {
                sendTicketEmail(registration, tickets);
                sent++;
            } catch (Exception ex) {
                log.warn("Failed to email tickets for registration {}: {}", registration.getId(), ex.getMessage());
                skipped++;
            }
        }

        return TicketEmailSendResponse.builder()
                .sent(sent)
                .skipped(skipped)
                .message(sent + " email(s) envoyé(s), " + skipped + " ignoré(s)")
                .build();
    }

    private List<Ticket> validTickets(UUID registrationId) {
        return ticketRepository.findByRegistrationId(registrationId).stream()
                .filter(t -> t.getStatus() == TicketStatus.VALID)
                .toList();
    }

    private void sendTicketEmail(Registration registration, List<Ticket> tickets) {
        Event event = registration.getEvent();
        String eventDate = formatEventDate(event);
        String subject = "Votre billet pour " + event.getTitle() + " est prêt";

        byte[] pdfBytes = ticketPdfService.generate(registration, event, tickets);
        EmailAttachment pdfAttachment = new EmailAttachment(
                ticketPdfService.fileName(event, registration),
                MediaType.APPLICATION_PDF_VALUE,
                pdfBytes);

        String html = buildHtml(registration, event, eventDate);
        String text = buildPlainText(registration, event, eventDate);

        emailSender.sendHtml(
                registration.getParticipantEmail(),
                subject,
                html,
                text,
                List.of(pdfAttachment));
    }

    private String buildHtml(Registration registration, Event event, String eventDate) {
        String prenom = escape(registration.getParticipantFirstName());
        String nomEvenement = escape(event.getTitle());
        String heureEvenement = escape(formatEventTime(event));
        String lieu = escape(formatLieu(event));
        String nomOrganisateur = escape(resolveOrganizerName(event));
        String preview = "À présenter à l'entrée le " + eventDate;

        return """
                <div style="font-family:Segoe UI,Arial,sans-serif;max-width:560px;margin:0 auto;color:#1a1a1a;line-height:1.5">
                  <div style="display:none;max-height:0;overflow:hidden;mso-hide:all;font-size:1px;line-height:1px;opacity:0">
                    %s
                  </div>
                  <p style="margin:0 0 16px">Bonjour %s,</p>
                  <p style="margin:0 0 24px">Votre place pour <strong>%s</strong> est confirmée.</p>
                  <p style="margin:0 0 4px;color:#888">—</p>
                  <p style="margin:16px 0 4px;font-weight:600">%s</p>
                  <p style="margin:0 0 4px">%s à %s</p>
                  <p style="margin:0 0 16px">%s</p>
                  <p style="margin:0 0 4px;color:#888">—</p>
                  <p style="margin:16px 0 24px">Le billet contient un QR code à présenter à l'entrée. Il est nominatif, merci de ne pas le transférer.</p>
                  <p style="margin:0;font-size:13px;color:#888">%s · propulsé par 3MB Events</p>
                </div>
                """.formatted(
                escape(preview),
                prenom,
                nomEvenement,
                nomEvenement,
                escape(eventDate),
                heureEvenement,
                lieu,
                nomOrganisateur
        );
    }

    private String buildPlainText(Registration registration, Event event, String eventDate) {
        String prenom = registration.getParticipantFirstName();
        String nomEvenement = event.getTitle();
        String heureEvenement = formatEventTime(event);
        String lieu = formatLieu(event);
        String nomOrganisateur = resolveOrganizerName(event);

        return """
                Bonjour %s,

                Votre place pour %s est confirmée.

                —

                %s
                %s à %s
                %s

                —

                Le billet contient un QR code à présenter à l'entrée. Il est nominatif, merci de ne pas le transférer.

                %s · propulsé par 3MB Events
                """.formatted(
                prenom,
                nomEvenement,
                nomEvenement,
                eventDate,
                heureEvenement,
                lieu,
                nomOrganisateur
        );
    }

    private String formatEventDate(Event event) {
        if (event.getStartAt() == null) {
            return "";
        }
        return DATE_FMT.format(event.getStartAt());
    }

    private String formatEventTime(Event event) {
        if (event.getStartAt() == null) {
            return "";
        }
        return TIME_FMT.format(event.getStartAt());
    }

    private String formatLieu(Event event) {
        Venue venue = event.getVenue();
        if (venue != null && StringUtils.hasText(venue.getName())) {
            if (StringUtils.hasText(venue.getCity())) {
                return venue.getName() + ", " + venue.getCity();
            }
            return venue.getName();
        }
        return event.getCity() != null ? event.getCity() : "";
    }

    private String resolveOrganizerName(Event event) {
        User organizer = event.getOrganizer();
        if (organizer == null) {
            return "Organisateur";
        }
        if (organizer.getOrganizationEntity() != null
                && StringUtils.hasText(organizer.getOrganizationEntity().getName())) {
            return organizer.getOrganizationEntity().getName();
        }
        if (StringUtils.hasText(organizer.getOrganization())) {
            return organizer.getOrganization();
        }
        return organizer.getFirstName() + " " + organizer.getLastName();
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private Registration loadRegistration(String id) {
        try {
            return registrationRepository.findById(UUID.fromString(id))
                    .orElseThrow(() -> new ResourceNotFoundException("Registration not found"));
        } catch (IllegalArgumentException ex) {
            throw new ResourceNotFoundException("Registration not found");
        }
    }
}

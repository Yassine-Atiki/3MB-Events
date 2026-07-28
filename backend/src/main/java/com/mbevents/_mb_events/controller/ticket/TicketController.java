package com.mbevents._mb_events.controller.ticket;

import com.mbevents._mb_events.dto.request.ticket.ValidateTicketRequest;
import com.mbevents._mb_events.dto.response.ticket.TicketInfoResponse;
import com.mbevents._mb_events.dto.response.ticket.TicketResponse;
import com.mbevents._mb_events.service.ticket.TicketService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
@Validated
public class TicketController {

    private final TicketService ticketService;

    /**
     * Read-only ticket info. Public (no auth required).
     * With an ORGANIZER/ADMIN JWT that can access the event → ORGANIZER_VIEW;
     * otherwise → PARTICIPANT_VIEW. Never marks the ticket as used.
     */
    @GetMapping("/info")
    public TicketInfoResponse getInfo(
            @RequestParam @NotBlank String qrCode,
            @RequestParam @NotBlank String eventId) {
        return ticketService.getInfo(qrCode, eventId);
    }

    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN', 'HOST')")
    @PostMapping("/validate")
    public TicketResponse validate(@Valid @RequestBody ValidateTicketRequest request) {
        return ticketService.validate(request);
    }

    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    @GetMapping("/{id}")
    public TicketResponse getById(@PathVariable String id) {
        return ticketService.getById(id);
    }
}

package com.mbevents._mb_events.controller.registration;

import com.mbevents._mb_events.dto.request.registration.ChangeRegistrationStatusRequest;
import com.mbevents._mb_events.dto.request.registration.ChangeRegistrationTicketTypeRequest;
import com.mbevents._mb_events.dto.request.registration.CreateRegistrationRequest;
import com.mbevents._mb_events.dto.request.registration.RegistrationSearchParams;
import com.mbevents._mb_events.dto.response.common.PageResponse;
import com.mbevents._mb_events.dto.response.registration.RegistrationResponse;
import com.mbevents._mb_events.dto.response.ticket.TicketEmailSendResponse;
import com.mbevents._mb_events.service.registration.RegistrationService;
import com.mbevents._mb_events.service.ticket.TicketEmailService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/registrations")
@RequiredArgsConstructor
public class RegistrationController {

    private final RegistrationService registrationService;
    private final TicketEmailService ticketEmailService;

    @GetMapping
    public PageResponse<RegistrationResponse> search(RegistrationSearchParams params) {
        return registrationService.search(params);
    }

    @GetMapping("/{id}")
    public RegistrationResponse getById(@PathVariable String id) {
        return registrationService.getById(id);
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public RegistrationResponse create(@Valid @RequestBody CreateRegistrationRequest request) {
        return registrationService.create(request);
    }

    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/{id}")
    public void delete(@PathVariable String id) {
        registrationService.delete(id);
    }

    @PatchMapping("/{id}/cancel")
    public RegistrationResponse cancel(@PathVariable String id) {
        return registrationService.cancel(id);
    }

    @PatchMapping("/{id}/check-in")
    public RegistrationResponse checkIn(@PathVariable String id) {
        return registrationService.checkIn(id);
    }

    @PatchMapping("/{id}/status")
    public RegistrationResponse changeStatus(@PathVariable String id,
                                              @Valid @RequestBody ChangeRegistrationStatusRequest request) {
        return registrationService.changeStatus(id, request);
    }

    @PatchMapping("/{id}/ticket-type")
    public RegistrationResponse changeTicketType(
            @PathVariable String id,
            @Valid @RequestBody ChangeRegistrationTicketTypeRequest request
    ) {
        return registrationService.changeTicketType(id, request);
    }

    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    @PostMapping("/{id}/send-ticket")
    public TicketEmailSendResponse sendTicket(@PathVariable String id) {
        return ticketEmailService.sendForRegistration(id);
    }
}

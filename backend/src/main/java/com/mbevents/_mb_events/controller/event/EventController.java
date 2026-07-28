package com.mbevents._mb_events.controller.event;

import com.mbevents._mb_events.dto.request.event.ChangeEventStatusRequest;
import com.mbevents._mb_events.dto.request.event.CreateEventRequest;
import com.mbevents._mb_events.dto.request.event.EventSearchParams;
import com.mbevents._mb_events.dto.request.event.UpdateEventRequest;
import com.mbevents._mb_events.dto.response.common.PageResponse;
import com.mbevents._mb_events.dto.response.event.EventResponse;
import com.mbevents._mb_events.dto.response.host.HostResponse;
import com.mbevents._mb_events.dto.response.ticket.EventScanStatsResponse;
import com.mbevents._mb_events.dto.response.ticket.TicketEmailSendResponse;
import com.mbevents._mb_events.security.OwnershipGuard;
import com.mbevents._mb_events.service.event.EventService;
import com.mbevents._mb_events.service.host.HostService;
import com.mbevents._mb_events.service.ticket.TicketEmailService;
import com.mbevents._mb_events.service.ticket.TicketService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;
    private final TicketService ticketService;
    private final TicketEmailService ticketEmailService;
    private final HostService hostService;
    private final OwnershipGuard ownershipGuard;

    @GetMapping
    public PageResponse<EventResponse> search(EventSearchParams params) {
        return eventService.search(params);
    }

    @GetMapping("/slug/{slug}")
    public EventResponse getBySlug(@PathVariable String slug) {
        return eventService.getBySlug(slug);
    }

    @GetMapping("/organizer/{organizerId}")
    public PageResponse<EventResponse> getByOrganizer(
            @PathVariable UUID organizerId,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort) {
        return eventService.getByOrganizer(organizerId, page, size, sort);
    }

    @GetMapping("/{id}")
    public EventResponse getById(@PathVariable UUID id) {
        return eventService.getById(id);
    }

    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN', 'HOST')")
    @GetMapping("/{id}/scan-stats")
    public EventScanStatsResponse getScanStats(@PathVariable UUID id) {
        return ticketService.getScanStats(id);
    }

    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    @GetMapping("/{id}/hosts")
    public List<HostResponse> listEventHosts(@PathVariable UUID id) {
        return hostService.listHostsForEvent(id);
    }

    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public EventResponse create(@Valid @RequestBody CreateEventRequest request) {
        return eventService.create(request, ownershipGuard.currentUserId());
    }

    @PatchMapping("/{id}")
    public EventResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateEventRequest request) {
        return eventService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public EventResponse changeStatus(@PathVariable UUID id, @Valid @RequestBody ChangeEventStatusRequest request) {
        return eventService.changeStatus(id, request);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable UUID id) {
        eventService.delete(id);
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/{id}/duplicate")
    public EventResponse duplicate(@PathVariable UUID id) {
        return eventService.duplicate(id);
    }

    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    @PostMapping("/{id}/public-registration")
    public EventResponse enablePublicRegistration(@PathVariable UUID id) {
        return eventService.enablePublicRegistration(id);
    }

    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    @DeleteMapping("/{id}/public-registration")
    public EventResponse revokePublicRegistration(@PathVariable UUID id) {
        return eventService.revokePublicRegistration(id);
    }

    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    @PostMapping("/{id}/send-tickets")
    public TicketEmailSendResponse sendTickets(@PathVariable UUID id) {
        return ticketEmailService.sendForEvent(id);
    }
}

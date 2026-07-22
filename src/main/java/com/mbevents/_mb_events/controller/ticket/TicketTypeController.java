package com.mbevents._mb_events.controller.ticket;

import com.mbevents._mb_events.dto.request.ticket.CreateTicketTypeRequest;
import com.mbevents._mb_events.dto.request.ticket.UpdateTicketTypeRequest;
import com.mbevents._mb_events.dto.response.ticket.TicketTypeResponse;
import com.mbevents._mb_events.service.ticket.TicketTypeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class TicketTypeController {

    private final TicketTypeService ticketTypeService;

    @GetMapping("/api/events/{eventId}/ticket-types")
    public List<TicketTypeResponse> listForEvent(@PathVariable String eventId) {
        return ticketTypeService.listForEvent(eventId);
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/events/{eventId}/ticket-types")
    public TicketTypeResponse create(@PathVariable String eventId,
                                      @Valid @RequestBody CreateTicketTypeRequest request) {
        return ticketTypeService.create(eventId, request);
    }

    @PatchMapping("/api/tickets/types/{id}")
    public TicketTypeResponse update(@PathVariable String id,
                                      @Valid @RequestBody UpdateTicketTypeRequest request) {
        return ticketTypeService.update(id, request);
    }

    @DeleteMapping("/api/tickets/types/{id}")
    public void delete(@PathVariable String id) {
        ticketTypeService.delete(id);
    }
}

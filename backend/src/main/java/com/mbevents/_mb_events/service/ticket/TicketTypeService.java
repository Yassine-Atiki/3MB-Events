package com.mbevents._mb_events.service.ticket;

import com.mbevents._mb_events.dto.request.ticket.CreateTicketTypeRequest;
import com.mbevents._mb_events.dto.request.ticket.UpdateTicketTypeRequest;
import com.mbevents._mb_events.dto.response.ticket.TicketTypeResponse;
import com.mbevents._mb_events.entity.Event;
import com.mbevents._mb_events.entity.TicketType;
import com.mbevents._mb_events.exception.ResourceNotFoundException;
import com.mbevents._mb_events.mapper.TicketTypeMapper;
import com.mbevents._mb_events.repository.EventRepository;
import com.mbevents._mb_events.repository.TicketTypeRepository;
import com.mbevents._mb_events.security.OwnershipGuard;
import com.mbevents._mb_events.service.admin.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TicketTypeService {

    private final TicketTypeRepository ticketTypeRepository;
    private final EventRepository eventRepository;
    private final TicketTypeMapper ticketTypeMapper;
    private final OwnershipGuard ownershipGuard;
    private final AdminService adminService;

    public List<TicketTypeResponse> listForEvent(String eventId) {
        UUID id = parseUuid(eventId, "Event");
        return ticketTypeRepository.findByEventId(id).stream()
                .map(ticketTypeMapper::toResponse)
                .toList();
    }

    @Transactional
    public TicketTypeResponse create(String eventId, CreateTicketTypeRequest request) {
        Event event = loadEvent(eventId);
        ownershipGuard.requireEventOwnerOrAdmin(event);

        TicketType ticketType = TicketType.builder()
                .event(event)
                .name(request.getName())
                .kind(request.getKind())
                .price(request.getPrice())
                .currency(request.getCurrency())
                .quantityTotal(request.getQuantityTotal())
                .quantitySold(0)
                .saleStartAt(request.getSaleStartAt())
                .saleEndAt(request.getSaleEndAt())
                .maxPerOrder(1)
                .description(request.getDescription())
                .build();
        ticketType = ticketTypeRepository.save(ticketType);
        adminService.log(ownershipGuard.currentUserEntity(), "TICKET_TYPE_CREATED", "TicketType",
                ticketType.getId().toString(),
                Map.of(
                        "eventId", event.getId().toString(),
                        "eventTitle", event.getTitle(),
                        "name", ticketType.getName()
                ));
        return ticketTypeMapper.toResponse(ticketType);
    }

    @Transactional
    public TicketTypeResponse update(String id, UpdateTicketTypeRequest request) {
        TicketType ticketType = loadTicketType(id);
        ownershipGuard.requireEventOwnerOrAdmin(ticketType.getEvent());

        if (request.getName() != null) {
            ticketType.setName(request.getName());
        }
        if (request.getKind() != null) {
            ticketType.setKind(request.getKind());
        }
        if (request.getPrice() != null) {
            ticketType.setPrice(request.getPrice());
        }
        if (request.getCurrency() != null) {
            ticketType.setCurrency(request.getCurrency());
        }
        if (request.getQuantityTotal() != null) {
            ticketType.setQuantityTotal(request.getQuantityTotal());
        }
        if (request.getSaleStartAt() != null) {
            ticketType.setSaleStartAt(request.getSaleStartAt());
        }
        if (request.getSaleEndAt() != null) {
            ticketType.setSaleEndAt(request.getSaleEndAt());
        }
        ticketType.setMaxPerOrder(1);
        if (request.getDescription() != null) {
            ticketType.setDescription(request.getDescription());
        }

        ticketType = ticketTypeRepository.save(ticketType);
        adminService.log(ownershipGuard.currentUserEntity(), "TICKET_TYPE_UPDATED", "TicketType",
                ticketType.getId().toString(),
                Map.of(
                        "eventId", ticketType.getEvent().getId().toString(),
                        "eventTitle", ticketType.getEvent().getTitle(),
                        "name", ticketType.getName()
                ));
        return ticketTypeMapper.toResponse(ticketType);
    }

    @Transactional
    public void delete(String id) {
        TicketType ticketType = loadTicketType(id);
        ownershipGuard.requireEventOwnerOrAdmin(ticketType.getEvent());
        adminService.log(ownershipGuard.currentUserEntity(), "TICKET_TYPE_DELETED", "TicketType",
                ticketType.getId().toString(),
                Map.of(
                        "eventId", ticketType.getEvent().getId().toString(),
                        "eventTitle", ticketType.getEvent().getTitle(),
                        "name", ticketType.getName()
                ));
        ticketTypeRepository.delete(ticketType);
    }

    private TicketType loadTicketType(String id) {
        UUID uuid = parseUuid(id, "Ticket type");
        return ticketTypeRepository.findById(uuid)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket type not found"));
    }

    private Event loadEvent(String eventId) {
        UUID uuid = parseUuid(eventId, "Event");
        return eventRepository.findById(uuid)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
    }

    private UUID parseUuid(String value, String label) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ex) {
            throw new ResourceNotFoundException(label + " not found");
        }
    }
}

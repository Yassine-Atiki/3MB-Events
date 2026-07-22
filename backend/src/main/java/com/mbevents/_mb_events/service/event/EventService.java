package com.mbevents._mb_events.service.event;

import com.mbevents._mb_events.dto.request.event.ChangeEventStatusRequest;
import com.mbevents._mb_events.dto.request.event.CreateEventRequest;
import com.mbevents._mb_events.dto.request.event.EventSearchParams;
import com.mbevents._mb_events.dto.request.event.UpdateEventRequest;
import com.mbevents._mb_events.dto.response.common.PageResponse;
import com.mbevents._mb_events.dto.response.event.EventResponse;
import com.mbevents._mb_events.entity.Category;
import com.mbevents._mb_events.entity.Event;
import com.mbevents._mb_events.entity.Registration;
import com.mbevents._mb_events.entity.User;
import com.mbevents._mb_events.entity.Venue;
import com.mbevents._mb_events.enums.EventStatus;
import com.mbevents._mb_events.enums.EventVisibility;
import com.mbevents._mb_events.exception.ResourceNotFoundException;
import com.mbevents._mb_events.exception.ValidationException;
import com.mbevents._mb_events.mapper.EventMapper;
import com.mbevents._mb_events.repository.CategoryRepository;
import com.mbevents._mb_events.repository.EventRepository;
import com.mbevents._mb_events.repository.PaymentIntentRepository;
import com.mbevents._mb_events.repository.RefundRequestRepository;
import com.mbevents._mb_events.repository.RegistrationRepository;
import com.mbevents._mb_events.repository.TicketRepository;
import com.mbevents._mb_events.repository.TicketTypeRepository;
import com.mbevents._mb_events.repository.UserRepository;
import com.mbevents._mb_events.repository.VenueRepository;
import com.mbevents._mb_events.security.OwnershipGuard;
import com.mbevents._mb_events.service.admin.AdminService;
import com.mbevents._mb_events.util.PageableUtils;
import com.mbevents._mb_events.util.SlugGenerator;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EventService {

    private final EventRepository eventRepository;
    private final CategoryRepository categoryRepository;
    private final VenueRepository venueRepository;
    private final UserRepository userRepository;
    private final RegistrationRepository registrationRepository;
    private final TicketRepository ticketRepository;
    private final TicketTypeRepository ticketTypeRepository;
    private final PaymentIntentRepository paymentIntentRepository;
    private final RefundRequestRepository refundRequestRepository;
    private final EventMapper eventMapper;
    private final SlugGenerator slugGenerator;
    private final OwnershipGuard ownershipGuard;
    private final AdminService adminService;

    @Transactional(readOnly = true)
    public PageResponse<EventResponse> search(EventSearchParams params) {
        Specification<Event> spec = buildSpecification(params);
        Pageable pageable = PageableUtils.of(params.getPage(), params.getSize(), params.getSort(), "startAt");
        Page<Event> page = eventRepository.findAll(spec, pageable);
        return PageResponse.from(page.map(eventMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public EventResponse getById(UUID id) {
        return eventMapper.toResponse(findEventOrThrow(id));
    }

    @Transactional(readOnly = true)
    public EventResponse getBySlug(String slug) {
        Event event = eventRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        return eventMapper.toResponse(event);
    }

    @Transactional(readOnly = true)
    public PageResponse<EventResponse> getByOrganizer(UUID organizerId, Integer page, Integer size, String sort) {
        User target = findUserOrThrow(organizerId);
        ownershipGuard.requireSelfOrAdmin(organizerId);
        Pageable pageable = PageableUtils.of(page, size, sort, "createdAt");
        Page<Event> result;
        if (target.getOrganizationEntity() != null) {
            result = eventRepository.findByOrganizer_OrganizationEntity_Id(
                    target.getOrganizationEntity().getId(), pageable);
        } else {
            result = eventRepository.findByOrganizerId(organizerId, pageable);
        }
        return PageResponse.from(result.map(eventMapper::toResponse));
    }

    @Transactional
    public EventResponse create(CreateEventRequest request, UUID currentUserId) {
        Category category = findCategoryOrThrow(parseUuid(request.getCategoryId(), "categoryId"));
        Venue venue = findVenueOrThrow(parseUuid(request.getVenueId(), "venueId"));
        User organizer = findUserOrThrow(currentUserId);

        boolean isFree = Boolean.TRUE.equals(request.getIsFree());
        String slug = slugGenerator.uniqueSlug(request.getTitle(), eventRepository::existsBySlug);
        EventStatus initialStatus = request.getStatus() == EventStatus.PUBLIE
                ? EventStatus.PUBLIE
                : EventStatus.BROUILLON;

        Event event = Event.builder()
                .slug(slug)
                .title(request.getTitle())
                .description(request.getDescription())
                .shortDescription(request.getShortDescription())
                .coverImageUrl(request.getCoverImageUrl())
                .status(initialStatus)
                .category(category)
                .venue(venue)
                .organizer(organizer)
                .startAt(request.getStartAt())
                .endAt(request.getEndAt())
                .city(request.getCity())
                .capacity(request.getCapacity())
                .visibility(request.getVisibility())
                .priceFrom(isFree ? java.math.BigDecimal.ZERO : request.getPriceFrom())
                .isFree(isFree)
                .build();
        event = eventRepository.save(event);
        adminService.log(organizer, "EVENT_CREATED", "Event", event.getId().toString(),
                Map.of(
                        "title", event.getTitle(),
                        "status", event.getStatus().name(),
                        "visibility", event.getVisibility().name()
                ));
        return eventMapper.toResponse(event);
    }

    @Transactional
    public EventResponse update(UUID id, UpdateEventRequest request) {
        Event event = findEventOrThrow(id);
        ownershipGuard.requireEventOwnerOrAdmin(event);

        if (request.getTitle() != null) {
            event.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            event.setDescription(request.getDescription());
        }
        if (request.getShortDescription() != null) {
            event.setShortDescription(request.getShortDescription());
        }
        if (request.getCoverImageUrl() != null) {
            event.setCoverImageUrl(request.getCoverImageUrl());
        }
        if (request.getCategoryId() != null) {
            event.setCategory(findCategoryOrThrow(parseUuid(request.getCategoryId(), "categoryId")));
        }
        if (request.getVenueId() != null) {
            event.setVenue(findVenueOrThrow(parseUuid(request.getVenueId(), "venueId")));
        }
        if (request.getStartAt() != null) {
            event.setStartAt(request.getStartAt());
        }
        if (request.getEndAt() != null) {
            event.setEndAt(request.getEndAt());
        }
        if (request.getCity() != null) {
            event.setCity(request.getCity());
        }
        if (request.getCapacity() != null) {
            event.setCapacity(request.getCapacity());
        }
        if (request.getVisibility() != null) {
            event.setVisibility(request.getVisibility());
        }
        if (request.getIsFree() != null) {
            event.setFree(request.getIsFree());
        }
        if (request.getPriceFrom() != null) {
            event.setPriceFrom(request.getPriceFrom());
        }

        if (!event.getEndAt().isAfter(event.getStartAt())) {
            throw new ValidationException("endAt must be after startAt", "INVALID_DATE_RANGE");
        }

        event = eventRepository.save(event);
        adminService.log(ownershipGuard.currentUserEntity(), "EVENT_UPDATED", "Event", event.getId().toString(),
                Map.of("title", event.getTitle()));
        return eventMapper.toResponse(event);
    }

    @Transactional
    public EventResponse changeStatus(UUID id, ChangeEventStatusRequest request) {
        Event event = findEventOrThrow(id);
        ownershipGuard.requireEventOwnerOrAdmin(event);
        EventStatus previous = event.getStatus();
        event.setStatus(request.getStatus());
        event = eventRepository.save(event);
        adminService.log(ownershipGuard.currentUserEntity(), "EVENT_STATUS_CHANGED", "Event", event.getId().toString(),
                Map.of(
                        "title", event.getTitle(),
                        "from", previous.name(),
                        "to", event.getStatus().name()
                ));
        return eventMapper.toResponse(event);
    }

    @Transactional
    public void delete(UUID id) {
        Event event = findEventOrThrow(id);
        ownershipGuard.requireEventOwnerOrAdmin(event);
        String title = event.getTitle();

        List<Registration> registrations = registrationRepository.findByEventId(id);
        for (Registration registration : registrations) {
            refundRequestRepository.deleteByRegistrationId(registration.getId());
            paymentIntentRepository.deleteByRegistrationId(registration.getId());
            ticketRepository.deleteByRegistrationId(registration.getId());
        }

        refundRequestRepository.deleteByEventId(id);
        ticketRepository.deleteByEventId(id);
        registrationRepository.deleteByEventId(id);
        ticketTypeRepository.deleteByEventId(id);

        eventRepository.delete(event);
        adminService.log(ownershipGuard.currentUserEntity(), "EVENT_DELETED", "Event", id.toString(),
                Map.of("title", title));
    }

    @Transactional
    public EventResponse duplicate(UUID id) {
        Event original = findEventOrThrow(id);
        ownershipGuard.requireEventOwnerOrAdmin(original);

        String slug = slugGenerator.uniqueSlug(original.getTitle(), eventRepository::existsBySlug);

        Event copy = Event.builder()
                .slug(slug)
                .title(original.getTitle())
                .description(original.getDescription())
                .shortDescription(original.getShortDescription())
                .coverImageUrl(original.getCoverImageUrl())
                .status(EventStatus.BROUILLON)
                .category(original.getCategory())
                .venue(original.getVenue())
                .organizer(original.getOrganizer())
                .startAt(original.getStartAt())
                .endAt(original.getEndAt())
                .city(original.getCity())
                .capacity(original.getCapacity())
                .visibility(original.getVisibility())
                .priceFrom(original.getPriceFrom())
                .isFree(original.isFree())
                .build();
        copy = eventRepository.save(copy);
        adminService.log(ownershipGuard.currentUserEntity(), "EVENT_DUPLICATED", "Event", copy.getId().toString(),
                Map.of(
                        "title", copy.getTitle(),
                        "sourceEventId", original.getId().toString()
                ));
        return eventMapper.toResponse(copy);
    }

    @Transactional
    public EventResponse enablePublicRegistration(UUID id) {
        Event event = findEventOrThrow(id);
        ownershipGuard.requireEventOwnerOrAdmin(event);
        if (!StringUtils.hasText(event.getPublicRegistrationToken())) {
            event.setPublicRegistrationToken(UUID.randomUUID().toString().replace("-", ""));
        }
        event.setPublicRegistrationEnabled(true);
        event = eventRepository.save(event);
        adminService.log(ownershipGuard.currentUserEntity(), "PUBLIC_REGISTRATION_ENABLED", "Event", event.getId().toString(),
                Map.of("title", event.getTitle()));
        return eventMapper.toResponse(event);
    }

    @Transactional
    public EventResponse revokePublicRegistration(UUID id) {
        Event event = findEventOrThrow(id);
        ownershipGuard.requireEventOwnerOrAdmin(event);
        event.setPublicRegistrationEnabled(false);
        event.setPublicRegistrationToken(null);
        event = eventRepository.save(event);
        adminService.log(ownershipGuard.currentUserEntity(), "PUBLIC_REGISTRATION_REVOKED", "Event", event.getId().toString(),
                Map.of("title", event.getTitle()));
        return eventMapper.toResponse(event);
    }

    private Specification<Event> buildSpecification(EventSearchParams params) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (StringUtils.hasText(params.getQuery())) {
                String like = "%" + params.getQuery().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.get("shortDescription")), like)
                ));
            }
            if (StringUtils.hasText(params.getCategoryId())) {
                predicates.add(cb.equal(root.get("category").get("id"), parseUuid(params.getCategoryId(), "categoryId")));
            }
            if (StringUtils.hasText(params.getCity())) {
                predicates.add(cb.equal(cb.lower(root.get("city")), params.getCity().toLowerCase()));
            }
            if (params.getStatus() != null) {
                predicates.add(cb.equal(root.get("status"), params.getStatus()));
            } else {
                predicates.add(cb.equal(root.get("status"), EventStatus.PUBLIE));
            }
            predicates.add(cb.notEqual(root.get("visibility"), EventVisibility.PRIVATE));
            if (StringUtils.hasText(params.getOrganizerId())) {
                predicates.add(cb.equal(root.get("organizer").get("id"), parseUuid(params.getOrganizerId(), "organizerId")));
            }
            if (params.getFrom() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("startAt"), params.getFrom()));
            }
            if (params.getTo() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("startAt"), params.getTo()));
            }
            if (params.getIsFree() != null) {
                predicates.add(cb.equal(root.get("isFree"), params.getIsFree()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private UUID parseUuid(String value, String fieldName) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException("Invalid " + fieldName, "VALIDATION_ERROR");
        }
    }

    private Event findEventOrThrow(UUID id) {
        return eventRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
    }

    private Category findCategoryOrThrow(UUID id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    }

    private Venue findVenueOrThrow(UUID id) {
        return venueRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Venue not found"));
    }

    private User findUserOrThrow(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}

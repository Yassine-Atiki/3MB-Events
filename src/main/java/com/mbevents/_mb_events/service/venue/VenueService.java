package com.mbevents._mb_events.service.venue;

import com.mbevents._mb_events.dto.request.venue.CreateVenueRequest;
import com.mbevents._mb_events.dto.request.venue.UpdateVenueRequest;
import com.mbevents._mb_events.dto.response.venue.VenueResponse;
import com.mbevents._mb_events.entity.Venue;
import com.mbevents._mb_events.exception.ResourceNotFoundException;
import com.mbevents._mb_events.mapper.VenueMapper;
import com.mbevents._mb_events.repository.VenueRepository;
import com.mbevents._mb_events.security.OwnershipGuard;
import com.mbevents._mb_events.service.admin.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class VenueService {

    private final VenueRepository venueRepository;
    private final VenueMapper venueMapper;
    private final AdminService adminService;
    private final OwnershipGuard ownershipGuard;

    public List<VenueResponse> getAll(String city) {
        List<Venue> venues = StringUtils.hasText(city)
                ? venueRepository.findByCityIgnoreCase(city)
                : venueRepository.findAll();
        return venues.stream().map(venueMapper::toResponse).toList();
    }

    public VenueResponse getById(UUID id) {
        return venueMapper.toResponse(findVenueOrThrow(id));
    }

    @Transactional
    public VenueResponse create(CreateVenueRequest request) {
        Venue venue = Venue.builder()
                .name(request.getName())
                .address(request.getAddress())
                .city(request.getCity())
                .postalCode(request.getPostalCode())
                .country(request.getCountry())
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .capacity(request.getCapacity())
                .description(request.getDescription())
                .build();
        venue = venueRepository.save(venue);
        adminService.log(ownershipGuard.currentUserEntity(), "VENUE_CREATED", "Venue",
                venue.getId().toString(), Map.of("name", venue.getName(), "city", venue.getCity()));
        return venueMapper.toResponse(venue);
    }

    @Transactional
    public VenueResponse update(UUID id, UpdateVenueRequest request) {
        Venue venue = findVenueOrThrow(id);
        if (request.getName() != null) {
            venue.setName(request.getName());
        }
        if (request.getAddress() != null) {
            venue.setAddress(request.getAddress());
        }
        if (request.getCity() != null) {
            venue.setCity(request.getCity());
        }
        if (request.getPostalCode() != null) {
            venue.setPostalCode(request.getPostalCode());
        }
        if (request.getCountry() != null) {
            venue.setCountry(request.getCountry());
        }
        if (request.getLatitude() != null) {
            venue.setLatitude(request.getLatitude());
        }
        if (request.getLongitude() != null) {
            venue.setLongitude(request.getLongitude());
        }
        if (request.getCapacity() != null) {
            venue.setCapacity(request.getCapacity());
        }
        if (request.getDescription() != null) {
            venue.setDescription(request.getDescription());
        }
        venue = venueRepository.save(venue);
        adminService.log(ownershipGuard.currentUserEntity(), "VENUE_UPDATED", "Venue",
                venue.getId().toString(), Map.of("name", venue.getName(), "city", venue.getCity()));
        return venueMapper.toResponse(venue);
    }

    @Transactional
    public void delete(UUID id) {
        Venue venue = findVenueOrThrow(id);
        adminService.log(ownershipGuard.currentUserEntity(), "VENUE_DELETED", "Venue",
                venue.getId().toString(), Map.of("name", venue.getName(), "city", venue.getCity()));
        venueRepository.delete(venue);
    }

    private Venue findVenueOrThrow(UUID id) {
        return venueRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Venue not found"));
    }
}

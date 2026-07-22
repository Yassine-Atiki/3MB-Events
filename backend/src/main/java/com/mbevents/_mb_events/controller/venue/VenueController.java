package com.mbevents._mb_events.controller.venue;

import com.mbevents._mb_events.dto.request.venue.CreateVenueRequest;
import com.mbevents._mb_events.dto.request.venue.UpdateVenueRequest;
import com.mbevents._mb_events.dto.response.venue.VenueResponse;
import com.mbevents._mb_events.service.venue.VenueService;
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
@RequestMapping("/api/venues")
@RequiredArgsConstructor
public class VenueController {

    private final VenueService venueService;

    @GetMapping
    public List<VenueResponse> getAll(@RequestParam(required = false) String city) {
        return venueService.getAll(city);
    }

    @GetMapping("/{id}")
    public VenueResponse getById(@PathVariable UUID id) {
        return venueService.getById(id);
    }

    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public VenueResponse create(@Valid @RequestBody CreateVenueRequest request) {
        return venueService.create(request);
    }

    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    @PatchMapping("/{id}")
    public VenueResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateVenueRequest request) {
        return venueService.update(id, request);
    }

    @PreAuthorize("hasAnyRole('ORGANIZER', 'ADMIN')")
    @DeleteMapping("/{id}")
    public void delete(@PathVariable UUID id) {
        venueService.delete(id);
    }
}

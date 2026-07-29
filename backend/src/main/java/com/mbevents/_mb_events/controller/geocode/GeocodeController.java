package com.mbevents._mb_events.controller.geocode;

import com.mbevents._mb_events.service.geocode.GeocodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Authenticated geocoding proxy (Photon / OSM) so the SPA can geocode without browser CORS issues.
 */
@RestController
@RequestMapping("/api/geocode")
@RequiredArgsConstructor
public class GeocodeController {

    private final GeocodeService geocodeService;

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/search")
    public List<Map<String, Object>> search(
            @RequestParam String q,
            @RequestParam(defaultValue = "5") int limit
    ) {
        return geocodeService.search(q, limit);
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/reverse")
    public Map<String, Object> reverse(
            @RequestParam double lat,
            @RequestParam double lon
    ) {
        return geocodeService.reverse(lat, lon);
    }
}

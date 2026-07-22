package com.mbevents._mb_events.service.geocode;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Server-side Nominatim proxy. Browser CORS blocks direct OSM calls from the SPA.
 */
@Service
public class GeocodeService {

    private final RestClient nominatim;
    private final String contactEmail;

    public GeocodeService(
            @Value("${app.geocode.nominatim-base-url:https://nominatim.openstreetmap.org}") String baseUrl,
            @Value("${app.geocode.contact-email:dev@3mbevents.com}") String contactEmail
    ) {
        this.contactEmail = contactEmail;
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory();
        requestFactory.setReadTimeout(Duration.ofSeconds(12));
        this.nominatim = RestClient.builder()
                .baseUrl(baseUrl.replaceAll("/$", ""))
                .requestFactory(requestFactory)
                .defaultHeader("User-Agent", "3MB-Events/1.0 (" + contactEmail + ")")
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> search(String query, int limit) {
        String q = query == null ? "" : query.trim();
        if (q.length() < 3) {
            return List.of();
        }
        int safeLimit = Math.min(Math.max(limit, 1), 10);
        try {
            List<Map<String, Object>> body = nominatim.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/search")
                            .queryParam("format", "json")
                            .queryParam("q", q)
                            .queryParam("addressdetails", "1")
                            .queryParam("limit", safeLimit)
                            .queryParam("countrycodes", "ma")
                            .queryParam("viewbox", "-17.2,35.95,-0.95,20.75")
                            .queryParam("bounded", "0")
                            .queryParam("dedupe", "1")
                            .queryParam("accept-language", "fr")
                            .queryParam("email", contactEmail)
                            .build())
                    .retrieve()
                    .body(List.class);
            return body != null ? body : List.of();
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Geocoding search failed", ex);
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> reverse(double latitude, double longitude) {
        try {
            Map<String, Object> body = nominatim.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/reverse")
                            .queryParam("format", "json")
                            .queryParam("lat", latitude)
                            .queryParam("lon", longitude)
                            .queryParam("addressdetails", "1")
                            .queryParam("accept-language", "fr")
                            .queryParam("email", contactEmail)
                            .build())
                    .retrieve()
                    .body(Map.class);
            return body != null ? body : Map.of();
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Reverse geocoding failed", ex);
        }
    }
}

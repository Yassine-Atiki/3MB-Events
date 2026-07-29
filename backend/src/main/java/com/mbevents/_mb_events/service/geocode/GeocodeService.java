package com.mbevents._mb_events.service.geocode;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Server-side Nominatim proxy. Browser CORS blocks direct OSM calls from the SPA.
 */
@Slf4j
@Service
public class GeocodeService {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(8);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(15);

    private final RestClient nominatim;
    private final String contactEmail;
    private final String referer;

    public GeocodeService(
            @Value("${app.geocode.nominatim-base-url:https://nominatim.openstreetmap.org}") String baseUrl,
            @Value("${app.geocode.contact-email:dev@3mbevents.com}") String contactEmail,
            @Value("${app.frontend-url:https://3mb-events.online}") String frontendUrl
    ) {
        this.contactEmail = contactEmail;
        this.referer = frontendUrl.replaceAll("/$", "");

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .version(HttpClient.Version.HTTP_1_1)
                .build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(READ_TIMEOUT);

        String userAgent = "3MB-Events/1.0 (" + this.referer + ", " + contactEmail + ")";
        log.info("Nominatim proxy configured: baseUrl={}, User-Agent={}", baseUrl, userAgent);

        this.nominatim = RestClient.builder()
                .baseUrl(baseUrl.replaceAll("/$", ""))
                .requestFactory(requestFactory)
                .defaultHeader("User-Agent", userAgent)
                .defaultHeader("Referer", this.referer + "/")
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> search(String query, int limit) {
        String q = query == null ? "" : query.trim();
        if (q.length() < 2) {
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
        } catch (RestClientResponseException ex) {
            log.warn("Nominatim search HTTP {} for q='{}': {}", ex.getStatusCode().value(), q, ex.getResponseBodyAsString());
            throw nominatimError("Geocoding search failed", ex);
        } catch (Exception ex) {
            log.warn("Nominatim search failed for q='{}'", q, ex);
            throw nominatimError("Geocoding search failed", ex);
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
        } catch (RestClientResponseException ex) {
            log.warn("Nominatim reverse HTTP {} for lat={}, lon={}: {}",
                    ex.getStatusCode().value(), latitude, longitude, ex.getResponseBodyAsString());
            throw nominatimError("Reverse geocoding failed", ex);
        } catch (Exception ex) {
            log.warn("Nominatim reverse failed for lat={}, lon={}", latitude, longitude, ex);
            throw nominatimError("Reverse geocoding failed", ex);
        }
    }

    private ResponseStatusException nominatimError(String message, Exception ex) {
        if (ex instanceof RestClientResponseException httpEx) {
            int upstream = httpEx.getStatusCode().value();
            if (upstream == 429) {
                return new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Geocoding rate limit exceeded", ex);
            }
            if (upstream >= 400 && upstream < 500) {
                return new ResponseStatusException(HttpStatus.BAD_GATEWAY, message + " (upstream rejected request)", ex);
            }
        }
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, message, ex);
    }
}

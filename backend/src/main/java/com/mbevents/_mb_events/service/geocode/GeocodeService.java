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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Server-side geocoding proxy (Photon / Komoot — OpenStreetMap data).
 * Nominatim's public API blocks most server-side use (403) and forbids autocomplete;
 * Photon is suitable for backend proxying from production VMs.
 */
@Slf4j
@Service
public class GeocodeService {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(8);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(15);
    /** Morocco bounding box for Photon: minLon,minLat,maxLon,maxLat */
    private static final String MOROCCO_BBOX = "-17.2,20.75,-0.95,35.95";

    private final RestClient photon;

    public GeocodeService(
            @Value("${app.geocode.photon-base-url:https://photon.komoot.io}") String baseUrl
    ) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .version(HttpClient.Version.HTTP_1_1)
                .build();

        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(READ_TIMEOUT);

        String photonUrl = baseUrl.replaceAll("/$", "");
        log.info("Geocode proxy configured: provider=photon, baseUrl={}", photonUrl);

        this.photon = RestClient.builder()
                .baseUrl(photonUrl)
                .requestFactory(requestFactory)
                .defaultHeader("User-Agent", "3MB-Events/1.0 (https://3mb-events.online)")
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
            Map<String, Object> body = photon.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/")
                            .queryParam("q", q)
                            .queryParam("lang", "fr")
                            .queryParam("bbox", MOROCCO_BBOX)
                            .queryParam("limit", safeLimit)
                            .build())
                    .retrieve()
                    .body(Map.class);
            return mapSearchFeatures(body);
        } catch (RestClientResponseException ex) {
            log.warn("Photon search HTTP {} for q='{}': {}", ex.getStatusCode().value(), q, ex.getResponseBodyAsString());
            throw geocodeError("Geocoding search failed", ex);
        } catch (Exception ex) {
            log.warn("Photon search failed for q='{}'", q, ex);
            throw geocodeError("Geocoding search failed", ex);
        }
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> reverse(double latitude, double longitude) {
        try {
            Map<String, Object> body = photon.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/reverse")
                            .queryParam("lat", latitude)
                            .queryParam("lon", longitude)
                            .queryParam("lang", "fr")
                            .build())
                    .retrieve()
                    .body(Map.class);
            List<Map<String, Object>> results = mapSearchFeatures(body);
            return results.isEmpty() ? Map.of() : results.getFirst();
        } catch (RestClientResponseException ex) {
            log.warn("Photon reverse HTTP {} for lat={}, lon={}: {}",
                    ex.getStatusCode().value(), latitude, longitude, ex.getResponseBodyAsString());
            throw geocodeError("Reverse geocoding failed", ex);
        } catch (Exception ex) {
            log.warn("Photon reverse failed for lat={}, lon={}", latitude, longitude, ex);
            throw geocodeError("Reverse geocoding failed", ex);
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> mapSearchFeatures(Map<String, Object> geoJson) {
        if (geoJson == null) {
            return List.of();
        }
        Object featuresObj = geoJson.get("features");
        if (!(featuresObj instanceof List<?> features)) {
            return List.of();
        }

        List<Map<String, Object>> results = new ArrayList<>();
        for (Object item : features) {
            if (!(item instanceof Map<?, ?> feature)) {
                continue;
            }
            Map<String, Object> mapped = mapFeature((Map<String, Object>) feature);
            if (mapped != null) {
                results.add(mapped);
            }
        }
        return results;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> mapFeature(Map<String, Object> feature) {
        Object geometryObj = feature.get("geometry");
        Object propertiesObj = feature.get("properties");
        if (!(geometryObj instanceof Map<?, ?> geometry) || !(propertiesObj instanceof Map<?, ?> properties)) {
            return null;
        }

        Object coordinatesObj = geometry.get("coordinates");
        if (!(coordinatesObj instanceof List<?> coordinates) || coordinates.size() < 2) {
            return null;
        }

        double lon = toDouble(coordinates.get(0));
        double lat = toDouble(coordinates.get(1));
        if (!Double.isFinite(lat) || !Double.isFinite(lon)) {
            return null;
        }

        Map<String, Object> props = (Map<String, Object>) properties;
        Map<String, Object> address = mapAddress(props);
        String displayName = buildDisplayName(props);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("lat", String.valueOf(lat));
        result.put("lon", String.valueOf(lon));
        result.put("display_name", displayName);
        result.put("address", address);
        return result;
    }

    private Map<String, Object> mapAddress(Map<String, Object> props) {
        Map<String, Object> address = new LinkedHashMap<>();
        copyProp(address, props, "road", "street");
        copyProp(address, props, "housenumber", "housenumber");
        copyProp(address, props, "locality", "suburb");
        copyProp(address, props, "district", "neighbourhood");
        copyProp(address, props, "city", "city");
        copyProp(address, props, "county", "county");
        copyProp(address, props, "state", "state");
        copyProp(address, props, "postcode", "postcode");
        copyProp(address, props, "country", "country");
        if (props.get("countrycode") != null) {
            address.put("country_code", String.valueOf(props.get("countrycode")).toLowerCase());
        }
        return address;
    }

    private void copyProp(Map<String, Object> target, Map<String, Object> source, String sourceKey, String targetKey) {
        Object value = source.get(sourceKey);
        if (value != null && !String.valueOf(value).isBlank()) {
            target.put(targetKey, String.valueOf(value));
        }
    }

    private String buildDisplayName(Map<String, Object> props) {
        Set<String> parts = new LinkedHashSet<>();
        addPart(parts, props, "name");
        addPart(parts, props, "housenumber");
        addPart(parts, props, "street");
        addPart(parts, props, "locality");
        addPart(parts, props, "district");
        addPart(parts, props, "city");
        addPart(parts, props, "county");
        addPart(parts, props, "state");
        addPart(parts, props, "postcode");
        addPart(parts, props, "country");
        return String.join(", ", parts);
    }

    private void addPart(Set<String> parts, Map<String, Object> props, String key) {
        Object value = props.get(key);
        if (value != null) {
            String text = String.valueOf(value).trim();
            if (!text.isEmpty()) {
                parts.add(text);
            }
        }
    }

    private double toDouble(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return Double.NaN;
        }
    }

    private ResponseStatusException geocodeError(String message, Exception ex) {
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

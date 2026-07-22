package com.mbevents._mb_events.dto.request.venue;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateVenueRequest {
    @Size(max = 255) private String name;
    @Size(max = 500) private String address;
    @Size(max = 100) private String city;
    @Size(max = 30) private String postalCode;
    @Size(max = 100) private String country;
    private Double latitude;
    private Double longitude;
    @Positive private Integer capacity;
    @Size(max = 4000) private String description;
}

package com.mbevents._mb_events.dto.request.category;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateCategoryRequest {
    @NotBlank @Size(max = 100) private String name;
    @Size(max = 120) private String slug;
    @Size(max = 100) private String icon;
    @Size(max = 2000) private String description;
}

package com.mbevents._mb_events.mapper;

import com.mbevents._mb_events.dto.response.category.CategoryResponse;
import com.mbevents._mb_events.entity.Category;
import org.springframework.stereotype.Component;

@Component
public class CategoryMapper {

    public CategoryResponse toResponse(Category category, long eventCount) {
        if (category == null) {
            return null;
        }
        return CategoryResponse.builder()
                .id(category.getId().toString())
                .name(category.getName())
                .slug(category.getSlug())
                .icon(category.getIcon())
                .description(category.getDescription())
                .eventCount(eventCount)
                .build();
    }
}

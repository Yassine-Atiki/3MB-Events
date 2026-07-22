package com.mbevents._mb_events.validation;

import com.mbevents._mb_events.dto.request.event.CreateEventRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class EventDateRangeValidator implements ConstraintValidator<EventDateRange, CreateEventRequest> {
    @Override
    public boolean isValid(CreateEventRequest request, ConstraintValidatorContext context) {
        return request == null || request.getStartAt() == null || request.getEndAt() == null
                || request.getEndAt().isAfter(request.getStartAt());
    }
}

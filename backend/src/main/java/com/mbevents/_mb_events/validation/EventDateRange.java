package com.mbevents._mb_events.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

@Documented
@Target(TYPE)
@Retention(RUNTIME)
@Constraint(validatedBy = EventDateRangeValidator.class)
public @interface EventDateRange {
    String message() default "endAt must be after startAt";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}

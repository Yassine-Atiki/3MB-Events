package com.mbevents._mb_events.exception;

import java.util.Map;

public class ValidationException extends RuntimeException {
    private final String code;
    private final Map<String, String> fieldErrors;

    public ValidationException(String message) {
        this(message, "VALIDATION_ERROR", null);
    }

    public ValidationException(String message, String code) {
        this(message, code, null);
    }

    public ValidationException(String message, Map<String, String> fieldErrors) {
        this(message, "VALIDATION_ERROR", fieldErrors);
    }

    public ValidationException(String message, String code, Map<String, String> fieldErrors) {
        super(message);
        this.code = code;
        this.fieldErrors = fieldErrors;
    }

    public String getCode() {
        return code;
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}

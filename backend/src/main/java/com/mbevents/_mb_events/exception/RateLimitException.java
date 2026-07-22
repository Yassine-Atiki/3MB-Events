package com.mbevents._mb_events.exception;

public class RateLimitException extends RuntimeException {

    private final String code;

    public RateLimitException(String message, String code) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}

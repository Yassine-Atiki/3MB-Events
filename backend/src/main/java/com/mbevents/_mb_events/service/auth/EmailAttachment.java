package com.mbevents._mb_events.service.auth;

/**
 * File attachment for outbound emails (e.g. ticket PDF).
 */
public record EmailAttachment(String fileName, String contentType, byte[] content) {}

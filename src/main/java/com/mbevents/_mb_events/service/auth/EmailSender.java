package com.mbevents._mb_events.service.auth;

import java.util.List;

public interface EmailSender {

    /** Plain-text email. */
    void send(String to, String subject, String body);

    /** HTML email (defaults to plain send for simple implementations). */
    default void sendHtml(String to, String subject, String htmlBody) {
        sendHtml(to, subject, htmlBody, null, List.of());
    }

    /** HTML email with optional plain-text alternative. */
    default void sendHtml(String to, String subject, String htmlBody, String textBody) {
        sendHtml(to, subject, htmlBody, textBody, List.of());
    }

    /** HTML email with optional plain-text alternative and file attachments. */
    default void sendHtml(
            String to,
            String subject,
            String htmlBody,
            String textBody,
            List<EmailAttachment> attachments) {
        send(to, subject, htmlBody);
    }
}

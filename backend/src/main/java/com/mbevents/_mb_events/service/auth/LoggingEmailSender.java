package com.mbevents._mb_events.service.auth;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * Fallback mailer when Resend is disabled — logs instead of sending.
 * Always active unless {@code app.resend.enabled=true}.
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.resend", name = "enabled", havingValue = "false", matchIfMissing = true)
public class LoggingEmailSender implements EmailSender {

    @Override
    public void send(String to, String subject, String body) {
        log.info("Sending email to '{}' with subject '{}':\n{}", to, subject, body);
    }

    @Override
    public void sendHtml(String to, String subject, String htmlBody) {
        sendHtml(to, subject, htmlBody, null, List.of());
    }

    @Override
    public void sendHtml(String to, String subject, String htmlBody, String textBody) {
        sendHtml(to, subject, htmlBody, textBody, List.of());
    }

    @Override
    public void sendHtml(
            String to,
            String subject,
            String htmlBody,
            String textBody,
            List<EmailAttachment> attachments) {
        int attachmentCount = attachments != null ? attachments.size() : 0;
        long attachmentBytes = attachments == null
                ? 0
                : attachments.stream().mapToLong(a -> a.content() != null ? a.content().length : 0).sum();
        if (StringUtils.hasText(textBody)) {
            log.info(
                    "Sending HTML email to '{}' with subject '{}' ({} attachment(s), {} bytes):\nHTML:\n{}\nTEXT:\n{}",
                    to,
                    subject,
                    attachmentCount,
                    attachmentBytes,
                    htmlBody,
                    textBody);
        } else {
            log.info(
                    "Sending HTML email to '{}' with subject '{}' ({} attachment(s), {} bytes):\n{}",
                    to,
                    subject,
                    attachmentCount,
                    attachmentBytes,
                    htmlBody);
        }
    }
}

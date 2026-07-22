package com.mbevents._mb_events.service.auth;

import com.mbevents._mb_events.config.AppProperties;
import com.mbevents._mb_events.exception.ValidationException;
import com.resend.Resend;
import com.resend.core.exception.ResendException;
import com.resend.services.emails.model.Attachment;
import com.resend.services.emails.model.CreateEmailOptions;
import com.resend.services.emails.model.CreateEmailResponse;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Resend SDK-backed mailer (official Java client), enabled when {@code app.resend.enabled=true}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.resend", name = "enabled", havingValue = "true")
public class ResendEmailSender implements EmailSender {

    private final AppProperties appProperties;
    private Resend resend;

    @PostConstruct
    void init() {
        String apiKey = appProperties.getResend().getApiKey();
        if (!StringUtils.hasText(apiKey)) {
            throw new IllegalStateException("app.resend.api-key is required when Resend is enabled");
        }
        this.resend = new Resend(apiKey);
    }

    @Override
    public void send(String to, String subject, String body) {
        sendInternal(to, subject, null, body, List.of());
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
        sendInternal(to, subject, htmlBody, textBody, attachments);
    }

    private void sendInternal(
            String to,
            String subject,
            String html,
            String text,
            List<EmailAttachment> attachments) {
        String from = appProperties.getResend().getFrom();
        if (!StringUtils.hasText(from)) {
            from = "onboarding@resend.dev";
        }

        CreateEmailOptions.Builder builder = CreateEmailOptions.builder()
                .from(from)
                .to(to)
                .subject(subject);

        if (StringUtils.hasText(html)) {
            builder.html(html);
        }
        if (StringUtils.hasText(text)) {
            builder.text(text);
        } else if (!StringUtils.hasText(html)) {
            builder.text("");
        }

        if (attachments != null && !attachments.isEmpty()) {
            List<Attachment> resendAttachments = new ArrayList<>();
            for (EmailAttachment attachment : attachments) {
                resendAttachments.add(Attachment.builder()
                        .fileName(attachment.fileName())
                        .content(Base64.getEncoder().encodeToString(attachment.content()))
                        .build());
            }
            builder.attachments(resendAttachments);
        }

        try {
            CreateEmailResponse data = resend.emails().send(builder.build());
            log.info("Resend: email sent to {} (id={})", to, data.getId());
        } catch (ResendException ex) {
            log.error("Resend API error for {}: {}", to, ex.getMessage());
            throw new ValidationException(friendlyMessage(ex.getMessage(), to), "EMAIL_SEND_FAILED");
        } catch (Exception ex) {
            log.error("Resend send failed for {}", to, ex);
            throw new ValidationException("Échec de l'envoi e-mail via Resend.", "EMAIL_SEND_FAILED");
        }
    }

    private String friendlyMessage(String resendMessage, String to) {
        if (!StringUtils.hasText(resendMessage)) {
            return "Échec de l'envoi e-mail via Resend.";
        }
        String lower = resendMessage.toLowerCase();
        if (lower.contains("not verified") || lower.contains("domain")) {
            return "Resend refuse l'envoi vers " + to
                    + ". Avec onboarding@resend.dev vous ne pouvez envoyer qu'à l'e-mail de votre compte Resend "
                    + "(ex. yassinebusnisse@gmail.com). Pour les autres destinataires, vérifiez un domaine sur "
                    + "https://resend.com/domains.";
        }
        return "Resend : " + resendMessage;
    }
}

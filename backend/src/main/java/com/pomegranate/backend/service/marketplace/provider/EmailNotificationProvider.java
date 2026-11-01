package com.pomegranate.backend.service.marketplace.provider;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class EmailNotificationProvider {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationProvider.class);

    @Value("${app.notification.email.enabled:false}")
    private boolean enabled;

    @Value("${app.notification.email.from:notifications@pometect.local}")
    private String fromEmail;

    public boolean sendEmail(String toEmail, String subject, String body) {
        if (!enabled || toEmail == null || toEmail.isBlank()) {
            log.info("Email notification skipped (enabled={}, recipient={}): subject='{}'", enabled, toEmail, subject);
            return false;
        }

        try {
            log.info("Simulating email delivery from={} to={} subject='{}'", fromEmail, toEmail, subject);
            return true;
        } catch (Exception e) {
            log.warn("Failed to dispatch email to {}: {}", toEmail, e.getMessage());
            return false;
        }
    }

    public boolean isEnabled() {
        return enabled;
    }
}

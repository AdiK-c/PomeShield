package com.pomegranate.backend.service.marketplace.provider;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class SmsNotificationProvider {

    private static final Logger log = LoggerFactory.getLogger(SmsNotificationProvider.class);

    @Value("${app.notification.sms.enabled:false}")
    private boolean enabled;

    public boolean sendSms(String phoneNumber, String message) {
        if (!enabled || phoneNumber == null || phoneNumber.isBlank()) {
            log.info("SMS notification skipped (enabled={}, recipient={}): msg='{}'", enabled, phoneNumber, message);
            return false;
        }

        try {
            log.info("Simulating SMS delivery to={} text='{}'", phoneNumber, message);
            return true;
        } catch (Exception e) {
            log.warn("Failed to dispatch SMS to {}: {}", phoneNumber, e.getMessage());
            return false;
        }
    }

    public boolean isEnabled() {
        return enabled;
    }
}

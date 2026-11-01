package com.pomegranate.backend.service.marketplace.provider;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class PushNotificationProvider {

    private static final Logger log = LoggerFactory.getLogger(PushNotificationProvider.class);

    @Value("${app.notification.push.enabled:false}")
    private boolean enabled;

    public boolean sendPush(String endpoint, String title, String body, String deepLink) {
        if (!enabled || endpoint == null || endpoint.isBlank()) {
            log.info("Push notification skipped (enabled={}, endpoint={}): title='{}'", enabled, endpoint, title);
            return false;
        }

        try {
            log.info("Simulating Web Push delivery to endpoint='{}' title='{}' link='{}'", endpoint, title, deepLink);
            return true;
        } catch (Exception e) {
            log.warn("Failed to dispatch Push notification to endpoint {}: {}", endpoint, e.getMessage());
            return false;
        }
    }

    public boolean isEnabled() {
        return enabled;
    }
}

package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.dto.marketplace.NotificationDTO;
import com.pomegranate.backend.dto.marketplace.NotificationPreferenceDTO;
import com.pomegranate.backend.dto.marketplace.PushSubscriptionRequest;
import com.pomegranate.backend.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface NotificationService {

    void sendNotification(User recipient, String eventType, String title, String message, String relatedEntityType, Long relatedEntityId);

    void sendNotification(User recipient, String eventType, String title, String message, String category, String deepLink, String relatedEntityType, Long relatedEntityId);

    void notifyAdmins(String eventType, String title, String message, String relatedEntityType, Long relatedEntityId);

    List<NotificationDTO> getUserNotifications(String username, boolean unreadOnly);

    Page<NotificationDTO> getUserNotificationsPaginated(String username, String category, Boolean unreadOnly, Pageable pageable);

    long getUnreadCount(String username);

    NotificationDTO markAsRead(String username, Long notificationId);

    void markAllAsRead(String username);

    NotificationPreferenceDTO getPreferences(String username);

    NotificationPreferenceDTO updatePreferences(String username, NotificationPreferenceDTO dto);

    void subscribePush(String username, PushSubscriptionRequest request);

    void unsubscribePush(String username, String endpoint);
}

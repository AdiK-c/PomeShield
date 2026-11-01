package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.dto.marketplace.NotificationDTO;
import com.pomegranate.backend.entity.User;

import java.util.List;

public interface NotificationService {

    void sendNotification(User recipient, String eventType, String title, String message, String relatedEntityType, Long relatedEntityId);

    void notifyAdmins(String eventType, String title, String message, String relatedEntityType, Long relatedEntityId);

    List<NotificationDTO> getUserNotifications(String username, boolean unreadOnly);

    long getUnreadCount(String username);

    NotificationDTO markAsRead(String username, Long notificationId);

    void markAllAsRead(String username);
}

package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.dto.marketplace.NotificationDTO;
import com.pomegranate.backend.entity.Role;
import com.pomegranate.backend.entity.User;
import com.pomegranate.backend.entity.marketplace.MarketplaceNotification;
import com.pomegranate.backend.exception.ForbiddenException;
import com.pomegranate.backend.exception.ResourceNotFoundException;
import com.pomegranate.backend.repository.UserRepository;
import com.pomegranate.backend.repository.marketplace.MarketplaceNotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class NotificationServiceImpl implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationServiceImpl.class);

    private final MarketplaceNotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationServiceImpl(MarketplaceNotificationRepository notificationRepository,
                                   UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    private User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    @Override
    @Transactional
    public void sendNotification(User recipient, String eventType, String title, String message, String relatedEntityType, Long relatedEntityId) {
        if (recipient == null) {
            log.warn("Cannot send notification: recipient is null (event: {})", eventType);
            return;
        }
        MarketplaceNotification notification = new MarketplaceNotification();
        notification.setUser(recipient);
        notification.setRecipientRole(recipient.getRole() != null ? recipient.getRole().name() : "ROLE_FARMER");
        notification.setEventType(eventType);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setRelatedEntityType(relatedEntityType);
        notification.setRelatedEntityId(relatedEntityId);
        notification.setIsRead(false);
        notification.setCreatedAt(Instant.now());
        notificationRepository.save(notification);
        log.info("Notification sent to user {} [event={}, title={}]", recipient.getUsername(), eventType, title);
    }

    @Override
    @Transactional
    public void notifyAdmins(String eventType, String title, String message, String relatedEntityType, Long relatedEntityId) {
        List<User> admins = userRepository.findByRole(Role.ROLE_ADMIN);
        for (User admin : admins) {
            sendNotification(admin, eventType, title, message, relatedEntityType, relatedEntityId);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationDTO> getUserNotifications(String username, boolean unreadOnly) {
        User user = getUserByUsername(username);
        List<MarketplaceNotification> notifications = unreadOnly
                ? notificationRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(user.getId())
                : notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId());

        return notifications.stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public long getUnreadCount(String username) {
        User user = getUserByUsername(username);
        return notificationRepository.countByUserIdAndIsReadFalse(user.getId());
    }

    @Override
    @Transactional
    public NotificationDTO markAsRead(String username, Long notificationId) {
        User user = getUserByUsername(username);
        MarketplaceNotification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found: " + notificationId));

        if (!notification.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("Not authorized to access this notification");
        }

        notification.setIsRead(true);
        notification.setReadAt(Instant.now());
        notification = notificationRepository.save(notification);
        return toDTO(notification);
    }

    @Override
    @Transactional
    public void markAllAsRead(String username) {
        User user = getUserByUsername(username);
        List<MarketplaceNotification> unread = notificationRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(user.getId());
        Instant now = Instant.now();
        for (MarketplaceNotification n : unread) {
            n.setIsRead(true);
            n.setReadAt(now);
        }
        notificationRepository.saveAll(unread);
    }

    private NotificationDTO toDTO(MarketplaceNotification entity) {
        NotificationDTO dto = new NotificationDTO();
        dto.setId(entity.getId());
        dto.setUserId(entity.getUser().getId());
        dto.setRecipientRole(entity.getRecipientRole());
        dto.setEventType(entity.getEventType());
        dto.setTitle(entity.getTitle());
        dto.setMessage(entity.getMessage());
        dto.setRelatedEntityType(entity.getRelatedEntityType());
        dto.setRelatedEntityId(entity.getRelatedEntityId());
        dto.setIsRead(entity.getIsRead());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setReadAt(entity.getReadAt());
        return dto;
    }
}

package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.dto.marketplace.NotificationDTO;
import com.pomegranate.backend.dto.marketplace.NotificationPreferenceDTO;
import com.pomegranate.backend.dto.marketplace.PushSubscriptionRequest;
import com.pomegranate.backend.entity.Role;
import com.pomegranate.backend.entity.User;
import com.pomegranate.backend.entity.marketplace.MarketplaceNotification;
import com.pomegranate.backend.entity.marketplace.NotificationPreference;
import com.pomegranate.backend.entity.marketplace.PushSubscription;
import com.pomegranate.backend.exception.ForbiddenException;
import com.pomegranate.backend.exception.ResourceNotFoundException;
import com.pomegranate.backend.repository.UserRepository;
import com.pomegranate.backend.repository.marketplace.MarketplaceNotificationRepository;
import com.pomegranate.backend.repository.marketplace.NotificationPreferenceRepository;
import com.pomegranate.backend.repository.marketplace.PushSubscriptionRepository;
import com.pomegranate.backend.service.marketplace.provider.EmailNotificationProvider;
import com.pomegranate.backend.service.marketplace.provider.PushNotificationProvider;
import com.pomegranate.backend.service.marketplace.provider.SmsNotificationProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class NotificationServiceImpl implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationServiceImpl.class);

    private final MarketplaceNotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final NotificationPreferenceRepository preferenceRepository;
    private final PushSubscriptionRepository pushSubscriptionRepository;
    private final EmailNotificationProvider emailProvider;
    private final SmsNotificationProvider smsProvider;
    private final PushNotificationProvider pushProvider;

    public NotificationServiceImpl(MarketplaceNotificationRepository notificationRepository,
                                   UserRepository userRepository,
                                   NotificationPreferenceRepository preferenceRepository,
                                   PushSubscriptionRepository pushSubscriptionRepository,
                                   EmailNotificationProvider emailProvider,
                                   SmsNotificationProvider smsProvider,
                                   PushNotificationProvider pushProvider) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.preferenceRepository = preferenceRepository;
        this.pushSubscriptionRepository = pushSubscriptionRepository;
        this.emailProvider = emailProvider;
        this.smsProvider = smsProvider;
        this.pushProvider = pushProvider;
    }

    private User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    @Override
    @Transactional
    public void sendNotification(User recipient, String eventType, String title, String message, String relatedEntityType, Long relatedEntityId) {
        String category = inferCategory(eventType, relatedEntityType);
        String deepLink = inferDeepLink(relatedEntityType, relatedEntityId);
        sendNotification(recipient, eventType, title, message, category, deepLink, relatedEntityType, relatedEntityId);
    }

    @Override
    @Transactional
    public void sendNotification(User recipient, String eventType, String title, String message, String category, String deepLink, String relatedEntityType, Long relatedEntityId) {
        if (recipient == null) {
            log.warn("Cannot send notification: recipient is null (event: {})", eventType);
            return;
        }

        String resolvedCategory = (category != null && !category.isBlank())
                ? category.toUpperCase(Locale.ROOT)
                : inferCategory(eventType, relatedEntityType);

        NotificationPreference preference = preferenceRepository.findByUserId(recipient.getId())
                .orElseGet(() -> {
                    NotificationPreference defaultPref = new NotificationPreference(recipient);
                    return preferenceRepository.save(defaultPref);
                });

        boolean categoryEnabled = isCategoryAlertEnabled(preference, resolvedCategory);

        if (categoryEnabled && Boolean.TRUE.equals(preference.getInAppEnabled())) {
            MarketplaceNotification notification = new MarketplaceNotification();
            notification.setUser(recipient);
            notification.setRecipientRole(recipient.getRole() != null ? recipient.getRole().name() : "ROLE_FARMER");
            notification.setEventType(eventType);
            notification.setTitle(title);
            notification.setMessage(message);
            notification.setCategory(resolvedCategory);
            notification.setDeepLink(deepLink != null ? deepLink : inferDeepLink(relatedEntityType, relatedEntityId));
            notification.setRelatedEntityType(relatedEntityType);
            notification.setRelatedEntityId(relatedEntityId);
            notification.setIsRead(false);
            notification.setCreatedAt(Instant.now());
            notificationRepository.save(notification);
            log.info("In-app notification saved for user {} [cat={}, event={}, title={}]", recipient.getUsername(), resolvedCategory, eventType, title);
        } else {
            log.info("In-app notification suppressed by preferences for user {} [cat={}, inApp={}]", recipient.getUsername(), resolvedCategory, preference.getInAppEnabled());
        }

        if (categoryEnabled && Boolean.TRUE.equals(preference.getEmailEnabled())) {
            try {
                emailProvider.sendEmail(recipient.getEmail(), title, message);
            } catch (Exception ex) {
                log.warn("Failed dispatching email notification to {}: {}", recipient.getEmail(), ex.getMessage());
            }
        }

        if (categoryEnabled && Boolean.TRUE.equals(preference.getSmsEnabled()) && recipient.getPhoneNumber() != null) {
            try {
                smsProvider.sendSms(recipient.getPhoneNumber(), message);
            } catch (Exception ex) {
                log.warn("Failed dispatching SMS notification to {}: {}", recipient.getPhoneNumber(), ex.getMessage());
            }
        }

        if (categoryEnabled && Boolean.TRUE.equals(preference.getPushEnabled())) {
            try {
                List<PushSubscription> subscriptions = pushSubscriptionRepository.findByUserId(recipient.getId());
                for (PushSubscription sub : subscriptions) {
                    pushProvider.sendPush(sub.getEndpoint(), title, message, deepLink);
                }
            } catch (Exception ex) {
                log.warn("Failed dispatching push notification to {}: {}", recipient.getUsername(), ex.getMessage());
            }
        }
    }

    @Override
    @Transactional
    public void notifyAdmins(String eventType, String title, String message, String relatedEntityType, Long relatedEntityId) {
        List<User> admins = userRepository.findByRole(Role.ROLE_ADMIN);
        for (User admin : admins) {
            sendNotification(admin, eventType, title, message, "SYSTEM", inferDeepLink(relatedEntityType, relatedEntityId), relatedEntityType, relatedEntityId);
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
    public Page<NotificationDTO> getUserNotificationsPaginated(String username, String category, Boolean unreadOnly, Pageable pageable) {
        User user = getUserByUsername(username);
        boolean filterUnread = Boolean.TRUE.equals(unreadOnly);
        boolean hasCategory = category != null && !category.isBlank() && !category.equalsIgnoreCase("ALL");

        Page<MarketplaceNotification> page;
        if (hasCategory) {
            String cat = category.toUpperCase(Locale.ROOT);
            page = filterUnread
                    ? notificationRepository.findByUserIdAndCategoryAndIsReadFalseOrderByCreatedAtDesc(user.getId(), cat, pageable)
                    : notificationRepository.findByUserIdAndCategoryOrderByCreatedAtDesc(user.getId(), cat, pageable);
        } else {
            page = filterUnread
                    ? notificationRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(user.getId(), pageable)
                    : notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId(), pageable);
        }

        return page.map(this::toDTO);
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

        if (!Boolean.TRUE.equals(notification.getIsRead())) {
            notification.setIsRead(true);
            notification.setReadAt(Instant.now());
            notification = notificationRepository.save(notification);
        }
        return toDTO(notification);
    }

    @Override
    @Transactional
    public void markAllAsRead(String username) {
        User user = getUserByUsername(username);
        List<MarketplaceNotification> unread = notificationRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(user.getId());
        if (unread.isEmpty()) {
            return;
        }
        Instant now = Instant.now();
        for (MarketplaceNotification n : unread) {
            n.setIsRead(true);
            n.setReadAt(now);
        }
        notificationRepository.saveAll(unread);
    }

    @Override
    @Transactional
    public NotificationPreferenceDTO getPreferences(String username) {
        User user = getUserByUsername(username);
        NotificationPreference preference = preferenceRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    NotificationPreference newPref = new NotificationPreference(user);
                    return preferenceRepository.save(newPref);
                });
        return toPreferenceDTO(preference);
    }

    @Override
    @Transactional
    public NotificationPreferenceDTO updatePreferences(String username, NotificationPreferenceDTO dto) {
        User user = getUserByUsername(username);
        NotificationPreference preference = preferenceRepository.findByUserId(user.getId())
                .orElseGet(() -> new NotificationPreference(user));

        if (dto.getInAppEnabled() != null) preference.setInAppEnabled(dto.getInAppEnabled());
        if (dto.getEmailEnabled() != null) preference.setEmailEnabled(dto.getEmailEnabled());
        if (dto.getSmsEnabled() != null) preference.setSmsEnabled(dto.getSmsEnabled());
        if (dto.getPushEnabled() != null) preference.setPushEnabled(dto.getPushEnabled());
        if (dto.getScanAlertsEnabled() != null) preference.setScanAlertsEnabled(dto.getScanAlertsEnabled());
        if (dto.getTreatmentAlertsEnabled() != null) preference.setTreatmentAlertsEnabled(dto.getTreatmentAlertsEnabled());
        if (dto.getOrderAlertsEnabled() != null) preference.setOrderAlertsEnabled(dto.getOrderAlertsEnabled());
        if (dto.getPaymentAlertsEnabled() != null) preference.setPaymentAlertsEnabled(dto.getPaymentAlertsEnabled());
        if (dto.getSystemAlertsEnabled() != null) preference.setSystemAlertsEnabled(dto.getSystemAlertsEnabled());
        preference.setUpdatedAt(Instant.now());

        preference = preferenceRepository.save(preference);
        return toPreferenceDTO(preference);
    }

    @Override
    @Transactional
    public void subscribePush(String username, PushSubscriptionRequest request) {
        User user = getUserByUsername(username);
        pushSubscriptionRepository.findByUserIdAndEndpoint(user.getId(), request.getEndpoint())
                .ifPresentOrElse(
                        existing -> {
                            existing.setP256dhKey(request.getP256dhKey());
                            existing.setAuthKey(request.getAuthKey());
                            existing.setUserAgent(request.getUserAgent());
                            pushSubscriptionRepository.save(existing);
                        },
                        () -> {
                            PushSubscription sub = new PushSubscription(user, request.getEndpoint(), request.getP256dhKey(), request.getAuthKey(), request.getUserAgent());
                            pushSubscriptionRepository.save(sub);
                        }
                );
    }

    @Override
    @Transactional
    public void unsubscribePush(String username, String endpoint) {
        User user = getUserByUsername(username);
        pushSubscriptionRepository.deleteByUserIdAndEndpoint(user.getId(), endpoint);
    }

    private boolean isCategoryAlertEnabled(NotificationPreference pref, String category) {
        if (pref == null) return true;
        switch (category) {
            case "SCAN_RESULT":
            case "DISEASE_ALERT":
                return Boolean.TRUE.equals(pref.getScanAlertsEnabled());
            case "TREATMENT":
                return Boolean.TRUE.equals(pref.getTreatmentAlertsEnabled());
            case "ORDER":
            case "MARKETPLACE":
                return Boolean.TRUE.equals(pref.getOrderAlertsEnabled());
            case "PAYMENT":
                return Boolean.TRUE.equals(pref.getPaymentAlertsEnabled());
            case "SYSTEM":
            case "SECURITY":
            case "ACCOUNT":
                return Boolean.TRUE.equals(pref.getSystemAlertsEnabled());
            case "EXPERT_REVIEW":
                return Boolean.TRUE.equals(pref.getScanAlertsEnabled());
            default:
                return true;
        }
    }

    private String inferCategory(String eventType, String relatedEntityType) {
        String event = eventType != null ? eventType.toUpperCase(Locale.ROOT) : "";
        String entity = relatedEntityType != null ? relatedEntityType.toUpperCase(Locale.ROOT) : "";

        if (event.contains("SCAN") || entity.contains("SCAN")) return "SCAN_RESULT";
        if (event.contains("DISEASE") || event.contains("OUTBREAK")) return "DISEASE_ALERT";
        if (event.contains("TREATMENT") || entity.contains("TREATMENT")) return "TREATMENT";
        if (event.contains("REVIEW") || event.contains("EXPERT")) return "EXPERT_REVIEW";
        if (event.contains("ORDER") || entity.contains("ORDER")) return "ORDER";
        if (event.contains("PAYMENT") || event.contains("SETTLEMENT") || entity.contains("PAYMENT")) return "PAYMENT";
        if (event.contains("PASSWORD") || event.contains("SECURITY")) return "SECURITY";
        if (event.contains("PROFILE") || event.contains("ACCOUNT")) return "ACCOUNT";
        if (event.contains("DEALER") || event.contains("ADMIN") || event.contains("SYSTEM")) return "SYSTEM";
        return "MARKETPLACE";
    }

    private String inferDeepLink(String relatedEntityType, Long relatedEntityId) {
        if (relatedEntityType == null || relatedEntityId == null) {
            return null;
        }
        String entity = relatedEntityType.toUpperCase(Locale.ROOT);
        switch (entity) {
            case "SCAN":
            case "SCAN_RESULT":
                return "/history";
            case "TREATMENT":
            case "TREATMENT_REQUEST":
                return "/treatments";
            case "ORDER":
                return "/orders";
            case "PAYMENT":
                return "/orders";
            case "PROFILE":
            case "USER":
                return "/profile";
            default:
                return null;
        }
    }

    private NotificationDTO toDTO(MarketplaceNotification entity) {
        NotificationDTO dto = new NotificationDTO();
        dto.setId(entity.getId());
        dto.setUserId(entity.getUser().getId());
        dto.setRecipientRole(entity.getRecipientRole());
        dto.setEventType(entity.getEventType());
        dto.setTitle(entity.getTitle());
        dto.setMessage(entity.getMessage());
        dto.setCategory(entity.getCategory() != null ? entity.getCategory() : "MARKETPLACE");
        dto.setDeepLink(entity.getDeepLink());
        dto.setRelatedEntityType(entity.getRelatedEntityType());
        dto.setRelatedEntityId(entity.getRelatedEntityId());
        dto.setIsRead(entity.getIsRead());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setReadAt(entity.getReadAt());
        return dto;
    }

    private NotificationPreferenceDTO toPreferenceDTO(NotificationPreference pref) {
        NotificationPreferenceDTO dto = new NotificationPreferenceDTO();
        dto.setInAppEnabled(pref.getInAppEnabled());
        dto.setEmailEnabled(pref.getEmailEnabled());
        dto.setSmsEnabled(pref.getSmsEnabled());
        dto.setPushEnabled(pref.getPushEnabled());
        dto.setScanAlertsEnabled(pref.getScanAlertsEnabled());
        dto.setTreatmentAlertsEnabled(pref.getTreatmentAlertsEnabled());
        dto.setOrderAlertsEnabled(pref.getOrderAlertsEnabled());
        dto.setPaymentAlertsEnabled(pref.getPaymentAlertsEnabled());
        dto.setSystemAlertsEnabled(pref.getSystemAlertsEnabled());
        return dto;
    }
}

package com.pomegranate.backend.controller.marketplace;

import com.pomegranate.backend.dto.marketplace.NotificationDTO;
import com.pomegranate.backend.dto.marketplace.NotificationPreferenceDTO;
import com.pomegranate.backend.dto.marketplace.PushSubscriptionRequest;
import com.pomegranate.backend.service.marketplace.NotificationService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<?> getNotifications(
            @RequestParam(value = "unreadOnly", defaultValue = "false") boolean unreadOnly,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size,
            Authentication authentication) {

        if (page != null) {
            int pageSize = (size != null && size > 0) ? size : 20;
            Pageable pageable = PageRequest.of(page, pageSize, Sort.by("createdAt").descending());
            Page<NotificationDTO> pageResult = notificationService.getUserNotificationsPaginated(
                    authentication.getName(), category, unreadOnly, pageable);
            return ResponseEntity.ok(pageResult);
        }

        List<NotificationDTO> list = notificationService.getUserNotifications(authentication.getName(), unreadOnly);
        if (category != null && !category.isBlank() && !category.equalsIgnoreCase("ALL")) {
            list = list.stream()
                    .filter(n -> category.equalsIgnoreCase(n.getCategory()))
                    .collect(Collectors.toList());
        }
        return ResponseEntity.ok(list);
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> getUnreadCount(Authentication authentication) {
        long count = notificationService.getUnreadCount(authentication.getName());
        return ResponseEntity.ok(Map.of("unreadCount", count));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<NotificationDTO> markAsRead(
            @PathVariable("id") Long id,
            Authentication authentication) {
        NotificationDTO dto = notificationService.markAsRead(authentication.getName(), id);
        return ResponseEntity.ok(dto);
    }

    @PostMapping("/mark-all-read")
    public ResponseEntity<Map<String, String>> markAllAsReadLegacy(Authentication authentication) {
        notificationService.markAllAsRead(authentication.getName());
        return ResponseEntity.ok(Map.of("message", "All notifications marked as read"));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<Map<String, String>> markAllAsRead(Authentication authentication) {
        notificationService.markAllAsRead(authentication.getName());
        return ResponseEntity.ok(Map.of("message", "All notifications marked as read"));
    }

    @GetMapping("/preferences")
    public ResponseEntity<NotificationPreferenceDTO> getPreferences(Authentication authentication) {
        NotificationPreferenceDTO prefs = notificationService.getPreferences(authentication.getName());
        return ResponseEntity.ok(prefs);
    }

    @PutMapping("/preferences")
    public ResponseEntity<NotificationPreferenceDTO> updatePreferences(
            @RequestBody NotificationPreferenceDTO dto,
            Authentication authentication) {
        NotificationPreferenceDTO updated = notificationService.updatePreferences(authentication.getName(), dto);
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/push-subscription")
    public ResponseEntity<Map<String, String>> subscribePush(
            @Valid @RequestBody PushSubscriptionRequest request,
            Authentication authentication) {
        notificationService.subscribePush(authentication.getName(), request);
        return ResponseEntity.ok(Map.of("message", "Push notification subscription registered successfully"));
    }

    @DeleteMapping("/push-subscription")
    public ResponseEntity<Map<String, String>> unsubscribePush(
            @RequestParam("endpoint") String endpoint,
            Authentication authentication) {
        notificationService.unsubscribePush(authentication.getName(), endpoint);
        return ResponseEntity.ok(Map.of("message", "Push notification subscription removed successfully"));
    }
}

package com.pomegranate.backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pomegranate.backend.dto.marketplace.NotificationDTO;
import com.pomegranate.backend.dto.request.LoginRequest;
import com.pomegranate.backend.dto.response.AuthResponse;
import com.pomegranate.backend.entity.Role;
import com.pomegranate.backend.entity.User;
import com.pomegranate.backend.entity.marketplace.MarketplaceNotification;
import com.pomegranate.backend.repository.UserRepository;
import com.pomegranate.backend.repository.marketplace.MarketplaceNotificationRepository;
import com.pomegranate.backend.service.marketplace.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public class NotificationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private MarketplaceNotificationRepository notificationRepository;

    @Autowired
    private NotificationService notificationService;

    private String farmerToken;
    private User farmerUser;
    private String adminToken;
    private User adminUser;

    @BeforeEach
    void setUp() throws Exception {
        farmerUser = userRepository.findByUsername("farmer_ramesh").orElseThrow();
        adminUser = userRepository.findByUsername("admin_system").orElseThrow();

        farmerToken = obtainAccessToken("farmer_ramesh", "Pomegranate@2026");
        adminToken = obtainAccessToken("admin_system", "Pomegranate@2026");
    }

    private String obtainAccessToken(String username, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(username, password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readValue(res.getResponse().getContentAsString(), AuthResponse.class).getToken();
    }

    @Test
    @DisplayName("Notification Service - send, query unread count, list, mark single and mark all read")
    void testNotificationLifecycle() throws Exception {
        // Send two notifications to farmer
        notificationService.sendNotification(
                farmerUser,
                "ORDER_CREATED",
                "Order Placed",
                "Order ORD-2026-0001 placed successfully",
                "ORDER",
                101L
        );
        notificationService.sendNotification(
                farmerUser,
                "QUOTATION_RECEIVED",
                "New Quotation",
                "Quotation QUO-201 received",
                "QUOTATION",
                201L
        );

        // 1. Verify unread count via API
        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(2));

        // 2. List notifications via API
        MvcResult listResult = mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andReturn();

        List<NotificationDTO> dtoList = objectMapper.readValue(
                listResult.getResponse().getContentAsString(),
                objectMapper.getTypeFactory().constructCollectionType(List.class, NotificationDTO.class)
        );
        assertThat(dtoList).hasSize(2);
        Long firstId = dtoList.get(0).getId();

        // 3. Mark first notification as read
        mockMvc.perform(patch("/api/v1/notifications/" + firstId + "/read")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isRead").value(true));

        // 4. Verify unread count decreased to 1
        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1));

        // 5. Query unread only
        mockMvc.perform(get("/api/v1/notifications?unreadOnly=true")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // 6. Mark all as read
        mockMvc.perform(post("/api/v1/notifications/mark-all-read")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk());

        // 7. Verify unread count is now 0
        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));
    }

    @Test
    @DisplayName("Admin broadcast notification - notifyAdmins sends to all administrators")
    void testNotifyAdmins() throws Exception {
        notificationService.notifyAdmins(
                "SELLER_APP_SUBMITTED",
                "New Application",
                "Dealer applied for registration",
                "SELLER_APPLICATION",
                999L
        );

        mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventType").value("SELLER_APP_SUBMITTED"));
    }

    @Test
    @DisplayName("Notification privacy - User cannot access or mark read another user's notification")
    void testNotificationPrivacy() throws Exception {
        MarketplaceNotification notif = new MarketplaceNotification();
        notif.setUser(adminUser);
        notif.setEventType("ADMIN_SECRET");
        notif.setTitle("Admin Notice");
        notif.setMessage("Private admin message");
        notif.setIsRead(false);
        notif.setCreatedAt(Instant.now());
        notif = notificationRepository.save(notif);

        // Farmer attempts to mark admin's notification as read -> 403 Forbidden
        mockMvc.perform(patch("/api/v1/notifications/" + notif.getId() + "/read")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Notification preferences - Get and update channel preferences")
    void testNotificationPreferences() throws Exception {
        mockMvc.perform(get("/api/v1/notifications/preferences")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inAppEnabled").value(true))
                .andExpect(jsonPath("$.emailEnabled").value(true));

        com.pomegranate.backend.dto.marketplace.NotificationPreferenceDTO updateDto =
                new com.pomegranate.backend.dto.marketplace.NotificationPreferenceDTO();
        updateDto.setSmsEnabled(true);
        updateDto.setPushEnabled(true);
        updateDto.setScanAlertsEnabled(true);

        mockMvc.perform(put("/api/v1/notifications/preferences")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.smsEnabled").value(true))
                .andExpect(jsonPath("$.pushEnabled").value(true));
    }

    @Test
    @DisplayName("Push Subscription - Register and remove push subscription")
    void testPushSubscriptionLifecycle() throws Exception {
        com.pomegranate.backend.dto.marketplace.PushSubscriptionRequest req =
                new com.pomegranate.backend.dto.marketplace.PushSubscriptionRequest();
        req.setEndpoint("https://fcm.googleapis.com/fcm/send/test-sub-123");
        req.setP256dhKey("test-p256dh-key");
        req.setAuthKey("test-auth-key");
        req.setUserAgent("Mozilla/5.0 Test");

        mockMvc.perform(post("/api/v1/notifications/push-subscription")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").exists());

        mockMvc.perform(delete("/api/v1/notifications/push-subscription")
                        .header("Authorization", "Bearer " + farmerToken)
                        .param("endpoint", "https://fcm.googleapis.com/fcm/send/test-sub-123"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Paginated notifications with category filtering")
    void testPaginatedNotifications() throws Exception {
        notificationService.sendNotification(
                farmerUser, "LEAF_SCAN", "Leaf Scan Finished", "Diagnosis healthy",
                "SCAN_RESULT", "/history", "SCAN", 501L);
        notificationService.sendNotification(
                farmerUser, "OUTBREAK", "Bacterial Blight", "Alert for plot A",
                "DISEASE_ALERT", "/history", "SCAN", 502L);

        mockMvc.perform(get("/api/v1/notifications")
                        .param("page", "0")
                        .param("size", "10")
                        .param("category", "DISEASE_ALERT")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].category").value("DISEASE_ALERT"));
    }
}

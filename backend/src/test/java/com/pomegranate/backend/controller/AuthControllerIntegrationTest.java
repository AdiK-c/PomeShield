package com.pomegranate.backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pomegranate.backend.dto.request.LoginRequest;
import com.pomegranate.backend.dto.request.RegisterRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Should successfully register a new farmer and return JWT token")
    void testRegisterSuccess() throws Exception {
        RegisterRequest req = new RegisterRequest(
                "new_farmer_vijay",
                "vijay.farmer@example.com",
                "SecurePassword123!",
                "Vijay Shinde",
                "+919811223344",
                "mr",
                "ROLE_FARMER"
        );

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.username").value("new_farmer_vijay"))
                .andExpect(jsonPath("$.user.preferredLanguage").value("mr"))
                .andExpect(jsonPath("$.user.role").value("ROLE_FARMER"));
    }

    @Test
    @DisplayName("Should reject registration when username is already taken")
    void testRegisterDuplicateUsername() throws Exception {
        // 'farmer_ramesh' is seeded in V2 migration
        RegisterRequest req = new RegisterRequest(
                "farmer_ramesh",
                "different.email@example.com",
                "Password123!",
                "Another Ramesh",
                null,
                "en",
                "ROLE_FARMER"
        );

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Username 'farmer_ramesh' is already taken"));
    }

    @Test
    @DisplayName("Should successfully authenticate seeded user and access /api/v1/auth/me")
    void testLoginAndGetProfile() throws Exception {
        // Seeded user: farmer_ramesh / Pomegranate@2026
        LoginRequest loginReq = new LoginRequest("farmer_ramesh", "Pomegranate@2026");

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.user.username").value("farmer_ramesh"))
                .andReturn();

        String responseJson = loginResult.getResponse().getContentAsString();
        String token = objectMapper.readTree(responseJson).get("token").asText();
        assertThat(token).isNotBlank();

        // Access protected /me endpoint with Bearer token
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("farmer_ramesh"))
                .andExpect(jsonPath("$.preferredLanguage").value("mr"))
                .andExpect(jsonPath("$.role").value("ROLE_FARMER"));
    }

    @Test
    @DisplayName("Should reject login with invalid credentials")
    void testLoginBadCredentials() throws Exception {
        LoginRequest loginReq = new LoginRequest("farmer_ramesh", "WrongPassword123!");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid username or password"));
    }

    @Test
    @DisplayName("Should reject access to /api/v1/auth/me without token")
    void testGetProfileUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should successfully update current user profile via PUT /api/v1/auth/me")
    void testUpdateProfileSuccess() throws Exception {
        String tempUser = "temp_prof_" + System.currentTimeMillis();
        RegisterRequest regReq = new RegisterRequest(
                tempUser,
                tempUser + "@example.com",
                "Password123!",
                "Original Name",
                "+919822334400",
                "mr",
                "ROLE_FARMER"
        );

        MvcResult regResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(regReq)))
                .andExpect(status().isCreated())
                .andReturn();

        String token = objectMapper.readTree(regResult.getResponse().getContentAsString()).get("token").asText();

        com.pomegranate.backend.dto.request.UpdateProfileRequest updateReq =
                new com.pomegranate.backend.dto.request.UpdateProfileRequest(
                        "Updated Full Name",
                        "+919876543210",
                        "en"
                );

        mockMvc.perform(put("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Updated Full Name"))
                .andExpect(jsonPath("$.phoneNumber").value("+919876543210"))
                .andExpect(jsonPath("$.preferredLanguage").value("en"));
    }

    @Test
    @DisplayName("Should change password successfully via POST /api/v1/auth/change-password")
    void testChangePasswordSuccessAndValidation() throws Exception {
        // Register a temporary user to change password
        String tempUser = "temp_user_pwd_" + System.currentTimeMillis();
        RegisterRequest req = new RegisterRequest(
                tempUser,
                tempUser + "@example.com",
                "OldPassword123!",
                "Temp Farmer",
                "+919822334455",
                "mr",
                "ROLE_FARMER"
        );
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();

        String token = objectMapper.readTree(regRes.getResponse().getContentAsString()).get("token").asText();

        // 1. Reject invalid current password
        com.pomegranate.backend.dto.request.ChangePasswordRequest badOldReq =
                new com.pomegranate.backend.dto.request.ChangePasswordRequest("WrongOldPass123!", "NewPassword456!");
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badOldReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Current password does not match existing password"));

        // 2. Reject same password
        com.pomegranate.backend.dto.request.ChangePasswordRequest samePassReq =
                new com.pomegranate.backend.dto.request.ChangePasswordRequest("OldPassword123!", "OldPassword123!");
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(samePassReq)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("New password cannot be the same as current password"));

        // 3. Successfully change password
        com.pomegranate.backend.dto.request.ChangePasswordRequest validChange =
                new com.pomegranate.backend.dto.request.ChangePasswordRequest("OldPassword123!", "NewPassword456!");
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validChange)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Password changed successfully"));

        // 4. Verify login with new password succeeds
        LoginRequest newLogin = new LoginRequest(tempUser, "NewPassword456!");
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newLogin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isString());
    }
}

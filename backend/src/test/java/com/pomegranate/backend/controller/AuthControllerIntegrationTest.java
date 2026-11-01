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
}

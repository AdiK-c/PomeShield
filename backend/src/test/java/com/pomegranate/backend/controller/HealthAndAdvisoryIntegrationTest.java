package com.pomegranate.backend.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HealthAndAdvisoryIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Should return backend health and AI service connectivity status")
    void testGetHealth() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.databaseStatus").value("UP"));
    }

    @Test
    @DisplayName("Should return backend capabilities and limitations")
    void testGetCapabilities() throws Exception {
        mockMvc.perform(get("/api/v1/capabilities"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.serviceName").isString())
                .andExpect(jsonPath("$.maxUploadSizeMb").value(10))
                .andExpect(jsonPath("$.supportedClasses").isArray())
                .andExpect(jsonPath("$.supportedLanguages").isArray());
    }

    @Test
    @DisplayName("Should return bilingual advisory catalog metadata")
    void testGetAdvisoryCatalog() throws Exception {
        mockMvc.perform(get("/api/v1/advisory"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.supported_classes").isArray())
                .andExpect(jsonPath("$.supported_languages").isArray())
                .andExpect(jsonPath("$.verified_source").value(containsString("Solapur")));
    }

    @Test
    @DisplayName("Should return verified English advisory for bacterial blight")
    void testGetAdvisoryEnglish() throws Exception {
        mockMvc.perform(get("/api/v1/advisory/bacterial_blight").param("lang", "en"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diseaseId").value("bacterial_blight"))
                .andExpect(jsonPath("$.language").value("en"))
                .andExpect(jsonPath("$.commonName").value(containsString("Bacterial Blight")))
                .andExpect(jsonPath("$.source.organization").value(containsString("Solapur")))
                .andExpect(jsonPath("$.reviewStatus").value("verified"));
    }

    @Test
    @DisplayName("Should return verified Marathi advisory for bacterial blight")
    void testGetAdvisoryMarathi() throws Exception {
        mockMvc.perform(get("/api/v1/advisory/bacterial_blight").param("lang", "mr"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diseaseId").value("bacterial_blight"))
                .andExpect(jsonPath("$.language").value("mr"))
                .andExpect(jsonPath("$.commonName").value(containsString("तेल्या रोग")))
                .andExpect(jsonPath("$.reviewStatus").value("verified"));
    }
}

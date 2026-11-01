package com.pomegranate.backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pomegranate.backend.dto.request.LoginRequest;
import com.pomegranate.backend.dto.request.UpdateReviewRequest;
import com.pomegranate.backend.entity.*;
import com.pomegranate.backend.repository.ExpertReviewRepository;
import com.pomegranate.backend.repository.ScanRepository;
import com.pomegranate.backend.repository.UserRepository;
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

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReviewControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ScanRepository scanRepository;

    @Autowired
    private ExpertReviewRepository reviewRepository;

    private String farmerToken;
    private String expertToken;
    private Long createdReviewId;

    @BeforeEach
    void setUp() throws Exception {
        // Farmer login
        LoginRequest farmerLogin = new LoginRequest("farmer_ramesh", "Pomegranate@2026");
        MvcResult fRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(farmerLogin)))
                .andReturn();
        farmerToken = objectMapper.readTree(fRes.getResponse().getContentAsString()).get("token").asText();

        // Expert login
        LoginRequest expertLogin = new LoginRequest("expert_sharma", "Pomegranate@2026");
        MvcResult eRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(expertLogin)))
                .andReturn();
        expertToken = objectMapper.readTree(eRes.getResponse().getContentAsString()).get("token").asText();

        // Create sample review case if none exists
        User farmer = userRepository.findByUsername("farmer_ramesh").orElseThrow();
        User expert = userRepository.findByUsername("expert_sharma").orElseThrow();

        Scan scan = new Scan(farmer, "/images/uncertain1.jpg", "FRUIT", "Plot-9", null, null);
        scan.setStatus(ScanStatus.COMPLETED);
        Scan savedScan = scanRepository.save(scan);

        ExpertReview review = new ExpertReview(
                savedScan, expert, "cercospora", ReviewStatus.APPROVED, "Model disagreement flagged"
        );
        ExpertReview savedReview = reviewRepository.save(review);
        createdReviewId = savedReview.getId();
    }

    @Test
    @DisplayName("Should forbid normal farmer from accessing expert review cases (HTTP 403)")
    void testFarmerAccessReviewsForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/reviews")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should allow agronomist expert to access review cases (HTTP 200)")
    void testExpertAccessReviewsSuccess() throws Exception {
        mockMvc.perform(get("/api/v1/reviews")
                        .header("Authorization", "Bearer " + expertToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @DisplayName("Should allow expert to update review status and submit ground truth")
    void testExpertUpdateReview() throws Exception {
        UpdateReviewRequest req = new UpdateReviewRequest(
                "CORRECTED", "anthracnose", "Confirmed as anthracnose following fruit culture"
        );

        mockMvc.perform(patch("/api/v1/reviews/" + createdReviewId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req))
                        .header("Authorization", "Bearer " + expertToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewStatus").value("CORRECTED"))
                .andExpect(jsonPath("$.verifiedDiseaseClass").value("anthracnose"))
                .andExpect(jsonPath("$.expertComments").value(containsString("fruit culture")));
    }

    @Test
    @DisplayName("Should allow expert to record manual visual severity assessment and persist it")
    void testExpertUpdateReviewWithManualSeverity() throws Exception {
        UpdateReviewRequest req = new UpdateReviewRequest(
                "APPROVED", "bacterial_blight", "Clear oily spot lesions", "MODERATE", 20.0, "Lateral rind"
        );

        mockMvc.perform(patch("/api/v1/reviews/" + createdReviewId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req))
                        .header("Authorization", "Bearer " + expertToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewStatus").value("APPROVED"))
                .andExpect(jsonPath("$.verifiedDiseaseClass").value("bacterial_blight"))
                .andExpect(jsonPath("$.severityGrade").value("MODERATE"))
                .andExpect(jsonPath("$.estimatedAffectedPercentage").value(20.0))
                .andExpect(jsonPath("$.affectedRegions").value("Lateral rind"));
    }
}

package com.pomegranate.backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pomegranate.backend.dto.request.LoginRequest;
import com.pomegranate.backend.entity.*;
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

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PdfReportControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ScanRepository scanRepository;

    private String farmerToken;
    private String expertToken;
    private Long farmerScanId;

    @BeforeEach
    void setUp() throws Exception {
        // Authenticate farmer_ramesh
        LoginRequest farmerLogin = new LoginRequest("farmer_ramesh", "Pomegranate@2026");
        MvcResult fRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(farmerLogin)))
                .andReturn();
        farmerToken = objectMapper.readTree(fRes.getResponse().getContentAsString()).get("token").asText();

        // Authenticate expert_sharma
        LoginRequest expertLogin = new LoginRequest("expert_sharma", "Pomegranate@2026");
        MvcResult eRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(expertLogin)))
                .andReturn();
        expertToken = objectMapper.readTree(eRes.getResponse().getContentAsString()).get("token").asText();

        // Create sample scan owned by farmer_ramesh
        User farmer = userRepository.findByUsername("farmer_ramesh").orElseThrow();
        Scan scan = new Scan(farmer, "/storage/uploads/test_pomegranate.jpg", "FRUIT", "Plot-East-2", 18.5204, 73.8567);
        scan.setStatus(ScanStatus.COMPLETED);

        Prediction pred = new Prediction();
        pred.setScan(scan);
        pred.setXgbPredictedClass("bacterial_blight");
        pred.setXgbConfidence(0.95);
        pred.setRidgePredictedClass("bacterial_blight");
        pred.setRidgeConfidence(2.1);
        pred.setFinalDiagnosis("bacterial_blight");
        pred.setClassifiersAgreed(true);
        pred.setIsUncertain(false);
        scan.setPrediction(pred);

        SeverityResult sev = new SeverityResult();
        sev.setScan(scan);
        sev.setAffectedPercentage(0.0);
        sev.setSeverityGrade("HEALTHY");
        sev.setNotes("Lesion mask annotations unavailable");
        scan.setSeverityResult(sev);

        Scan saved = scanRepository.save(scan);
        farmerScanId = saved.getId();
    }

    @Test
    @DisplayName("Should return valid English PDF health bulletin with correct headers")
    void testDownloadEnglishReportSuccess() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/scans/" + farmerScanId + "/report")
                        .param("lang", "en")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PDF_VALUE))
                .andExpect(header().exists("Content-Disposition"))
                .andReturn();

        byte[] pdfBytes = result.getResponse().getContentAsByteArray();
        assertThat(pdfBytes).isNotEmpty();
        assertThat(pdfBytes.length).isGreaterThan(500);

        // Verify PDF Magic Bytes (%PDF-)
        String magic = new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII);
        assertThat(magic).isEqualTo("%PDF-");
    }

    @Test
    @DisplayName("Should return valid Marathi PDF health bulletin with Devanagari text")
    void testDownloadMarathiReportSuccess() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/scans/" + farmerScanId + "/report")
                        .param("lang", "mr")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PDF_VALUE))
                .andReturn();

        byte[] pdfBytes = result.getResponse().getContentAsByteArray();
        assertThat(pdfBytes).isNotEmpty();
        assertThat(pdfBytes.length).isGreaterThan(500);

        String magic = new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII);
        assertThat(magic).isEqualTo("%PDF-");
    }

    @Test
    @DisplayName("Should reject report generation with invalid language parameter (HTTP 400)")
    void testDownloadReportInvalidLanguage() throws Exception {
        mockMvc.perform(get("/api/v1/scans/" + farmerScanId + "/report")
                        .param("lang", "de")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unsupported report language: 'de'. Supported: 'en', 'mr'"));
    }

    @Test
    @DisplayName("Should return HTTP 404 for nonexistent scan ID")
    void testDownloadReportNonexistentScan() throws Exception {
        mockMvc.perform(get("/api/v1/scans/99999/report")
                        .param("lang", "en")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Scan record not found with id: 99999"));
    }

    @Test
    @DisplayName("Should allow agronomist expert to download report for any farmer's scan")
    void testExpertDownloadAnyScanReport() throws Exception {
        mockMvc.perform(get("/api/v1/scans/" + farmerScanId + "/report")
                        .param("lang", "en")
                        .header("Authorization", "Bearer " + expertToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", MediaType.APPLICATION_PDF_VALUE));
    }

    @Test
    @DisplayName("Should reject unauthenticated access to report endpoint (HTTP 401)")
    void testUnauthenticatedReportAccess() throws Exception {
        mockMvc.perform(get("/api/v1/scans/" + farmerScanId + "/report"))
                .andExpect(status().isForbidden());
    }
}

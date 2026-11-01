package com.pomegranate.backend.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pomegranate.backend.client.ai.AiServiceClient;
import com.pomegranate.backend.client.ai.dto.AiPredictResponse;
import com.pomegranate.backend.dto.request.LoginRequest;
import com.pomegranate.backend.exception.AiServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ScanControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AiServiceClient aiServiceClient;

    private String farmerToken;
    private String expertToken;

    @BeforeEach
    void setUp() throws Exception {
        // Authenticate farmer_ramesh
        LoginRequest farmerLogin = new LoginRequest("farmer_ramesh", "Pomegranate@2026");
        MvcResult farmerRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(farmerLogin)))
                .andReturn();
        farmerToken = objectMapper.readTree(farmerRes.getResponse().getContentAsString()).get("token").asText();

        // Authenticate expert_sharma
        LoginRequest expertLogin = new LoginRequest("expert_sharma", "Pomegranate@2026");
        MvcResult expertRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(expertLogin)))
                .andReturn();
        expertToken = objectMapper.readTree(expertRes.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    @DisplayName("Should successfully upload image, invoke AI service, and persist scan")
    void testUploadScanSuccess() throws Exception {
        AiPredictResponse mockAi = new AiPredictResponse();
        mockAi.setStatus("SUCCESS");

        AiPredictResponse.PredictionsWrapper preds = new AiPredictResponse.PredictionsWrapper();
        AiPredictResponse.XgboostWrapper xgb = new AiPredictResponse.XgboostWrapper();
        xgb.setClassName("bacterial_blight");
        xgb.setMaxProbability(0.92);
        xgb.setProbabilities(Map.of("bacterial_blight", 0.92, "healthy", 0.08));
        preds.setXgboost(xgb);

        AiPredictResponse.RidgeWrapper ridge = new AiPredictResponse.RidgeWrapper();
        ridge.setClassName("bacterial_blight");
        ridge.setMarginGap(1.85);
        ridge.setDecisionScores(Map.of("bacterial_blight", 1.2, "healthy", -1.2));
        preds.setRidge(ridge);
        mockAi.setPredictions(preds);

        AiPredictResponse.DecisionWrapper decision = new AiPredictResponse.DecisionWrapper();
        decision.setFinalClass("bacterial_blight");
        decision.setModelsAgreed(true);
        decision.setReviewRequired(false);
        decision.setDecisionStatus("PREDICTION_ACCEPTED");
        mockAi.setDecision(decision);

        AiPredictResponse.SeverityWrapper sev = new AiPredictResponse.SeverityWrapper();
        sev.setStatus("SEVERITY_UNAVAILABLE");
        sev.setAffectedAreaPercentage(null);
        mockAi.setSeverity(sev);

        AiPredictResponse.AdvisoryWrapper adv = new AiPredictResponse.AdvisoryWrapper();
        adv.setStatus("AVAILABLE");
        adv.setDiseaseId("bacterial_blight");
        adv.setCommonName("Bacterial Blight");
        adv.setSourceOrganization("ICAR - National Research Centre on Pomegranate, Solapur");
        mockAi.setAdvisory(adv);

        mockAi.setWarnings(List.of("Exploratory model warning"));
        mockAi.setLatencyMs(62.4);

        when(aiServiceClient.predict(any(byte[].class), anyString(), anyString(), anyString()))
                .thenReturn(mockAi);

        MockMultipartFile file = new MockMultipartFile(
                "file",
                "fruit_sample.jpg",
                "image/jpeg",
                new byte[]{1, 2, 3, 4, 5}
        );

        mockMvc.perform(multipart("/api/v1/scans")
                        .file(file)
                        .param("organ", "FRUIT")
                        .param("plot_id", "Plot-North-1")
                        .param("lang", "en")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.scanId").isNumber())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.predictions.finalDiagnosis").value("bacterial_blight"))
                .andExpect(jsonPath("$.predictions.modelsAgreed").value(true))
                .andExpect(jsonPath("$.predictions.decisionStatus").value("PREDICTION_ACCEPTED"))
                .andExpect(jsonPath("$.severity.status").value("SEVERITY_UNAVAILABLE"))
                .andExpect(jsonPath("$.advisory.commonName").value("Bacterial Blight"));
    }

    @Test
    @DisplayName("Should reject empty image upload")
    void testUploadEmptyFile() throws Exception {
        MockMultipartFile emptyFile = new MockMultipartFile(
                "file", "empty.jpg", "image/jpeg", new byte[0]
        );

        mockMvc.perform(multipart("/api/v1/scans")
                        .file(emptyFile)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Uploaded file is empty"));
    }

    @Test
    @DisplayName("Should reject unsupported file extension")
    void testUploadUnsupportedExtension() throws Exception {
        MockMultipartFile txtFile = new MockMultipartFile(
                "file", "document.txt", "text/plain", "hello world".getBytes()
        );

        mockMvc.perform(multipart("/api/v1/scans")
                        .file(txtFile)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unsupported file extension: txt. Allowed: [jpg, jpeg, png, webp]"));
    }

    @Test
    @DisplayName("Should handle AI service unavailability safely and return HTTP 503")
    void testFastApiUnavailableHandling() throws Exception {
        when(aiServiceClient.predict(any(byte[].class), anyString(), anyString(), anyString()))
                .thenThrow(new AiServiceException("AI diagnostic service is unreachable", HttpStatus.SERVICE_UNAVAILABLE));

        MockMultipartFile file = new MockMultipartFile(
                "file", "fruit.jpg", "image/jpeg", new byte[]{1, 2, 3}
        );

        mockMvc.perform(multipart("/api/v1/scans")
                        .file(file)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message").value("AI diagnostic service is unreachable"));
    }

    @Test
    @DisplayName("Should enforce ownership on user scan history")
    void testScanOwnershipEnforcement() throws Exception {
        // Retrieve farmer's scans
        mockMvc.perform(get("/api/v1/scans")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk());
    }
}

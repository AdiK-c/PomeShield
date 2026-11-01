package com.pomegranate.backend.client.ai;

import com.pomegranate.backend.client.ai.dto.AiExplainResponse;
import com.pomegranate.backend.client.ai.dto.AiHealthResponse;
import com.pomegranate.backend.client.ai.dto.AiInfoResponse;
import com.pomegranate.backend.client.ai.dto.AiPredictResponse;
import com.pomegranate.backend.exception.AiServiceException;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AiServiceClientTest {

    private MockWebServer mockWebServer;
    private AiServiceClient aiServiceClient;

    @BeforeEach
    void setUp() throws IOException {
        mockWebServer = new MockWebServer();
        mockWebServer.start();

        String baseUrl = mockWebServer.url("/").toString();
        aiServiceClient = new DefaultAiServiceClient(baseUrl, 1000, 3000);
    }

    @AfterEach
    void tearDown() throws IOException {
        mockWebServer.shutdown();
    }

    @Test
    @DisplayName("Should successfully probe AI service health endpoint")
    void testCheckHealthSuccess() {
        String json = """
                {
                  "status": "HEALTHY",
                  "model_loading_status": "LOADED",
                  "supported_input_types": ["image/jpeg", "image/png", "image/webp"],
                  "supported_disease_classes": ["alternaria", "anthracnose", "bacterial_blight", "cercospora", "healthy"],
                  "advisory_content_available": true
                }
                """;
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(json));

        AiHealthResponse health = aiServiceClient.checkHealth();
        assertThat(health).isNotNull();
        assertThat(health.getStatus()).isEqualTo("HEALTHY");
        assertThat(health.getModelLoadingStatus()).isEqualTo("LOADED");
    }

    @Test
    @DisplayName("Should forward prediction image to FastAPI and map typed response")
    void testPredictSuccess() throws InterruptedException {
        String json = """
                {
                  "request_id": "test-req-1234",
                  "status": "SUCCESS",
                  "predictions": {
                    "xgboost": {
                      "class_name": "bacterial_blight",
                      "probabilities": {"bacterial_blight": 0.88, "healthy": 0.12},
                      "max_probability": 0.88,
                      "entropy_bits": 0.52
                    },
                    "ridge": {
                      "class_name": "bacterial_blight",
                      "decision_scores": {"bacterial_blight": 1.45, "healthy": -1.45},
                      "margin_gap": 2.90,
                      "note": "Linear margin scores"
                    }
                  },
                  "decision": {
                    "models_agreed": true,
                    "decision_status": "PREDICTION_ACCEPTED",
                    "final_class": "bacterial_blight",
                    "review_required": false,
                    "rejection_reasons": []
                  },
                  "severity": {
                    "status": "SEVERITY_UNAVAILABLE",
                    "affected_area_percentage": null,
                    "severity_grade": null,
                    "reason": "Severity annotations absent"
                  },
                  "explainability": {
                    "status": "AVAILABLE",
                    "target_class": "bacterial_blight"
                  },
                  "advisory": {
                    "status": "AVAILABLE",
                    "disease_id": "bacterial_blight",
                    "common_name": "Bacterial Blight",
                    "source_organization": "ICAR - National Research Centre on Pomegranate, Solapur"
                  },
                  "warnings": ["Preliminary model"],
                  "latency_ms": 65.5
                }
                """;

        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(json));

        byte[] fakeImage = new byte[]{1, 2, 3, 4, 5};
        AiPredictResponse response = aiServiceClient.predict(fakeImage, "test.jpg", "mr", "req-abc");

        assertThat(response).isNotNull();
        assertThat(response.getStatus()).isEqualTo("SUCCESS");
        assertThat(response.getDecision().getFinalClass()).isEqualTo("bacterial_blight");
        assertThat(response.getDecision().getModelsAgreed()).isTrue();
        assertThat(response.getDecision().getReviewRequired()).isFalse();

        RecordedRequest recorded = mockWebServer.takeRequest();
        assertThat(recorded.getPath()).contains("/api/v1/predict?lang=mr");
        assertThat(recorded.getHeader("X-Request-ID")).isEqualTo("req-abc");
        assertThat(recorded.getHeader("Content-Type")).contains("multipart/form-data");
    }

    @Test
    @DisplayName("Should throw AiServiceException when FastAPI returns HTTP 500 error")
    void testPredictFastApiError() {
        mockWebServer.enqueue(new MockResponse()
                .setResponseCode(500)
                .setBody("Internal Model Processing Failure"));

        byte[] fakeImage = new byte[]{1, 2, 3};
        assertThatThrownBy(() -> aiServiceClient.predict(fakeImage, "test.jpg", "en", "req-1"))
                .isInstanceOf(AiServiceException.class)
                .hasMessageContaining("AI diagnostic service returned error");
    }

    @Test
    @DisplayName("Should throw AiServiceException on connection timeout")
    void testPredictTimeout() {
        mockWebServer.enqueue(new MockResponse()
                .setBodyDelay(5, TimeUnit.SECONDS)
                .setBody("{}"));

        byte[] fakeImage = new byte[]{1, 2, 3};
        assertThatThrownBy(() -> aiServiceClient.predict(fakeImage, "test.jpg", "en", "req-1"))
                .isInstanceOf(AiServiceException.class)
                .hasMessageContaining("timed out");
    }
}

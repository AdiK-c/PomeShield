package com.pomegranate.backend.client.ai;

import com.pomegranate.backend.client.ai.dto.AiExplainResponse;
import com.pomegranate.backend.client.ai.dto.AiHealthResponse;
import com.pomegranate.backend.client.ai.dto.AiInfoResponse;
import com.pomegranate.backend.client.ai.dto.AiPredictResponse;

public interface AiServiceClient {

    AiHealthResponse checkHealth();

    AiInfoResponse getInfo();

    AiPredictResponse predict(byte[] imageBytes, String filename, String language, String requestId);

    AiPredictResponse predict(byte[] imageBytes, String filename, String language, String requestId, String organ);

    AiExplainResponse explain(byte[] imageBytes, String filename, String targetClass, String requestId);

    String getBaseUrl();
}

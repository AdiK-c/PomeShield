package com.pomegranate.backend.controller;

import com.pomegranate.backend.client.ai.AiServiceClient;
import com.pomegranate.backend.client.ai.dto.AiHealthResponse;
import com.pomegranate.backend.client.ai.dto.AiInfoResponse;
import com.pomegranate.backend.dto.response.CapabilitiesResponseDto;
import com.pomegranate.backend.dto.response.HealthResponseDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class HealthController {

    private final AiServiceClient aiServiceClient;

    public HealthController(AiServiceClient aiServiceClient) {
        this.aiServiceClient = aiServiceClient;
    }

    @GetMapping("/health")
    public ResponseEntity<HealthResponseDto> getHealth() {
        AiHealthResponse aiHealth = aiServiceClient.checkHealth();
        String aiStatus = (aiHealth != null && "HEALTHY".equalsIgnoreCase(aiHealth.getStatus())) ?
                "UP" : "DOWN";

        HealthResponseDto response = new HealthResponseDto(
                "UP",
                Instant.now(),
                "1.0.0",
                "UP",
                aiStatus,
                Map.of(
                        "service", "Pomegranate Enterprise Spring Boot Backend",
                        "ai_service_url", aiServiceClient.getBaseUrl(),
                        "ai_service_healthy", "UP".equals(aiStatus)
                )
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/capabilities")
    public ResponseEntity<CapabilitiesResponseDto> getCapabilities() {
        AiInfoResponse aiInfo = aiServiceClient.getInfo();

        CapabilitiesResponseDto dto = new CapabilitiesResponseDto();
        dto.setServiceName("Pomegranate Crop Disease Detection & Intelligent Advisory System");
        dto.setVersion("1.0.0");
        dto.setAcceptedImageTypes(Arrays.asList("image/jpeg", "image/png", "image/webp"));
        dto.setMaxUploadSizeMb(10);
        dto.setSupportedClasses(Arrays.asList("alternaria", "anthracnose", "bacterial_blight", "cercospora", "healthy"));
        dto.setSupportedLanguages(Arrays.asList("en", "mr"));
        dto.setAiServiceHealthy(aiInfo != null);

        if (aiInfo != null) {
            dto.setModelMetadata(aiInfo.getModelMetadata());
            dto.setExplicitLimitations(aiInfo.getExplicitLimitations());
        } else {
            dto.setExplicitLimitations(List.of(
                    "AI microservice is currently unreachable. Image inference operations are temporarily offline."
            ));
        }

        return ResponseEntity.ok(dto);
    }
}

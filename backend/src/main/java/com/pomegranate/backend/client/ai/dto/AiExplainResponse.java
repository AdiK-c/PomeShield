package com.pomegranate.backend.client.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class AiExplainResponse {

    @JsonProperty("request_id")
    private String requestId;

    @JsonProperty("explanation_method")
    private String explanationMethod;

    @JsonProperty("explanation_status")
    private String explanationStatus;

    @JsonProperty("target_class")
    private String targetClass;

    @JsonProperty("gradcam_heatmap_base64")
    private String gradcamHeatmapBase64;

    @JsonProperty("important_limitations")
    private List<String> importantLimitations;

    public AiExplainResponse() {}

    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }

    public String getExplanationMethod() { return explanationMethod; }
    public void setExplanationMethod(String explanationMethod) { this.explanationMethod = explanationMethod; }

    public String getExplanationStatus() { return explanationStatus; }
    public void setExplanationStatus(String explanationStatus) { this.explanationStatus = explanationStatus; }

    public String getTargetClass() { return targetClass; }
    public void setTargetClass(String targetClass) { this.targetClass = targetClass; }

    public String getGradcamHeatmapBase64() { return gradcamHeatmapBase64; }
    public void setGradcamHeatmapBase64(String gradcamHeatmapBase64) { this.gradcamHeatmapBase64 = gradcamHeatmapBase64; }

    public List<String> getImportantLimitations() { return importantLimitations; }
    public void setImportantLimitations(List<String> importantLimitations) { this.importantLimitations = importantLimitations; }
}

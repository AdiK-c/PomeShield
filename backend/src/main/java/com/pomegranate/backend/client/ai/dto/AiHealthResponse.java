package com.pomegranate.backend.client.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public class AiHealthResponse {

    private String status;

    @JsonProperty("model_loading_status")
    private String modelLoadingStatus;

    @JsonProperty("model_versions")
    private Map<String, String> modelVersions;

    @JsonProperty("supported_input_types")
    private List<String> supportedInputTypes;

    @JsonProperty("supported_disease_classes")
    private List<String> supportedDiseaseClasses;

    @JsonProperty("advisory_content_available")
    private Boolean advisoryContentAvailable;

    public AiHealthResponse() {}

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getModelLoadingStatus() { return modelLoadingStatus; }
    public void setModelLoadingStatus(String modelLoadingStatus) { this.modelLoadingStatus = modelLoadingStatus; }

    public Map<String, String> getModelVersions() { return modelVersions; }
    public void setModelVersions(Map<String, String> modelVersions) { this.modelVersions = modelVersions; }

    public List<String> getSupportedInputTypes() { return supportedInputTypes; }
    public void setSupportedInputTypes(List<String> supportedInputTypes) { this.supportedInputTypes = supportedInputTypes; }

    public List<String> getSupportedDiseaseClasses() { return supportedDiseaseClasses; }
    public void setSupportedDiseaseClasses(List<String> supportedDiseaseClasses) { this.supportedDiseaseClasses = supportedDiseaseClasses; }

    public Boolean getAdvisoryContentAvailable() { return advisoryContentAvailable; }
    public void setAdvisoryContentAvailable(Boolean advisoryContentAvailable) { this.advisoryContentAvailable = advisoryContentAvailable; }
}

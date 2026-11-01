package com.pomegranate.backend.dto.response;

import java.util.List;
import java.util.Map;

public class CapabilitiesResponseDto {

    private String serviceName;
    private String version;
    private List<String> acceptedImageTypes;
    private int maxUploadSizeMb;
    private List<String> supportedClasses;
    private List<String> supportedLanguages;
    private boolean aiServiceHealthy;
    private Map<String, Object> modelMetadata;
    private List<String> explicitLimitations;

    public CapabilitiesResponseDto() {}

    public String getServiceName() { return serviceName; }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public List<String> getAcceptedImageTypes() { return acceptedImageTypes; }
    public void setAcceptedImageTypes(List<String> acceptedImageTypes) { this.acceptedImageTypes = acceptedImageTypes; }

    public int getMaxUploadSizeMb() { return maxUploadSizeMb; }
    public void setMaxUploadSizeMb(int maxUploadSizeMb) { this.maxUploadSizeMb = maxUploadSizeMb; }

    public List<String> getSupportedClasses() { return supportedClasses; }
    public void setSupportedClasses(List<String> supportedClasses) { this.supportedClasses = supportedClasses; }

    public List<String> getSupportedLanguages() { return supportedLanguages; }
    public void setSupportedLanguages(List<String> supportedLanguages) { this.supportedLanguages = supportedLanguages; }

    public boolean isAiServiceHealthy() { return aiServiceHealthy; }
    public void setAiServiceHealthy(boolean aiServiceHealthy) { this.aiServiceHealthy = aiServiceHealthy; }

    public Map<String, Object> getModelMetadata() { return modelMetadata; }
    public void setModelMetadata(Map<String, Object> modelMetadata) { this.modelMetadata = modelMetadata; }

    public List<String> getExplicitLimitations() { return explicitLimitations; }
    public void setExplicitLimitations(List<String> explicitLimitations) { this.explicitLimitations = explicitLimitations; }
}

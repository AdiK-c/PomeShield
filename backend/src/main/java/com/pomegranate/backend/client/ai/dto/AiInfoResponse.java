package com.pomegranate.backend.client.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public class AiInfoResponse {

    @JsonProperty("service_name")
    private String serviceName;

    private String version;

    @JsonProperty("accepted_image_types")
    private List<String> acceptedImageTypes;

    @JsonProperty("max_upload_size_mb")
    private Integer maxUploadSizeMb;

    @JsonProperty("model_metadata")
    private Map<String, Object> modelMetadata;

    @JsonProperty("explicit_limitations")
    private List<String> explicitLimitations;

    public AiInfoResponse() {}

    public String getServiceName() { return serviceName; }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public List<String> getAcceptedImageTypes() { return acceptedImageTypes; }
    public void setAcceptedImageTypes(List<String> acceptedImageTypes) { this.acceptedImageTypes = acceptedImageTypes; }

    public Integer getMaxUploadSizeMb() { return maxUploadSizeMb; }
    public void setMaxUploadSizeMb(Integer maxUploadSizeMb) { this.maxUploadSizeMb = maxUploadSizeMb; }

    public Map<String, Object> getModelMetadata() { return modelMetadata; }
    public void setModelMetadata(Map<String, Object> modelMetadata) { this.modelMetadata = modelMetadata; }

    public List<String> getExplicitLimitations() { return explicitLimitations; }
    public void setExplicitLimitations(List<String> explicitLimitations) { this.explicitLimitations = explicitLimitations; }
}

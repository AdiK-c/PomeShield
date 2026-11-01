package com.pomegranate.backend.dto.response;

import java.time.Instant;
import java.util.Map;

public class HealthResponseDto {

    private String status;
    private Instant timestamp;
    private String version;
    private String databaseStatus;
    private String aiServiceStatus;
    private Map<String, Object> details;

    public HealthResponseDto() {}

    public HealthResponseDto(String status, Instant timestamp, String version, String databaseStatus, String aiServiceStatus, Map<String, Object> details) {
        this.status = status;
        this.timestamp = timestamp;
        this.version = version;
        this.databaseStatus = databaseStatus;
        this.aiServiceStatus = aiServiceStatus;
        this.details = details;
    }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public String getDatabaseStatus() { return databaseStatus; }
    public void setDatabaseStatus(String databaseStatus) { this.databaseStatus = databaseStatus; }

    public String getAiServiceStatus() { return aiServiceStatus; }
    public void setAiServiceStatus(String aiServiceStatus) { this.aiServiceStatus = aiServiceStatus; }

    public Map<String, Object> getDetails() { return details; }
    public void setDetails(Map<String, Object> details) { this.details = details; }
}

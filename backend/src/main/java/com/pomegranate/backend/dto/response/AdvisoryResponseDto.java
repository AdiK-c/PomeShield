package com.pomegranate.backend.dto.response;

import java.time.LocalDate;

public class AdvisoryResponseDto {

    private String diseaseId;
    private String language;
    private String commonName;
    private String causalOrganism;
    private String symptoms;
    private String conditionsFavoring;
    private String preventiveMeasures;
    private String culturalPractices;
    private String managementGuidance;
    private String monitoringGuidance;
    private String whenToConsultExpert;
    private SourceMetadata source;
    private String reviewStatus;
    private LocalDate lastReviewedDate;
    private String disclaimer;

    public AdvisoryResponseDto() {}

    public static class SourceMetadata {
        private String title;
        private String organization;
        private String url;
        private String publicationDate;
        private String accessDate;

        public SourceMetadata() {}

        public SourceMetadata(String title, String organization, String url, String publicationDate, String accessDate) {
            this.title = title;
            this.organization = organization;
            this.url = url;
            this.publicationDate = publicationDate;
            this.accessDate = accessDate;
        }

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getOrganization() { return organization; }
        public void setOrganization(String organization) { this.organization = organization; }

        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }

        public String getPublicationDate() { return publicationDate; }
        public void setPublicationDate(String publicationDate) { this.publicationDate = publicationDate; }

        public String getAccessDate() { return accessDate; }
        public void setAccessDate(String accessDate) { this.accessDate = accessDate; }
    }

    public String getDiseaseId() { return diseaseId; }
    public void setDiseaseId(String diseaseId) { this.diseaseId = diseaseId; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public String getCommonName() { return commonName; }
    public void setCommonName(String commonName) { this.commonName = commonName; }

    public String getCausalOrganism() { return causalOrganism; }
    public void setCausalOrganism(String causalOrganism) { this.causalOrganism = causalOrganism; }

    public String getSymptoms() { return symptoms; }
    public void setSymptoms(String symptoms) { this.symptoms = symptoms; }

    public String getConditionsFavoring() { return conditionsFavoring; }
    public void setConditionsFavoring(String conditionsFavoring) { this.conditionsFavoring = conditionsFavoring; }

    public String getPreventiveMeasures() { return preventiveMeasures; }
    public void setPreventiveMeasures(String preventiveMeasures) { this.preventiveMeasures = preventiveMeasures; }

    public String getCulturalPractices() { return culturalPractices; }
    public void setCulturalPractices(String culturalPractices) { this.culturalPractices = culturalPractices; }

    public String getManagementGuidance() { return managementGuidance; }
    public void setManagementGuidance(String managementGuidance) { this.managementGuidance = managementGuidance; }

    public String getMonitoringGuidance() { return monitoringGuidance; }
    public void setMonitoringGuidance(String monitoringGuidance) { this.monitoringGuidance = monitoringGuidance; }

    public String getWhenToConsultExpert() { return whenToConsultExpert; }
    public void setWhenToConsultExpert(String whenToConsultExpert) { this.whenToConsultExpert = whenToConsultExpert; }

    public SourceMetadata getSource() { return source; }
    public void setSource(SourceMetadata source) { this.source = source; }

    public String getReviewStatus() { return reviewStatus; }
    public void setReviewStatus(String reviewStatus) { this.reviewStatus = reviewStatus; }

    public LocalDate getLastReviewedDate() { return lastReviewedDate; }
    public void setLastReviewedDate(LocalDate lastReviewedDate) { this.lastReviewedDate = lastReviewedDate; }

    public String getDisclaimer() { return disclaimer; }
    public void setDisclaimer(String disclaimer) { this.disclaimer = disclaimer; }
}

package com.pomegranate.backend.dto.response;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ScanResponseDto {

    private Long scanId;
    private String status;
    private String organType;
    private String plotIdentifier;
    private Instant scannedAt;
    private String imagePath;
    private PredictionSummary predictions;
    private SeveritySummary severity;
    private AdvisorySummary advisory;
    private List<String> warnings = new ArrayList<>();
    private Long reviewId;

    public ScanResponseDto() {}

    public static class PredictionSummary {
        private String xgboostClass;
        private Double xgboostConfidence;
        private Map<String, Double> xgboostProbabilities;
        private String ridgeClass;
        private Double ridgeConfidence;
        private Map<String, Double> ridgeDecisionScores;
        private Boolean modelsAgreed;
        private String finalDiagnosis;
        private String decisionStatus;
        private Boolean reviewRequired;
        private String uncertaintyReason;

        public PredictionSummary() {}

        public String getXgboostClass() { return xgboostClass; }
        public void setXgboostClass(String xgboostClass) { this.xgboostClass = xgboostClass; }

        public Double getXgboostConfidence() { return xgboostConfidence; }
        public void setXgboostConfidence(Double xgboostConfidence) { this.xgboostConfidence = xgboostConfidence; }

        public Map<String, Double> getXgboostProbabilities() { return xgboostProbabilities; }
        public void setXgboostProbabilities(Map<String, Double> xgboostProbabilities) { this.xgboostProbabilities = xgboostProbabilities; }

        public String getRidgeClass() { return ridgeClass; }
        public void setRidgeClass(String ridgeClass) { this.ridgeClass = ridgeClass; }

        public Double getRidgeConfidence() { return ridgeConfidence; }
        public void setRidgeConfidence(Double ridgeConfidence) { this.ridgeConfidence = ridgeConfidence; }

        public Map<String, Double> getRidgeDecisionScores() { return ridgeDecisionScores; }
        public void setRidgeDecisionScores(Map<String, Double> ridgeDecisionScores) { this.ridgeDecisionScores = ridgeDecisionScores; }

        public Boolean getModelsAgreed() { return modelsAgreed; }
        public void setModelsAgreed(Boolean modelsAgreed) { this.modelsAgreed = modelsAgreed; }

        public String getFinalDiagnosis() { return finalDiagnosis; }
        public void setFinalDiagnosis(String finalDiagnosis) { this.finalDiagnosis = finalDiagnosis; }

        public String getDecisionStatus() { return decisionStatus; }
        public void setDecisionStatus(String decisionStatus) { this.decisionStatus = decisionStatus; }

        public Boolean getReviewRequired() { return reviewRequired; }
        public void setReviewRequired(Boolean reviewRequired) { this.reviewRequired = reviewRequired; }

        public String getUncertaintyReason() { return uncertaintyReason; }
        public void setUncertaintyReason(String uncertaintyReason) { this.uncertaintyReason = uncertaintyReason; }
    }

    public static class SeveritySummary {
        private String status;
        private Double affectedPercentage;
        private String severityGrade;
        private String assessmentMethod;
        private String reviewerName;
        private String affectedRegions;
        private String notes;

        public SeveritySummary() {}

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public Double getAffectedPercentage() { return affectedPercentage; }
        public void setAffectedPercentage(Double affectedPercentage) { this.affectedPercentage = affectedPercentage; }

        public String getSeverityGrade() { return severityGrade; }
        public void setSeverityGrade(String severityGrade) { this.severityGrade = severityGrade; }

        public String getAssessmentMethod() { return assessmentMethod; }
        public void setAssessmentMethod(String assessmentMethod) { this.assessmentMethod = assessmentMethod; }

        public String getReviewerName() { return reviewerName; }
        public void setReviewerName(String reviewerName) { this.reviewerName = reviewerName; }

        public String getAffectedRegions() { return affectedRegions; }
        public void setAffectedRegions(String affectedRegions) { this.affectedRegions = affectedRegions; }

        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public static class AdvisorySummary {
        private String status;
        private String diseaseId;
        private String commonName;
        private String symptoms;
        private String sourceOrganization;

        public AdvisorySummary() {}

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getDiseaseId() { return diseaseId; }
        public void setDiseaseId(String diseaseId) { this.diseaseId = diseaseId; }

        public String getCommonName() { return commonName; }
        public void setCommonName(String commonName) { this.commonName = commonName; }

        public String getSymptoms() { return symptoms; }
        public void setSymptoms(String symptoms) { this.symptoms = symptoms; }

        public String getSourceOrganization() { return sourceOrganization; }
        public void setSourceOrganization(String sourceOrganization) { this.sourceOrganization = sourceOrganization; }
    }

    public Long getScanId() { return scanId; }
    public void setScanId(Long scanId) { this.scanId = scanId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getOrganType() { return organType; }
    public void setOrganType(String organType) { this.organType = organType; }

    public String getPlotIdentifier() { return plotIdentifier; }
    public void setPlotIdentifier(String plotIdentifier) { this.plotIdentifier = plotIdentifier; }

    public Instant getScannedAt() { return scannedAt; }
    public void setScannedAt(Instant scannedAt) { this.scannedAt = scannedAt; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    public PredictionSummary getPredictions() { return predictions; }
    public void setPredictions(PredictionSummary predictions) { this.predictions = predictions; }

    public SeveritySummary getSeverity() { return severity; }
    public void setSeverity(SeveritySummary severity) { this.severity = severity; }

    public AdvisorySummary getAdvisory() { return advisory; }
    public void setAdvisory(AdvisorySummary advisory) { this.advisory = advisory; }

    public List<String> getWarnings() { return warnings; }
    public void setWarnings(List<String> warnings) { this.warnings = warnings; }

    public Long getReviewId() { return reviewId; }
    public void setReviewId(Long reviewId) { this.reviewId = reviewId; }
}

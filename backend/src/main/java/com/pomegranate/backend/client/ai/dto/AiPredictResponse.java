package com.pomegranate.backend.client.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public class AiPredictResponse {

    @JsonProperty("request_id")
    private String requestId;

    private String status;

    private PredictionsWrapper predictions;

    private DecisionWrapper decision;

    private SeverityWrapper severity;

    private ExplainabilityWrapper explainability;

    private AdvisoryWrapper advisory;

    private List<String> warnings;

    @JsonProperty("latency_ms")
    private Double latencyMs;

    public AiPredictResponse() {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PredictionsWrapper {
        private XgboostWrapper xgboost;
        private RidgeWrapper ridge;

        public PredictionsWrapper() {}

        public XgboostWrapper getXgboost() { return xgboost; }
        public void setXgboost(XgboostWrapper xgboost) { this.xgboost = xgboost; }

        public RidgeWrapper getRidge() { return ridge; }
        public void setRidge(RidgeWrapper ridge) { this.ridge = ridge; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class XgboostWrapper {
        @JsonProperty("class_name")
        private String className;

        private Map<String, Double> probabilities;

        @JsonProperty("max_probability")
        private Double maxProbability;

        @JsonProperty("entropy_bits")
        private Double entropyBits;

        public XgboostWrapper() {}

        public String getClassName() { return className; }
        public void setClassName(String className) { this.className = className; }

        public Map<String, Double> getProbabilities() { return probabilities; }
        public void setProbabilities(Map<String, Double> probabilities) { this.probabilities = probabilities; }

        public Double getMaxProbability() { return maxProbability; }
        public void setMaxProbability(Double maxProbability) { this.maxProbability = maxProbability; }

        public Double getEntropyBits() { return entropyBits; }
        public void setEntropyBits(Double entropyBits) { this.entropyBits = entropyBits; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RidgeWrapper {
        @JsonProperty("class_name")
        private String className;

        @JsonProperty("decision_scores")
        private Map<String, Double> decisionScores;

        @JsonProperty("margin_gap")
        private Double marginGap;

        @JsonProperty("heuristic_scores")
        private Map<String, Double> heuristicScores;

        private String note;

        public RidgeWrapper() {}

        public String getClassName() { return className; }
        public void setClassName(String className) { this.className = className; }

        public Map<String, Double> getDecisionScores() { return decisionScores; }
        public void setDecisionScores(Map<String, Double> decisionScores) { this.decisionScores = decisionScores; }

        public Double getMarginGap() { return marginGap; }
        public void setMarginGap(Double marginGap) { this.marginGap = marginGap; }

        public Map<String, Double> getHeuristicScores() { return heuristicScores; }
        public void setHeuristicScores(Map<String, Double> heuristicScores) { this.heuristicScores = heuristicScores; }

        public String getNote() { return note; }
        public void setNote(String note) { this.note = note; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DecisionWrapper {
        @JsonProperty("models_agreed")
        private Boolean modelsAgreed;

        @JsonProperty("decision_status")
        private String decisionStatus;

        @JsonProperty("final_class")
        private String finalClass;

        @JsonProperty("review_required")
        private Boolean reviewRequired;

        @JsonProperty("rejection_reasons")
        private List<String> rejectionReasons;

        public DecisionWrapper() {}

        public Boolean getModelsAgreed() { return modelsAgreed; }
        public void setModelsAgreed(Boolean modelsAgreed) { this.modelsAgreed = modelsAgreed; }

        public String getDecisionStatus() { return decisionStatus; }
        public void setDecisionStatus(String decisionStatus) { this.decisionStatus = decisionStatus; }

        public String getFinalClass() { return finalClass; }
        public void setFinalClass(String finalClass) { this.finalClass = finalClass; }

        public Boolean getReviewRequired() { return reviewRequired; }
        public void setReviewRequired(Boolean reviewRequired) { this.reviewRequired = reviewRequired; }

        public List<String> getRejectionReasons() { return rejectionReasons; }
        public void setRejectionReasons(List<String> rejectionReasons) { this.rejectionReasons = rejectionReasons; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SeverityWrapper {
        private String status;

        @JsonProperty("affected_area_percentage")
        private Double affectedAreaPercentage;

        @JsonProperty("severity_grade")
        private String severityGrade;

        private String reason;

        public SeverityWrapper() {}

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public Double getAffectedAreaPercentage() { return affectedAreaPercentage; }
        public void setAffectedAreaPercentage(Double affectedAreaPercentage) { this.affectedAreaPercentage = affectedAreaPercentage; }

        public String getSeverityGrade() { return severityGrade; }
        public void setSeverityGrade(String severityGrade) { this.severityGrade = severityGrade; }

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ExplainabilityWrapper {
        private String status;

        @JsonProperty("target_class")
        private String targetClass;

        public ExplainabilityWrapper() {}

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }

        public String getTargetClass() { return targetClass; }
        public void setTargetClass(String targetClass) { this.targetClass = targetClass; }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AdvisoryWrapper {
        private String status;

        @JsonProperty("disease_id")
        private String diseaseId;

        @JsonProperty("common_name")
        private String commonName;

        private String symptoms;

        @JsonProperty("source_organization")
        private String sourceOrganization;

        public AdvisoryWrapper() {}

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

    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public PredictionsWrapper getPredictions() { return predictions; }
    public void setPredictions(PredictionsWrapper predictions) { this.predictions = predictions; }

    public DecisionWrapper getDecision() { return decision; }
    public void setDecision(DecisionWrapper decision) { this.decision = decision; }

    public SeverityWrapper getSeverity() { return severity; }
    public void setSeverity(SeverityWrapper severity) { this.severity = severity; }

    public ExplainabilityWrapper getExplainability() { return explainability; }
    public void setExplainability(ExplainabilityWrapper explainability) { this.explainability = explainability; }

    public AdvisoryWrapper getAdvisory() { return advisory; }
    public void setAdvisory(AdvisoryWrapper advisory) { this.advisory = advisory; }

    public List<String> getWarnings() { return warnings; }
    public void setWarnings(List<String> warnings) { this.warnings = warnings; }

    public Double getLatencyMs() { return latencyMs; }
    public void setLatencyMs(Double latencyMs) { this.latencyMs = latencyMs; }
}

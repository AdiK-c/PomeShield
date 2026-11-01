package com.pomegranate.backend.dto.request;

import jakarta.validation.constraints.NotBlank;

public class UpdateReviewRequest {

    @NotBlank(message = "Review status is required (APPROVED, CORRECTED, REJECTED)")
    private String reviewStatus;

    @NotBlank(message = "Verified disease class is required")
    private String verifiedDiseaseClass;

    private String expertComments;
    private String severityGrade;
    private Double estimatedAffectedPercentage;
    private String affectedRegions;

    public UpdateReviewRequest() {}

    public UpdateReviewRequest(String reviewStatus, String verifiedDiseaseClass, String expertComments) {
        this.reviewStatus = reviewStatus;
        this.verifiedDiseaseClass = verifiedDiseaseClass;
        this.expertComments = expertComments;
    }

    public UpdateReviewRequest(String reviewStatus, String verifiedDiseaseClass, String expertComments, String severityGrade, Double estimatedAffectedPercentage, String affectedRegions) {
        this.reviewStatus = reviewStatus;
        this.verifiedDiseaseClass = verifiedDiseaseClass;
        this.expertComments = expertComments;
        this.severityGrade = severityGrade;
        this.estimatedAffectedPercentage = estimatedAffectedPercentage;
        this.affectedRegions = affectedRegions;
    }

    public String getReviewStatus() { return reviewStatus; }
    public void setReviewStatus(String reviewStatus) { this.reviewStatus = reviewStatus; }

    public String getVerifiedDiseaseClass() { return verifiedDiseaseClass; }
    public void setVerifiedDiseaseClass(String verifiedDiseaseClass) { this.verifiedDiseaseClass = verifiedDiseaseClass; }

    public String getExpertComments() { return expertComments; }
    public void setExpertComments(String expertComments) { this.expertComments = expertComments; }

    public String getSeverityGrade() { return severityGrade; }
    public void setSeverityGrade(String severityGrade) { this.severityGrade = severityGrade; }

    public Double getEstimatedAffectedPercentage() { return estimatedAffectedPercentage; }
    public void setEstimatedAffectedPercentage(Double estimatedAffectedPercentage) { this.estimatedAffectedPercentage = estimatedAffectedPercentage; }

    public String getAffectedRegions() { return affectedRegions; }
    public void setAffectedRegions(String affectedRegions) { this.affectedRegions = affectedRegions; }
}

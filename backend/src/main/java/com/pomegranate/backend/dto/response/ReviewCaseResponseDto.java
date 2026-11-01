package com.pomegranate.backend.dto.response;

import java.time.Instant;

public class ReviewCaseResponseDto {

    private Long reviewId;
    private Long scanId;
    private Long expertId;
    private String expertName;
    private String verifiedDiseaseClass;
    private String reviewStatus;
    private String expertComments;
    private Instant reviewedAt;
    private String originalPredictedClass;
    private Boolean modelsAgreed;
    private String uncertaintyReason;
    private String severityGrade;
    private Double estimatedAffectedPercentage;
    private String affectedRegions;

    public ReviewCaseResponseDto() {}

    public Long getReviewId() { return reviewId; }
    public void setReviewId(Long reviewId) { this.reviewId = reviewId; }

    public Long getScanId() { return scanId; }
    public void setScanId(Long scanId) { this.scanId = scanId; }

    public Long getExpertId() { return expertId; }
    public void setExpertId(Long expertId) { this.expertId = expertId; }

    public String getExpertName() { return expertName; }
    public void setExpertName(String expertName) { this.expertName = expertName; }

    public String getVerifiedDiseaseClass() { return verifiedDiseaseClass; }
    public void setVerifiedDiseaseClass(String verifiedDiseaseClass) { this.verifiedDiseaseClass = verifiedDiseaseClass; }

    public String getReviewStatus() { return reviewStatus; }
    public void setReviewStatus(String reviewStatus) { this.reviewStatus = reviewStatus; }

    public String getExpertComments() { return expertComments; }
    public void setExpertComments(String expertComments) { this.expertComments = expertComments; }

    public Instant getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(Instant reviewedAt) { this.reviewedAt = reviewedAt; }

    public String getOriginalPredictedClass() { return originalPredictedClass; }
    public void setOriginalPredictedClass(String originalPredictedClass) { this.originalPredictedClass = originalPredictedClass; }

    public Boolean getModelsAgreed() { return modelsAgreed; }
    public void setModelsAgreed(Boolean modelsAgreed) { this.modelsAgreed = modelsAgreed; }

    public String getUncertaintyReason() { return uncertaintyReason; }
    public void setUncertaintyReason(String uncertaintyReason) { this.uncertaintyReason = uncertaintyReason; }

    public String getSeverityGrade() { return severityGrade; }
    public void setSeverityGrade(String severityGrade) { this.severityGrade = severityGrade; }

    public Double getEstimatedAffectedPercentage() { return estimatedAffectedPercentage; }
    public void setEstimatedAffectedPercentage(Double estimatedAffectedPercentage) { this.estimatedAffectedPercentage = estimatedAffectedPercentage; }

    public String getAffectedRegions() { return affectedRegions; }
    public void setAffectedRegions(String affectedRegions) { this.affectedRegions = affectedRegions; }
}

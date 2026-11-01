package com.pomegranate.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "predictions")
public class Prediction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scan_id", nullable = false, unique = true)
    private Scan scan;

    @Column(name = "xgb_predicted_class", nullable = false, length = 100)
    private String xgbPredictedClass;

    @Column(name = "xgb_confidence", nullable = false)
    private Double xgbConfidence;

    @Column(name = "ridge_predicted_class", nullable = false, length = 100)
    private String ridgePredictedClass;

    @Column(name = "ridge_confidence", nullable = false)
    private Double ridgeConfidence;

    @Column(name = "final_diagnosis", nullable = false, length = 100)
    private String finalDiagnosis;

    @Column(name = "classifiers_agreed", nullable = false)
    private Boolean classifiersAgreed;

    @Column(name = "is_uncertain", nullable = false)
    private Boolean isUncertain = false;

    @Column(name = "uncertainty_reason", columnDefinition = "TEXT")
    private String uncertaintyReason;

    @Column(name = "heatmap_path", length = 500)
    private String heatmapPath;

    @Column(name = "evaluated_at", nullable = false, updatable = false)
    private Instant evaluatedAt = Instant.now();

    public Prediction() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Scan getScan() { return scan; }
    public void setScan(Scan scan) { this.scan = scan; }

    public String getXgbPredictedClass() { return xgbPredictedClass; }
    public void setXgbPredictedClass(String xgbPredictedClass) { this.xgbPredictedClass = xgbPredictedClass; }

    public Double getXgbConfidence() { return xgbConfidence; }
    public void setXgbConfidence(Double xgbConfidence) { this.xgbConfidence = xgbConfidence; }

    public String getRidgePredictedClass() { return ridgePredictedClass; }
    public void setRidgePredictedClass(String ridgePredictedClass) { this.ridgePredictedClass = ridgePredictedClass; }

    public Double getRidgeConfidence() { return ridgeConfidence; }
    public void setRidgeConfidence(Double ridgeConfidence) { this.ridgeConfidence = ridgeConfidence; }

    public String getFinalDiagnosis() { return finalDiagnosis; }
    public void setFinalDiagnosis(String finalDiagnosis) { this.finalDiagnosis = finalDiagnosis; }

    public Boolean getClassifiersAgreed() { return classifiersAgreed; }
    public void setClassifiersAgreed(Boolean classifiersAgreed) { this.classifiersAgreed = classifiersAgreed; }

    public Boolean getIsUncertain() { return isUncertain; }
    public void setIsUncertain(Boolean uncertain) { isUncertain = uncertain; }

    public String getUncertaintyReason() { return uncertaintyReason; }
    public void setUncertaintyReason(String uncertaintyReason) { this.uncertaintyReason = uncertaintyReason; }

    public String getHeatmapPath() { return heatmapPath; }
    public void setHeatmapPath(String heatmapPath) { this.heatmapPath = heatmapPath; }

    public Instant getEvaluatedAt() { return evaluatedAt; }
    public void setEvaluatedAt(Instant evaluatedAt) { this.evaluatedAt = evaluatedAt; }
}

package com.pomegranate.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "scans")
public class Scan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "image_path", nullable = false, length = 500)
    private String imagePath;

    @Column(name = "organ_type", nullable = false, length = 20)
    private String organType = "FRUIT";

    @Column(name = "plot_identifier", length = 100)
    private String plotIdentifier;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ScanStatus status = ScanStatus.PENDING;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    @Column(name = "scanned_at", nullable = false, updatable = false)
    private Instant scannedAt = Instant.now();

    @OneToOne(mappedBy = "scan", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private Prediction prediction;

    @OneToOne(mappedBy = "scan", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private SeverityResult severityResult;

    @OneToMany(mappedBy = "scan", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<ExpertReview> expertReviews = new ArrayList<>();

    public Scan() {}

    public Scan(User user, String imagePath, String organType, String plotIdentifier, Double latitude, Double longitude) {
        this.user = user;
        this.imagePath = imagePath;
        this.organType = (organType != null && !organType.isBlank()) ? organType.toUpperCase() : "FRUIT";
        this.plotIdentifier = plotIdentifier;
        this.latitude = latitude;
        this.longitude = longitude;
        this.status = ScanStatus.PENDING;
        this.scannedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    public String getOrganType() { return organType; }
    public void setOrganType(String organType) { this.organType = organType; }

    public String getPlotIdentifier() { return plotIdentifier; }
    public void setPlotIdentifier(String plotIdentifier) { this.plotIdentifier = plotIdentifier; }

    public ScanStatus getStatus() { return status; }
    public void setStatus(ScanStatus status) { this.status = status; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public Instant getScannedAt() { return scannedAt; }
    public void setScannedAt(Instant scannedAt) { this.scannedAt = scannedAt; }

    public Prediction getPrediction() { return prediction; }
    public void setPrediction(Prediction prediction) {
        this.prediction = prediction;
        if (prediction != null) {
            prediction.setScan(this);
        }
    }

    public SeverityResult getSeverityResult() { return severityResult; }
    public void setSeverityResult(SeverityResult severityResult) {
        this.severityResult = severityResult;
        if (severityResult != null) {
            severityResult.setScan(this);
        }
    }

    public List<ExpertReview> getExpertReviews() { return expertReviews; }
    public void setExpertReviews(List<ExpertReview> expertReviews) { this.expertReviews = expertReviews; }
}

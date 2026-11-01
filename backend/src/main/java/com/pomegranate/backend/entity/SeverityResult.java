package com.pomegranate.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "severity_results")
public class SeverityResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scan_id", nullable = false, unique = true)
    private Scan scan;

    @Column(name = "affected_percentage", nullable = false)
    private Double affectedPercentage = 0.0;

    @Column(name = "severity_grade", nullable = false, length = 30)
    private String severityGrade = "HEALTHY";

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "calculated_at", nullable = false, updatable = false)
    private Instant calculatedAt = Instant.now();

    public SeverityResult() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Scan getScan() { return scan; }
    public void setScan(Scan scan) { this.scan = scan; }

    public Double getAffectedPercentage() { return affectedPercentage; }
    public void setAffectedPercentage(Double affectedPercentage) { this.affectedPercentage = affectedPercentage; }

    public String getSeverityGrade() { return severityGrade; }
    public void setSeverityGrade(String severityGrade) { this.severityGrade = severityGrade; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public Instant getCalculatedAt() { return calculatedAt; }
    public void setCalculatedAt(Instant calculatedAt) { this.calculatedAt = calculatedAt; }
}

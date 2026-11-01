package com.pomegranate.backend.entity;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "advisories", uniqueConstraints = {
    @UniqueConstraint(name = "uq_advisories_key_lang", columnNames = {"disease_key", "language_code"})
})
public class Advisory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "disease_key", nullable = false, length = 100)
    private String diseaseKey;

    @Column(name = "organ_type", nullable = false, length = 20)
    private String organType = "ALL";

    @Column(name = "language_code", nullable = false, length = 10)
    private String languageCode = "en";

    @Column(name = "disease_common_name", nullable = false, length = 150)
    private String diseaseCommonName;

    @Column(name = "causal_organism", length = 150)
    private String causalOrganism;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String symptoms;

    @Column(name = "preventive_measures", nullable = false, columnDefinition = "TEXT")
    private String preventiveMeasures;

    @Column(name = "cultural_practices", nullable = false, columnDefinition = "TEXT")
    private String culturalPractices;

    @Column(name = "management_guidance", nullable = false, columnDefinition = "TEXT")
    private String managementGuidance;

    @Column(name = "trusted_source", nullable = false, length = 255)
    private String trustedSource;

    @Column(name = "source_url", length = 500)
    private String sourceUrl;

    @Column(name = "last_reviewed_date", nullable = false)
    private LocalDate lastReviewedDate;

    public Advisory() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getDiseaseKey() { return diseaseKey; }
    public void setDiseaseKey(String diseaseKey) { this.diseaseKey = diseaseKey; }

    public String getOrganType() { return organType; }
    public void setOrganType(String organType) { this.organType = organType; }

    public String getLanguageCode() { return languageCode; }
    public void setLanguageCode(String languageCode) { this.languageCode = languageCode; }

    public String getDiseaseCommonName() { return diseaseCommonName; }
    public void setDiseaseCommonName(String diseaseCommonName) { this.diseaseCommonName = diseaseCommonName; }

    public String getCausalOrganism() { return causalOrganism; }
    public void setCausalOrganism(String causalOrganism) { this.causalOrganism = causalOrganism; }

    public String getSymptoms() { return symptoms; }
    public void setSymptoms(String symptoms) { this.symptoms = symptoms; }

    public String getPreventiveMeasures() { return preventiveMeasures; }
    public void setPreventiveMeasures(String preventiveMeasures) { this.preventiveMeasures = preventiveMeasures; }

    public String getCulturalPractices() { return culturalPractices; }
    public void setCulturalPractices(String culturalPractices) { this.culturalPractices = culturalPractices; }

    public String getManagementGuidance() { return managementGuidance; }
    public void setManagementGuidance(String managementGuidance) { this.managementGuidance = managementGuidance; }

    public String getTrustedSource() { return trustedSource; }
    public void setTrustedSource(String trustedSource) { this.trustedSource = trustedSource; }

    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }

    public LocalDate getLastReviewedDate() { return lastReviewedDate; }
    public void setLastReviewedDate(LocalDate lastReviewedDate) { this.lastReviewedDate = lastReviewedDate; }
}

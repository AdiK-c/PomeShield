package com.pomegranate.backend.entity.marketplace;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

@Entity
@Table(name = "product_label_instructions")
public class ProductLabelInstruction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    @JsonIgnore
    private Product product;

    @Column(name = "target_disease_or_pest", nullable = false, length = 100)
    private String targetDiseaseOrPest;

    @Column(name = "recommended_dosage", nullable = false, length = 150)
    private String recommendedDosage;

    @Column(name = "waiting_period_days_phi", nullable = false)
    private int waitingPeriodDaysPhi = 0;

    @Column(name = "contraindications", columnDefinition = "TEXT")
    private String contraindications;

    @Column(name = "application_method", nullable = false, length = 100)
    private String applicationMethod;

    @Column(name = "validation_source", nullable = false, length = 150)
    private String validationSource = "Pending Agronomic Expert Validation";

    public ProductLabelInstruction() {}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public String getTargetDiseaseOrPest() {
        return targetDiseaseOrPest;
    }

    public void setTargetDiseaseOrPest(String targetDiseaseOrPest) {
        this.targetDiseaseOrPest = targetDiseaseOrPest;
    }

    public String getRecommendedDosage() {
        return recommendedDosage;
    }

    public void setRecommendedDosage(String recommendedDosage) {
        this.recommendedDosage = recommendedDosage;
    }

    public int getWaitingPeriodDaysPhi() {
        return waitingPeriodDaysPhi;
    }

    public void setWaitingPeriodDaysPhi(int waitingPeriodDaysPhi) {
        this.waitingPeriodDaysPhi = waitingPeriodDaysPhi;
    }

    public String getContraindications() {
        return contraindications;
    }

    public void setContraindications(String contraindications) {
        this.contraindications = contraindications;
    }

    public String getApplicationMethod() {
        return applicationMethod;
    }

    public void setApplicationMethod(String applicationMethod) {
        this.applicationMethod = applicationMethod;
    }

    public String getValidationSource() {
        return validationSource;
    }

    public void setValidationSource(String validationSource) {
        this.validationSource = validationSource;
    }
}

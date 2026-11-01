package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.marketplace.ProductLabelInstruction;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ProductLabelInstructionDto {

    private Long id;

    @NotBlank(message = "Target disease or pest is required")
    @Size(max = 100, message = "Target disease or pest cannot exceed 100 characters")
    private String targetDiseaseOrPest;

    @NotBlank(message = "Recommended dosage is required")
    @Size(max = 150, message = "Recommended dosage cannot exceed 150 characters")
    private String recommendedDosage;

    @Min(value = 0, message = "PHI waiting period cannot be negative")
    private int waitingPeriodDaysPhi;

    private String contraindications;

    @NotBlank(message = "Application method is required")
    @Size(max = 100, message = "Application method cannot exceed 100 characters")
    private String applicationMethod;

    @Size(max = 150, message = "Validation source cannot exceed 150 characters")
    private String validationSource = "Pending Agronomic Expert Validation";

    public ProductLabelInstructionDto() {}

    public static ProductLabelInstructionDto fromEntity(ProductLabelInstruction entity) {
        ProductLabelInstructionDto dto = new ProductLabelInstructionDto();
        dto.setId(entity.getId());
        dto.setTargetDiseaseOrPest(entity.getTargetDiseaseOrPest());
        dto.setRecommendedDosage(entity.getRecommendedDosage());
        dto.setWaitingPeriodDaysPhi(entity.getWaitingPeriodDaysPhi());
        dto.setContraindications(entity.getContraindications());
        dto.setApplicationMethod(entity.getApplicationMethod());
        dto.setValidationSource(entity.getValidationSource());
        return dto;
    }

    public ProductLabelInstruction toEntity() {
        ProductLabelInstruction entity = new ProductLabelInstruction();
        entity.setTargetDiseaseOrPest(this.targetDiseaseOrPest);
        entity.setRecommendedDosage(this.recommendedDosage);
        entity.setWaitingPeriodDaysPhi(this.waitingPeriodDaysPhi);
        entity.setContraindications(this.contraindications);
        entity.setApplicationMethod(this.applicationMethod);
        if (this.validationSource != null && !this.validationSource.isBlank()) {
            entity.setValidationSource(this.validationSource);
        }
        return entity;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

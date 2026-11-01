package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.marketplace.ProductCategory;

public class ProductCategoryResponse {
    private Long id;
    private String name;
    private String code;
    private String governingStatute;
    private boolean requiresStatutoryLicense;
    private String description;
    private boolean active;

    public ProductCategoryResponse() {}

    public static ProductCategoryResponse fromEntity(ProductCategory cat) {
        ProductCategoryResponse r = new ProductCategoryResponse();
        r.setId(cat.getId());
        r.setName(cat.getName());
        r.setCode(cat.getCode());
        r.setGoverningStatute(cat.getGoverningStatute());
        r.setRequiresStatutoryLicense(cat.isRequiresStatutoryLicense());
        r.setDescription(cat.getDescription());
        r.setActive(cat.isActive());
        return r;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getGoverningStatute() {
        return governingStatute;
    }

    public void setGoverningStatute(String governingStatute) {
        this.governingStatute = governingStatute;
    }

    public boolean isRequiresStatutoryLicense() {
        return requiresStatutoryLicense;
    }

    public void setRequiresStatutoryLicense(boolean requiresStatutoryLicense) {
        this.requiresStatutoryLicense = requiresStatutoryLicense;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}

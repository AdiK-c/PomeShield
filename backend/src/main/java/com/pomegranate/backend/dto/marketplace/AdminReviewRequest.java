package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.marketplace.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class AdminReviewRequest {

    @NotNull(message = "Review decision is required")
    private ApplicationStatus decision;

    @Size(max = 1000, message = "Review notes cannot exceed 1000 characters")
    private String adminNotes;

    private java.util.List<String> authorizedCategories;

    public AdminReviewRequest() {}

    public ApplicationStatus getDecision() {
        return decision;
    }

    public void setDecision(ApplicationStatus decision) {
        this.decision = decision;
    }

    public String getAdminNotes() {
        return adminNotes;
    }

    public void setAdminNotes(String adminNotes) {
        this.adminNotes = adminNotes;
    }

    public java.util.List<String> getAuthorizedCategories() {
        return authorizedCategories;
    }

    public void setAuthorizedCategories(java.util.List<String> authorizedCategories) {
        this.authorizedCategories = authorizedCategories;
    }
}

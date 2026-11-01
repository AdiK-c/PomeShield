package com.pomegranate.backend.dto.request;

import jakarta.validation.constraints.Size;

public class UpdateProfileRequest {

    @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters")
    private String fullName;

    @Size(max = 20, message = "Phone number cannot exceed 20 characters")
    private String phoneNumber;

    @Size(max = 10, message = "Preferred language cannot exceed 10 characters")
    private String preferredLanguage;

    public UpdateProfileRequest() {}

    public UpdateProfileRequest(String fullName, String phoneNumber, String preferredLanguage) {
        this.fullName = fullName;
        this.phoneNumber = phoneNumber;
        this.preferredLanguage = preferredLanguage;
    }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    public String getPreferredLanguage() { return preferredLanguage; }
    public void setPreferredLanguage(String preferredLanguage) { this.preferredLanguage = preferredLanguage; }
}

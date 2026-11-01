package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.marketplace.SellerMatchStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class SellerRespondMatchRequest {

    @NotNull(message = "Response status is mandatory (INTERESTED or DECLINED)")
    private SellerMatchStatus response;

    @Size(max = 500, message = "Notes cannot exceed 500 characters")
    private String notes;

    public SellerRespondMatchRequest() {}

    public SellerRespondMatchRequest(SellerMatchStatus response, String notes) {
        this.response = response;
        this.notes = notes;
    }

    public SellerMatchStatus getResponse() {
        return response;
    }

    public void setResponse(SellerMatchStatus response) {
        this.response = response;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}

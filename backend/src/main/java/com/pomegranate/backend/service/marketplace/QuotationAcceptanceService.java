package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.dto.marketplace.QuotationDTO;

public interface QuotationAcceptanceService {

    QuotationDTO acceptQuotationRevision(String farmerUsername, Long quotationId, int revisionNumber);
}

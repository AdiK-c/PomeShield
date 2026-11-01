package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.dto.marketplace.AppendRevisionRequest;
import com.pomegranate.backend.dto.marketplace.CreateQuotationDraftRequest;
import com.pomegranate.backend.dto.marketplace.QuotationDTO;
import java.util.List;

public interface QuotationService {

    QuotationDTO createDraftQuotation(String sellerUsername, CreateQuotationDraftRequest request);

    QuotationDTO appendRevision(String sellerUsername, Long quotationId, AppendRevisionRequest request);

    QuotationDTO submitQuotation(String sellerUsername, Long quotationId);

    QuotationDTO withdrawQuotation(String sellerUsername, Long quotationId);

    QuotationDTO getQuotationById(Long id, String username);

    List<QuotationDTO> getQuotationsForFarmer(String farmerUsername);

    List<QuotationDTO> getQuotationsForSeller(String sellerUsername);

    List<QuotationDTO> getQuotationsForTreatmentRequest(Long treatmentRequestId, String username);
}

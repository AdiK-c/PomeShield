package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.dto.marketplace.*;
import com.pomegranate.backend.entity.marketplace.TreatmentRequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface TreatmentRequestService {

    // Farmer Operations
    TreatmentRequestResponse createTreatmentRequest(TreatmentRequestCreateRequest request, String farmerUsername);

    TreatmentRequestResponse grantConsent(Long requestId, FarmerConsentGrantRequest request, String farmerUsername, String clientIp);

    TreatmentRequestResponse revokeConsent(Long requestId, FarmerConsentRevokeRequest request, String farmerUsername, String clientIp);

    Page<TreatmentRequestResponse> getFarmerRequests(String farmerUsername, Pageable pageable);

    TreatmentRequestResponse getFarmerRequestById(Long requestId, String farmerUsername);

    List<SellerMatchResponse> getMatchedSellersForRequest(Long requestId, String farmerUsername);

    // Seller Operations
    Page<SellerTreatmentRequestSummaryResponse> getMatchedRequestsForSeller(String sellerUsername, Pageable pageable);

    SellerTreatmentRequestDetailResponse getRequestDetailForSeller(Long requestId, String sellerUsername, String clientIp);

    SellerMatchResponse respondToRequest(Long requestId, SellerRespondMatchRequest request, String sellerUsername);

    // Admin Operations
    Page<TreatmentRequestResponse> getAllRequestsForAdmin(TreatmentRequestStatus status, Pageable pageable);

    TreatmentRequestResponse getRequestByIdForAdmin(Long requestId);

    List<FarmerConsentResponse> getConsentHistoryForAdmin(Long requestId);
}

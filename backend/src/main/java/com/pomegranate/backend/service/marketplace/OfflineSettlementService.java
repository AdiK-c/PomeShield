package com.pomegranate.backend.service.marketplace;

import com.pomegranate.backend.dto.marketplace.*;

public interface OfflineSettlementService {

    OfflineSettlementReceiptDTO settleOfflinePayment(String sellerUsername, OfflineSettlementRequest request);

    DisputeResponseDTO raiseDispute(String farmerUsername, DisputeCreateRequest request);

    DisputeResponseDTO resolveDispute(String adminUsername, Long disputeId, DisputeResolveRequest request);

    java.util.List<DisputeResponseDTO> getDisputes(String username);
}

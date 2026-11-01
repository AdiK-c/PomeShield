package com.pomegranate.backend.service.marketplace.payment;

import com.pomegranate.backend.dto.marketplace.RefundRequestDTO;
import com.pomegranate.backend.dto.marketplace.RefundResponseDTO;

import java.util.List;

public interface RefundService {

    RefundResponseDTO initiateRefund(String requestedByUsername, RefundRequestDTO request);

    List<RefundResponseDTO> getRefundsForPayment(Long paymentAttemptId, String username);
}

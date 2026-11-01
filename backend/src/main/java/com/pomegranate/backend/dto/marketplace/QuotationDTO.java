package com.pomegranate.backend.dto.marketplace;

import com.pomegranate.backend.entity.marketplace.QuotationStatus;
import java.time.Instant;
import java.util.List;

public class QuotationDTO {

    private Long id;
    private String quotationNumber;
    private Long treatmentRequestId;
    private Long sellerId;
    private String sellerStoreName;
    private Long farmerUserId;
    private QuotationStatus status;
    private Integer acceptedRevisionNumber;
    private Instant createdAt;
    private Instant updatedAt;
    private QuotationRevisionDTO currentRevision;
    private List<QuotationRevisionDTO> allRevisions;

    public QuotationDTO() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getQuotationNumber() { return quotationNumber; }
    public void setQuotationNumber(String quotationNumber) { this.quotationNumber = quotationNumber; }

    public Long getTreatmentRequestId() { return treatmentRequestId; }
    public void setTreatmentRequestId(Long treatmentRequestId) { this.treatmentRequestId = treatmentRequestId; }

    public Long getSellerId() { return sellerId; }
    public void setSellerId(Long sellerId) { this.sellerId = sellerId; }

    public String getSellerStoreName() { return sellerStoreName; }
    public void setSellerStoreName(String sellerStoreName) { this.sellerStoreName = sellerStoreName; }

    public Long getFarmerUserId() { return farmerUserId; }
    public void setFarmerUserId(Long farmerUserId) { this.farmerUserId = farmerUserId; }

    public QuotationStatus getStatus() { return status; }
    public void setStatus(QuotationStatus status) { this.status = status; }

    public Integer getAcceptedRevisionNumber() { return acceptedRevisionNumber; }
    public void setAcceptedRevisionNumber(Integer acceptedRevisionNumber) { this.acceptedRevisionNumber = acceptedRevisionNumber; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public QuotationRevisionDTO getCurrentRevision() { return currentRevision; }
    public void setCurrentRevision(QuotationRevisionDTO currentRevision) { this.currentRevision = currentRevision; }

    public List<QuotationRevisionDTO> getAllRevisions() { return allRevisions; }
    public void setAllRevisions(List<QuotationRevisionDTO> allRevisions) { this.allRevisions = allRevisions; }
}

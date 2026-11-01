import { apiClient } from './api';
import {
  ProductCategory,
  Product,
  SellerInventoryItem,
  TreatmentRequest,
  TreatmentRequestCreatePayload,
  SellerMatch,
  FarmerConsentGrantPayload,
  Quotation,
  CheckoutPayload,
  OrderResponse,
  InvoiceData,
  OfflineReceiptData,
  DisputePayload,
  DisputeData,
  SellerApplicationData,
  SellerProfileData,
  SellerDashboardData,
  OrderFulfillmentStatus,
  PaymentInitiateResponse,
  PaymentVerifyPayload,
  PaymentVerifyResponse,
  PaymentAttemptDTO,
  AdminPaymentSummary,
} from '../types/marketplace';

export const marketplaceService = {
  // 1. Catalog & Products
  async getCategories(): Promise<ProductCategory[]> {
    const res = await apiClient.get<ProductCategory[]>('/categories');
    return res.data;
  },

  async getProducts(categoryId?: number, query?: string): Promise<Product[]> {
    const params: Record<string, any> = {};
    if (categoryId) params.categoryId = categoryId;
    if (query) params.q = query;
    const res = await apiClient.get<Product[]>('/products', { params });
    return res.data;
  },

  async getProduct(id: number): Promise<Product> {
    const res = await apiClient.get<Product>(`/products/${id}`);
    return res.data;
  },

  // 2. Farmer Treatment Requests & Matching
  async getFarmerTreatmentRequests(): Promise<TreatmentRequest[]> {
    const res = await apiClient.get<TreatmentRequest[]>('/treatment-requests');
    return res.data;
  },

  async getTreatmentRequest(id: number): Promise<TreatmentRequest> {
    const res = await apiClient.get<TreatmentRequest>(`/treatment-requests/${id}`);
    return res.data;
  },

  async createTreatmentRequest(payload: TreatmentRequestCreatePayload): Promise<TreatmentRequest> {
    const res = await apiClient.post<TreatmentRequest>('/treatment-requests', payload);
    return res.data;
  },

  async getMatchedSellers(treatmentRequestId: number): Promise<SellerMatch[]> {
    const res = await apiClient.get<SellerMatch[]>(`/treatment-requests/${treatmentRequestId}/matches`);
    return res.data;
  },

  async grantConsent(treatmentRequestId: number, payload: FarmerConsentGrantPayload): Promise<void> {
    await apiClient.post(`/treatment-requests/${treatmentRequestId}/consent`, payload);
  },

  async revokeConsent(treatmentRequestId: number): Promise<void> {
    await apiClient.post(`/treatment-requests/${treatmentRequestId}/consent/revoke`);
  },

  // 3. Quotations
  async getFarmerQuotations(): Promise<Quotation[]> {
    const res = await apiClient.get<Quotation[]>('/quotations/farmer');
    return res.data;
  },

  async getSellerQuotations(): Promise<Quotation[]> {
    const res = await apiClient.get<Quotation[]>('/quotations/seller');
    return res.data;
  },

  async getQuotationById(id: number): Promise<Quotation> {
    const res = await apiClient.get<Quotation>(`/quotations/${id}`);
    return res.data;
  },

  async getQuotationsForRequest(treatmentRequestId: number): Promise<Quotation[]> {
    const res = await apiClient.get<Quotation[]>(`/quotations/treatment-request/${treatmentRequestId}`);
    return res.data;
  },

  async createQuotationDraft(payload: {
    treatmentRequestId: number;
    farmerUserId: number;
    notes?: string;
    items: Array<{
      sellerInventoryId: number;
      productId: number;
      quantity: number;
      unitPrice: number;
      hsnCode: string;
      notes?: string;
    }>;
  }): Promise<Quotation> {
    const res = await apiClient.post<Quotation>('/quotations/seller/draft', payload);
    return res.data;
  },

  async appendQuotationRevision(id: number, payload: {
    notes?: string;
    items: Array<{
      sellerInventoryId: number;
      productId: number;
      quantity: number;
      unitPrice: number;
      hsnCode: string;
      notes?: string;
    }>;
  }): Promise<Quotation> {
    const res = await apiClient.post<Quotation>(`/quotations/seller/${id}/revisions`, payload);
    return res.data;
  },

  async submitQuotation(id: number): Promise<Quotation> {
    const res = await apiClient.post<Quotation>(`/quotations/seller/${id}/submit`);
    return res.data;
  },

  async withdrawQuotation(id: number): Promise<Quotation> {
    const res = await apiClient.post<Quotation>(`/quotations/seller/${id}/withdraw`);
    return res.data;
  },

  async acceptRevision(quotationId: number, revisionNumber: number): Promise<Quotation> {
    const res = await apiClient.post<Quotation>(`/quotations/farmer/${quotationId}/accept`, {
      revisionNumber,
    });
    return res.data;
  },

  // 4. Orders & Checkout
  async checkoutOrder(payload: CheckoutPayload): Promise<OrderResponse> {
    const res = await apiClient.post<OrderResponse>('/orders/checkout', payload);
    return res.data;
  },

  async getOrderById(orderId: number): Promise<OrderResponse> {
    const res = await apiClient.get<OrderResponse>(`/orders/${orderId}`);
    return res.data;
  },

  async getFarmerOrders(): Promise<OrderResponse[]> {
    const res = await apiClient.get<OrderResponse[]>('/orders/farmer');
    return res.data;
  },

  async getSellerOrders(): Promise<OrderResponse[]> {
    const res = await apiClient.get<OrderResponse[]>('/orders/seller');
    return res.data;
  },

  async getAdminOrders(): Promise<OrderResponse[]> {
    const res = await apiClient.get<OrderResponse[]>('/orders/admin');
    return res.data;
  },

  async updateFulfillmentStatus(orderId: number, status: OrderFulfillmentStatus, notes?: string, trackingNumber?: string): Promise<OrderResponse> {
    const res = await apiClient.patch<OrderResponse>(`/orders/${orderId}/fulfillment`, {
      status,
      notes,
      trackingNumber,
    });
    return res.data;
  },

  async cancelOrder(orderId: number, reason?: string): Promise<OrderResponse> {
    const res = await apiClient.post<OrderResponse>(`/orders/${orderId}/cancel`, {
      reason,
    });
    return res.data;
  },

  async recordOfflineSettlement(payload: {
    orderId: number;
    amountInPaise: number;
    settlementType: string;
    referenceNote?: string;
  }): Promise<OfflineReceiptData> {
    const res = await apiClient.post<OfflineReceiptData>('/orders/offline-settlement', payload);
    return res.data;
  },

  async raiseDispute(payload: DisputePayload): Promise<DisputeData> {
    const res = await apiClient.post<DisputeData>('/orders/receipts/disputes', payload);
    return res.data;
  },

  async resolveDispute(disputeId: number, resolutionNotes: string, reject: boolean = false): Promise<DisputeData> {
    const res = await apiClient.patch<DisputeData>(`/orders/receipts/disputes/${disputeId}/resolve`, {
      resolutionNotes,
      reject,
    });
    return res.data;
  },

  // 5. Invoices & Receipts
  async getInvoice(orderId: number): Promise<InvoiceData> {
    const res = await apiClient.get<InvoiceData>(`/orders/${orderId}/invoice`);
    return res.data;
  },

  async downloadInvoicePdf(orderId: number, orderNumber: string): Promise<void> {
    const res = await apiClient.get(`/orders/${orderId}/invoice/pdf`, {
      responseType: 'blob',
    });
    const blob = new Blob([res.data], { type: 'application/pdf' });
    const url = window.URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `Invoice-${orderNumber}.pdf`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    window.URL.revokeObjectURL(url);
  },

  async downloadReceiptPdf(orderId: number, receiptNumber: string): Promise<void> {
    const res = await apiClient.get(`/orders/${orderId}/receipts/${receiptNumber}/pdf`, {
      responseType: 'blob',
    });
    const blob = new Blob([res.data], { type: 'application/pdf' });
    const url = window.URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `Receipt-${receiptNumber}.pdf`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    window.URL.revokeObjectURL(url);
  },

  // 6. Seller Portal
  async getMySellerApplication(): Promise<SellerApplicationData | null> {
    try {
      const res = await apiClient.get<SellerApplicationData>('/sellers/my-application');
      return res.data;
    } catch (err: any) {
      if (err.status === 404) return null;
      throw err;
    }
  },

  async applyAsSeller(payload: {
    businessName: string;
    tradeLicenseNumber: string;
    gstin?: string;
    storeAddress: string;
    district: string;
    taluka: string;
    pincode: string;
    latitude: number;
    longitude: number;
    supportsDelivery: boolean;
    deliveryRadiusKm: number;
  }): Promise<SellerApplicationData> {
    const res = await apiClient.post<SellerApplicationData>('/sellers/apply', payload);
    return res.data;
  },

  async uploadSellerLicense(applicationId: number, formData: FormData): Promise<void> {
    await apiClient.post(`/sellers/applications/${applicationId}/licenses`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },

  async getSellerProfile(): Promise<SellerProfileData> {
    const res = await apiClient.get<SellerProfileData>('/sellers/profile');
    return res.data;
  },

  async getSellerDashboard(): Promise<SellerDashboardData> {
    const res = await apiClient.get<SellerDashboardData>('/seller/dashboard');
    return res.data;
  },

  async getSellerInventory(): Promise<SellerInventoryItem[]> {
    const res = await apiClient.get<SellerInventoryItem[]>('/seller/inventory');
    return res.data;
  },

  async addInventoryItem(payload: {
    productId: number;
    batchNumber: string;
    stockQuantity: number;
    unitOfMeasure: string;
    mrpInr: number;
    sellingPriceInr: number;
    expiryDate?: string;
  }): Promise<SellerInventoryItem> {
    const res = await apiClient.post<SellerInventoryItem>('/seller/inventory', payload);
    return res.data;
  },

  async updateStock(inventoryId: number, adjustment: number): Promise<SellerInventoryItem> {
    const res = await apiClient.patch<SellerInventoryItem>(`/seller/inventory/${inventoryId}/stock`, {
      adjustment,
    });
    return res.data;
  },

  async getSellerMatchedRequests(): Promise<TreatmentRequest[]> {
    const res = await apiClient.get<TreatmentRequest[]>('/seller/requests/matches');
    return res.data;
  },

  async respondToMatch(treatmentRequestId: number, response: 'INTERESTED' | 'DECLINED'): Promise<void> {
    await apiClient.post(`/seller/requests/${treatmentRequestId}/respond`, {
      response,
    });
  },

  async getConsentedDetails(treatmentRequestId: number): Promise<any> {
    const res = await apiClient.get(`/seller/requests/${treatmentRequestId}/consented`);
    return res.data;
  },

  // 7. Admin Governance
  async getAdminSellerApplications(): Promise<SellerApplicationData[]> {
    const res = await apiClient.get<SellerApplicationData[]>('/admin/seller-applications');
    return res.data;
  },

  async reviewSellerApplication(applicationId: number, decision: 'APPROVED' | 'REJECTED', adminNotes?: string): Promise<void> {
    await apiClient.patch(`/admin/seller-applications/${applicationId}/review`, {
      decision,
      adminNotes,
    });
  },

  async getAdminSellers(): Promise<SellerProfileData[]> {
    const res = await apiClient.get<SellerProfileData[]>('/admin/sellers');
    return res.data;
  },

  async updateSellerStatus(sellerId: number, active: boolean, reason?: string): Promise<void> {
    await apiClient.patch(`/admin/sellers/${sellerId}/status`, {
      active,
      reason,
    });
  },

  async getAdminProducts(active?: boolean, category?: string, search?: string): Promise<Product[]> {
    const params: Record<string, any> = {};
    if (active !== undefined) params.active = active;
    if (category) params.category = category;
    if (search) params.search = search;
    const res = await apiClient.get<any>('/admin/products', { params });
    return res.data?.content ? res.data.content : res.data;
  },

  async toggleProductStatus(productId: number, active: boolean): Promise<Product> {
    const res = await apiClient.patch<Product>(`/admin/products/${productId}/status`, null, {
      params: { active },
    });
    return res.data;
  },

  // 8. Razorpay Payments & Gateway
  async initiatePayment(orderId: number, paymentMethod: string = 'ONLINE_GATEWAY'): Promise<PaymentInitiateResponse> {
    const res = await apiClient.post<PaymentInitiateResponse>('/payments/initiate', {
      orderId,
      gatewayName: 'RAZORPAY',
      paymentMethod,
    });
    return res.data;
  },

  async verifyPayment(payload: PaymentVerifyPayload): Promise<PaymentVerifyResponse> {
    const res = await apiClient.post<PaymentVerifyResponse>('/payments/verify', payload);
    return res.data;
  },

  async getMyPayments(): Promise<PaymentAttemptDTO[]> {
    const res = await apiClient.get<PaymentAttemptDTO[]>('/payments/my-payments');
    return res.data;
  },

  async getPaymentById(paymentAttemptId: number): Promise<PaymentAttemptDTO> {
    const res = await apiClient.get<PaymentAttemptDTO>(`/payments/${paymentAttemptId}`);
    return res.data;
  },

  async getPaymentByOrderId(orderId: number): Promise<PaymentAttemptDTO> {
    const res = await apiClient.get<PaymentAttemptDTO>(`/payments/by-order/${orderId}`);
    return res.data;
  },

  async getAdminPaymentSummary(search?: string, status?: string): Promise<AdminPaymentSummary> {
    const params: Record<string, any> = {};
    if (search) params.search = search;
    if (status) params.status = status;
    const res = await apiClient.get<AdminPaymentSummary>('/admin/payments', { params });
    return res.data;
  },

  async initiatePaymentRefund(payload: { paymentAttemptId: number; amountInPaise: number; reason: string }): Promise<any> {
    const res = await apiClient.post('/payments/refunds', payload);
    return res.data;
  },
};

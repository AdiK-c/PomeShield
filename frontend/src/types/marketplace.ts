export type FulfillmentMode = 'STORE_PICKUP' | 'FARM_DELIVERY' | 'ANY';
export type UrgencyLevel = 'CRITICAL' | 'HIGH' | 'NORMAL';
export type TreatmentRequestStatus = 'OPEN' | 'MATCHED' | 'QUOTED' | 'ORDER_PLACED' | 'FULFILLED' | 'CANCELLED';
export type QuotationStatus = 'DRAFT' | 'SUBMITTED' | 'ACCEPTED' | 'WITHDRAWN' | 'EXPIRED';
export type QuotationRevisionStatus = 'DRAFT' | 'SUBMITTED' | 'SUPERSEDED' | 'ACCEPTED';
export type OrderPaymentStatus = 'PENDING' | 'PAID' | 'OFFLINE_SETTLEMENT_CONFIRMED' | 'PARTIALLY_REFUNDED' | 'REFUNDED' | 'FAILED';
export type OrderFulfillmentStatus = 'CREATED' | 'CONFIRMED' | 'READY_FOR_PICKUP' | 'DISPATCHED' | 'DELIVERED' | 'CANCELLED' | 'RETURN_INITIATED' | 'RETURNED';
export type ApplicationStatus = 'PENDING' | 'UNDER_REVIEW' | 'APPROVED' | 'REJECTED' | 'SUSPENDED' | 'SUBMITTED';

export interface ProductCategory {
  id: number;
  code: string;
  name: string;
  description?: string;
  regulatorySchedule?: string;
  requiresSpecialLicense?: boolean;
}

export interface Product {
  id: number;
  category: ProductCategory;
  brandName: string;
  name?: string;
  genericChemicalName: string;
  manufacturer: string;
  standardPackSize: string;
  targetCrop: string;
  toxicityBand?: string;
  toxicityClassification?: string;
  waitingPeriodDays?: number;
  requiresPrescription?: boolean;
  regulatoryRegistrationNumber?: string;
  description?: string;
  imageUrl?: string;
  featured?: boolean;
  active: boolean;
  categoryName?: string;
  labelInstructions?: Array<{
    id?: number;
    targetDiseaseOrPest: string;
    dosagePerAcre: string;
    dilutionRatio?: string;
    methodOfApplication?: string;
    waitingPeriodDays?: number;
    precautions?: string;
    antidoteStatement?: string;
  }>;
}

export interface SellerInventoryItem {
  id: number;
  sellerId: number;
  sellerStoreName?: string;
  sellerDistrict?: string;
  sellerGstStateCode?: string;
  productId: number;
  productName: string;
  genericChemicalName?: string;
  batchNumber: string;
  stockQuantity: number;
  reservedQuantity: number;
  availableQuantity?: number;
  unitOfMeasure: string;
  mrpInr: number;
  sellingPriceInr: number;
  available: boolean;
  expiryDate?: string;
}

export interface TreatmentRequest {
  id: number;
  farmerUserId: number;
  farmerName?: string;
  farmerPhone?: string;
  requiredCategoryId: number;
  requiredCategoryCode?: string;
  requiredCategoryName?: string;
  cropStage: string;
  orchardAreaAcres: number;
  targetDiseaseKey: string;
  problemDescription: string;
  quantityNeeded: string;
  preferredFulfillmentMode: FulfillmentMode;
  deliveryDistrict: string;
  deliveryTaluka: string;
  deliveryPincode: string;
  deliveryStateCode: string;
  urgencyLevel: UrgencyLevel;
  status: TreatmentRequestStatus;
  createdAt: string;
  matchedSellerCount?: number;
  consentGrantedToCaller?: boolean;
}

export interface TreatmentRequestCreatePayload {
  requiredCategoryId: number;
  cropStage: string;
  orchardAreaAcres: number;
  targetDiseaseKey: string;
  problemDescription: string;
  quantityNeeded: string;
  preferredFulfillmentMode: FulfillmentMode;
  deliveryDistrict: string;
  deliveryTaluka: string;
  deliveryPincode: string;
  deliveryStateCode: string;
  urgencyLevel: UrgencyLevel;
}

export interface SellerMatch {
  id: number;
  treatmentRequestId: number;
  sellerId: number;
  sellerStoreName: string;
  sellerDistrict: string;
  sellerTaluka: string;
  sellerPincode: string;
  sellerGstStateCode: string;
  distanceKm?: number;
  matchStatus: 'PENDING' | 'INTERESTED' | 'DECLINED';
  consentGranted: boolean;
  hasActiveQuotation: boolean;
}

export interface FarmerConsentGrantPayload {
  purpose: string;
  shareProblemDescription: boolean;
  shareLocation: boolean;
  sharePhoneNumber: boolean;
  shareExactAddress: boolean;
  shareDiagnosisSummary: boolean;
  validityDays: number;
}

export interface QuotationItem {
  id: number;
  sellerInventoryId: number;
  productId: number;
  productName: string;
  batchNumber?: string;
  quantity: number;
  unitPrice: number;
  unitPriceInPaise?: number;
  hsnCode: string;
  taxJurisdiction: string;
  taxableAmountInPaise?: number;
  cgstRate: number;
  sgstRate: number;
  utgstRate: number;
  igstRate: number;
  cgstAmountInPaise?: number;
  sgstAmountInPaise?: number;
  utgstAmountInPaise?: number;
  igstAmountInPaise?: number;
  taxRate: number;
  taxAmount: number;
  lineTotal: number;
  totalAmountInPaise?: number;
  taxComponentLabel: 'CGST + SGST' | 'CGST + UTGST' | 'IGST' | 'EXEMPT_0%' | string;
  notes?: string;
}

export interface QuotationRevision {
  revisionNumber: number;
  status: QuotationRevisionStatus;
  subtotal: number;
  taxTotal: number;
  grandTotal: number;
  totalAmountInPaise?: number;
  validUntil: string;
  notes?: string;
  createdAt: string;
  items: QuotationItem[];
}

export interface Quotation {
  id: number;
  quotationNumber: string;
  treatmentRequestId: number;
  sellerId: number;
  sellerStoreName: string;
  farmerUserId: number;
  status: QuotationStatus;
  acceptedRevisionNumber?: number;
  createdAt: string;
  updatedAt: string;
  currentRevision: QuotationRevision;
  activeRevision?: QuotationRevision;
  allRevisions?: QuotationRevision[];
}

export interface CheckoutPayload {
  quotationId: number;
  shippingAddress: string;
  contactPhone: string;
  paymentMethod: string;
}

export interface OrderResponse {
  id: number;
  orderId: number;
  orderNumber: string;
  quotationId: number;
  acceptedRevisionNumber: number;
  buyerFullName?: string;
  sellerStoreName?: string;
  sellerGstin?: string;
  sellerDistrict?: string;
  deliveryType?: string;
  trackingNumber?: string;
  cancellationReason?: string;
  totalAmountInPaise: number;
  paidAmountInPaise: number;
  cgstAmountInPaise?: number;
  sgstAmountInPaise?: number;
  utgstAmountInPaise?: number;
  igstAmountInPaise?: number;
  currency: string;
  paymentStatus: OrderPaymentStatus;
  fulfillmentStatus: OrderFulfillmentStatus;
  shippingAddress?: string;
  contactPhone?: string;
  createdAt: string;
  items: QuotationItem[];
  settlementReceipts?: OfflineReceiptData[];
}

export interface InvoiceItem {
  id: number;
  productId: number;
  productName: string;
  hsnCode: string;
  quantity: number;
  unitPrice: number;
  taxJurisdiction: string;
  cgstRate: number;
  sgstRate: number;
  utgstRate: number;
  igstRate: number;
  cgstAmount: number;
  sgstAmount: number;
  utgstAmount: number;
  igstAmount: number;
  taxAmount: number;
  taxableGross: number;
  lineTotal: number;
  taxComponentLabel: string;
}

export interface InvoiceData {
  invoiceNumber: string;
  invoiceDate: string;
  orderId: number;
  orderNumber: string;
  orderDate: string;
  quotationId: number;
  acceptedRevisionNumber: number;
  sellerId: number;
  sellerBusinessName: string;
  sellerStoreAddress: string;
  sellerDistrict: string;
  sellerTaluka: string;
  sellerPincode: string;
  sellerGstin: string;
  sellerGstStateCode: string;
  sellerTradeLicenseNumber: string;
  sellerContactName: string;
  sellerEmail: string;
  sellerPhone: string;
  buyerId: number;
  buyerName: string;
  buyerEmail: string;
  buyerPhone: string;
  shippingAddress: string;
  deliveryDistrict: string;
  deliveryPincode: string;
  deliveryStateCode: string;
  items: InvoiceItem[];
  subtotal: number;
  cgstTotal: number;
  sgstTotal: number;
  utgstTotal: number;
  igstTotal: number;
  totalTax: number;
  grandTotal: number;
  totalAmountInPaise: number;
  paidAmountInPaise: number;
  currency: string;
  paymentStatus: OrderPaymentStatus;
  fulfillmentStatus: OrderFulfillmentStatus;
  settlementReceipts: OfflineReceiptData[];
}

export interface OfflineReceiptData {
  id?: number;
  receiptNumber: string;
  orderId: number;
  orderNumber: string;
  totalAmountInPaise: number;
  amountPaidInPaise: number;
  amountInPaise?: number;
  disputeStatus?: string;
  settlementType?: string;
  paymentStatus: OrderPaymentStatus;
  fulfillmentStatus: OrderFulfillmentStatus;
  settledAt: string;
  createdAt?: string;
  referenceNote: string;
}

export interface DisputePayload {
  receiptId: number;
  disputeReason?: string;
  reason?: string;
  farmerNotes?: string;
  claimedAmountInPaise?: number;
}

export interface DisputeData {
  id: number;
  receiptId: number;
  receiptNumber: string;
  orderId: number;
  orderNumber: string;
  disputeReason: string;
  raisedByUsername: string;
  disputeStatus: 'OPEN' | 'RESOLVED' | 'REJECTED';
  resolvedByUsername?: string;
  resolutionNotes?: string;
  raisedAt: string;
  resolvedAt?: string;
}

export interface SellerApplicationData {
  id: number;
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
  status: ApplicationStatus;
  rejectionReason?: string;
  createdAt: string;
}

export interface SellerProfileData {
  id: number;
  businessName: string;
  storeName?: string;
  tradeLicenseNumber: string;
  gstin?: string;
  gstStateCode?: string;
  storeAddress: string;
  district: string;
  taluka: string;
  pincode: string;
  latitude: number;
  longitude: number;
  active: boolean;
  supportsDelivery: boolean;
  deliveryRadiusKm: number;
}

export interface SellerDashboardData {
  sellerId: number;
  businessName: string;
  totalProducts: number;
  activeProducts: number;
  outOfStockProducts: number;
  totalOrders: number;
  pendingOrders: number;
  dispatchedOrders: number;
  completedOrders: number;
  cancelledOrders: number;
  totalRevenueInPaise: number;
  recentOrders: OrderResponse[];
}

export interface PaymentInitiateResponse {
  paymentAttemptId: number;
  orderId: number;
  orderNumber: string;
  gatewayName: string;
  gatewayOrderId: string;
  amountInPaise: number;
  currency: string;
  keyId: string;
}

export interface PaymentVerifyPayload {
  paymentAttemptId: number;
  orderId?: number;
  razorpayOrderId: string;
  razorpayPaymentId: string;
  razorpaySignature: string;
}

export interface PaymentVerifyResponse {
  success: boolean;
  paymentAttemptId: number;
  orderId: number;
  orderNumber: string;
  paymentStatus: OrderPaymentStatus;
  gatewayPaymentId: string;
  amountInPaise: number;
  currency: string;
  message: string;
}

export interface PaymentAttemptDTO {
  id: number;
  orderId: number;
  orderNumber: string;
  amountInPaise: number;
  currency: string;
  paymentMethod: string;
  gatewayName: string;
  gatewayOrderId: string;
  gatewayPaymentId?: string;
  gatewayCaptureStatus: string;
  refundStatus: string;
  signatureVerified: boolean;
  failureReason?: string;
  createdAt: string;
  verifiedAt?: string;
}

export interface AdminPaymentSummary {
  totalCapturedAmountInPaise: number;
  pendingPaymentAmountInPaise: number;
  failedPaymentCount: number;
  successfulPaymentCount: number;
  refundedAmountInPaise: number;
  payments: PaymentAttemptDTO[];
}

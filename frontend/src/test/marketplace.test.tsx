import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, waitFor, fireEvent } from '@testing-library/react';
import React from 'react';
import { BrowserRouter } from 'react-router-dom';
import { AuthProvider } from '../context/AuthContext';
import { LanguageProvider } from '../context/LanguageContext';
import { MarketplaceCatalogPage } from '../pages/MarketplaceCatalogPage';
import { TreatmentRequestsPage } from '../pages/TreatmentRequestsPage';
import { OrderHistoryPage } from '../pages/OrderHistoryPage';
import { SellerPortalPage } from '../pages/SellerPortalPage';
import { AdminMarketplacePage } from '../pages/AdminMarketplacePage';
import { marketplaceService } from '../services/marketplaceService';

// Mock marketplaceService
vi.mock('../services/marketplaceService', () => ({
  marketplaceService: {
    getCategories: vi.fn(),
    getProducts: vi.fn(),
    getProduct: vi.fn(),
    getFarmerTreatmentRequests: vi.fn(),
    getTreatmentRequest: vi.fn(),
    createTreatmentRequest: vi.fn(),
    getMatchedSellers: vi.fn(),
    grantConsent: vi.fn(),
    revokeConsent: vi.fn(),
    getFarmerQuotations: vi.fn(),
    getSellerQuotations: vi.fn(),
    getQuotationsForRequest: vi.fn(),
    createQuotationDraft: vi.fn(),
    appendQuotationRevision: vi.fn(),
    submitQuotation: vi.fn(),
    withdrawQuotation: vi.fn(),
    acceptRevision: vi.fn(),
    checkoutOrder: vi.fn(),
    getOrderById: vi.fn(),
    getFarmerOrders: vi.fn(),
    getSellerOrders: vi.fn(),
    getAdminOrders: vi.fn(),
    updateFulfillmentStatus: vi.fn(),
    recordOfflineSettlement: vi.fn(),
    raiseDispute: vi.fn(),
    resolveDispute: vi.fn(),
    getInvoice: vi.fn(),
    downloadInvoicePdf: vi.fn(),
    downloadReceiptPdf: vi.fn(),
    getMySellerApplication: vi.fn(),
    applyAsSeller: vi.fn(),
    uploadSellerLicense: vi.fn(),
    getSellerProfile: vi.fn(),
    getSellerInventory: vi.fn(),
    addInventoryItem: vi.fn(),
    updateStock: vi.fn(),
    getSellerMatchedRequests: vi.fn(),
    respondToMatch: vi.fn(),
    getConsentedDetails: vi.fn(),
    getAdminSellerApplications: vi.fn(),
    reviewSellerApplication: vi.fn(),
    getAdminSellers: vi.fn(),
    updateSellerStatus: vi.fn(),
    getAdminProducts: vi.fn(),
    toggleProductStatus: vi.fn(),
    cancelOrder: vi.fn(),
    getSellerDashboard: vi.fn(),
    initiatePayment: vi.fn(),
    verifyPayment: vi.fn(),
    getMyPayments: vi.fn(),
    getPaymentById: vi.fn(),
    getPaymentByOrderId: vi.fn(),
    getAdminPaymentSummary: vi.fn(),
    initiatePaymentRefund: vi.fn(),
  },
}));

const renderWithProviders = (ui: React.ReactElement) => {
  return render(
    <BrowserRouter>
      <LanguageProvider>
        <AuthProvider>{ui}</AuthProvider>
      </LanguageProvider>
    </BrowserRouter>
  );
};

describe('Marketplace Frontend Workflows', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(marketplaceService.getAdminProducts).mockResolvedValue([]);
    vi.mocked(marketplaceService.getSellerInventory).mockResolvedValue([]);
    vi.mocked(marketplaceService.getSellerMatchedRequests).mockResolvedValue([]);
    vi.mocked(marketplaceService.getSellerQuotations).mockResolvedValue([]);
    vi.mocked(marketplaceService.getAdminPaymentSummary).mockResolvedValue({
      totalCapturedAmountInPaise: 2500000,
      pendingPaymentAmountInPaise: 500000,
      failedPaymentCount: 1,
      successfulPaymentCount: 15,
      refundedAmountInPaise: 100000,
      payments: [],
    });
    vi.mocked(marketplaceService.getMyPayments).mockResolvedValue([]);
    vi.mocked(marketplaceService.getSellerDashboard).mockResolvedValue({
      sellerId: 1,
      businessName: 'Agro Store',
      totalProducts: 5,
      activeProducts: 5,
      outOfStockProducts: 0,
      totalOrders: 10,
      pendingOrders: 2,
      dispatchedOrders: 1,
      completedOrders: 7,
      cancelledOrders: 0,
      totalRevenueInPaise: 500000,
      recentOrders: [],
    });
  });

  it('renders MarketplaceCatalogPage with category and product listings', async () => {
    vi.mocked(marketplaceService.getCategories).mockResolvedValue([
      { id: 1, code: 'FUNGICIDE', name: 'Fungicides & Bactericides' },
      { id: 2, code: 'FERTILIZER', name: 'Micro-Nutrients & Bio-Fertilizers' },
    ]);
    vi.mocked(marketplaceService.getProducts).mockResolvedValue([
      {
        id: 101,
        brandName: 'Bordeaux Shield Pro',
        genericChemicalName: 'Copper Sulphate 1% + Lime',
        manufacturer: 'AgroChemicals Ltd',
        category: { id: 1, code: 'FUNGICIDE', name: 'Fungicides' },
        active: true,
      },
    ]);

    renderWithProviders(<MarketplaceCatalogPage />);

    expect(screen.getByText(/Marketplace/i)).toBeInTheDocument();

    await waitFor(() => {
      expect(screen.getByText('Bordeaux Shield Pro')).toBeInTheDocument();
      expect(screen.getByText(/Copper Sulphate 1% \+ Lime/i)).toBeInTheDocument();
      expect(screen.getByText(/AgroChemicals Ltd/i)).toBeInTheDocument();
    });
  });

  it('renders TreatmentRequestsPage and displays statutory tax components in quotations', async () => {
    vi.mocked(marketplaceService.getFarmerTreatmentRequests).mockResolvedValue([
      {
        id: 501,
        farmerUserId: 1,
        cropStage: 'FRUIT_GROWTH',
        orchardAreaAcres: 5.5,
        targetDiseaseKey: 'bacterial_blight',
        problemDescription: 'Oily spot lesions appearing on orchard fruit rind',
        quantityNeeded: '10 Litres',
        preferredFulfillmentMode: 'STORE_PICKUP',
        deliveryDistrict: 'Pune',
        deliveryTaluka: 'Baramati',
        deliveryPincode: '413102',
        deliveryStateCode: '27',
        urgencyLevel: 'HIGH',
        status: 'MATCHED',
        createdAt: '2026-10-31T10:00:00Z',
        matchedSellerCount: 2,
      },
    ]);

    vi.mocked(marketplaceService.getCategories).mockResolvedValue([
      { id: 1, code: 'FUNGICIDE', name: 'Fungicides' },
    ]);
    vi.mocked(marketplaceService.getMatchedSellers).mockResolvedValue([]);
    vi.mocked(marketplaceService.getQuotationsForRequest).mockResolvedValue([
      {
        id: 701,
        quotationNumber: 'QT-2026-0001',
        treatmentRequestId: 501,
        sellerId: 10,
        sellerStoreName: 'Baramati Kisan Seva Kendra',
        farmerUserId: 1,
        status: 'SUBMITTED',
        createdAt: '2026-10-31T11:00:00Z',
        updatedAt: '2026-10-31T11:00:00Z',
        currentRevision: {
          revisionNumber: 1,
          status: 'SUBMITTED',
          subtotal: 1000.0,
          taxTotal: 180.0,
          grandTotal: 1180.0,
          validUntil: '2026-11-15T00:00:00Z',
          createdAt: '2026-10-31T11:00:00Z',
          items: [
            {
              id: 901,
              productId: 101,
              productName: 'Bordeaux Shield Pro',
              quantity: 2,
              unitPrice: 500.0,
              hsnCode: '3808',
              cgstRate: 9.0,
              sgstRate: 9.0,
              utgstRate: 0.0,
              igstRate: 0.0,
              taxRate: 18.0,
              taxAmount: 180.0,
              lineTotal: 1180.0,
              taxComponentLabel: 'CGST + SGST',
            },
          ],
        },
      },
    ]);

    renderWithProviders(<TreatmentRequestsPage />);

    await waitFor(() => {
      expect(screen.getByText(/Treatment Requests/i)).toBeInTheDocument();
      expect(screen.getAllByText(/Baramati/i).length).toBeGreaterThan(0);
    });

    await waitFor(() => {
      expect(screen.getByText(/Baramati Kisan Seva Kendra/i)).toBeInTheDocument();
      expect(screen.getByText(/CGST \+ SGST/i)).toBeInTheDocument();
      expect(screen.getByText('₹1180.00')).toBeInTheDocument();
    });
  });

  it('renders OrderHistoryPage with itemized statutory tax breakdown and invoice PDF download trigger', async () => {
    vi.mocked(marketplaceService.getFarmerOrders).mockResolvedValue([
      {
        id: 88,
        orderId: 88,
        orderNumber: 'ORD-2026-9921',
        quotationId: 701,
        acceptedRevisionNumber: 1,
        totalAmountInPaise: 118000,
        paidAmountInPaise: 118000,
        currency: 'INR',
        paymentStatus: 'PAID',
        fulfillmentStatus: 'CONFIRMED',
        sellerStoreName: 'Daman Agri Supplies',
        sellerGstin: '26AAAAA0000A1Z5',
        sellerDistrict: 'Daman',
        buyerFullName: 'Ramesh Patil',
        shippingAddress: 'Plot 4, Baramati, Pune 413102',
        contactPhone: '+91 98220 12345',
        createdAt: '2026-10-31T12:00:00Z',
        cgstAmountInPaise: 9000,
        utgstAmountInPaise: 9000,
        sgstAmountInPaise: 0,
        igstAmountInPaise: 0,
        items: [
          {
            id: 1,
            productId: 101,
            productName: 'Bordeaux Shield Pro',
            batchNumber: 'BT-991',
            quantity: 2,
            unitPrice: 500.0,
            unitPriceInPaise: 50000,
            taxableAmountInPaise: 100000,
            totalAmountInPaise: 118000,
            hsnCode: '3808',
            cgstRate: 9.0,
            sgstRate: 0.0,
            utgstRate: 9.0,
            igstRate: 0.0,
            cgstAmountInPaise: 9000,
            utgstAmountInPaise: 9000,
            sgstAmountInPaise: 0,
            igstAmountInPaise: 0,
            taxRate: 18.0,
            taxAmount: 180.0,
            lineTotal: 1180.0,
            taxComponentLabel: 'CGST + UTGST',
          },
        ],
        settlementReceipts: [
          {
            id: 401,
            receiptNumber: 'RCP-2026-0044',
            orderId: 88,
            orderNumber: 'ORD-2026-9921',
            amountInPaise: 118000,
            amountPaidInPaise: 118000,
            settlementType: 'CASH_ON_DELIVERY',
            paymentStatus: 'PAID',
            fulfillmentStatus: 'CONFIRMED',
            createdAt: '2026-10-31T12:30:00Z',
            referenceNote: 'Cash collected by driver',
          },
        ],
      },
    ]);

    renderWithProviders(<OrderHistoryPage />);

    await waitFor(() => {
      expect(screen.getByText('ORD-2026-9921')).toBeInTheDocument();
    });

    // Click order to open details
    fireEvent.click(screen.getByText('ORD-2026-9921'));

    await waitFor(() => {
      // Distinct UTGST display verification
      expect(screen.getByText(/UTGST Amount \(UT\)/i)).toBeInTheDocument();
      expect(screen.getByText('Download Tax Invoice (PDF)')).toBeInTheDocument();
    });

    // Test invoice download action
    fireEvent.click(screen.getByText('Download Tax Invoice (PDF)'));
    expect(marketplaceService.downloadInvoicePdf).toHaveBeenCalledWith(88, 'ORD-2026-9921');
  });

  it('renders SellerPortalPage and allows dealer onboarding application submission', async () => {
    vi.mocked(marketplaceService.getMySellerApplication).mockResolvedValue(null);
    vi.mocked(marketplaceService.getSellerProfile).mockRejectedValue(new Error('404'));
    vi.mocked(marketplaceService.getProducts).mockResolvedValue([]);

    renderWithProviders(<SellerPortalPage />);

    await waitFor(() => {
      expect(screen.getByText(/Apply for Certified Agri-Input Dealer Account/i)).toBeInTheDocument();
      expect(screen.getByText(/Business \/ Store Name \*/i)).toBeInTheDocument();
    });
  });

  it('renders AdminMarketplacePage and reviews pending seller applications', async () => {
    vi.mocked(marketplaceService.getAdminSellerApplications).mockResolvedValue([
      {
        id: 12,
        businessName: 'Kisan Krushi Seva',
        tradeLicenseNumber: 'TL-MH-8812',
        gstin: '27AAAAA1111A1Z1',
        storeAddress: 'Main Road, Solapur',
        district: 'Solapur',
        taluka: 'Solapur North',
        pincode: '413001',
        latitude: 17.6599,
        longitude: 75.9064,
        supportsDelivery: true,
        deliveryRadiusKm: 30,
        status: 'SUBMITTED',
        createdAt: '2026-10-30T10:00:00Z',
      },
    ]);
    vi.mocked(marketplaceService.getAdminSellers).mockResolvedValue([]);
    vi.mocked(marketplaceService.getAdminOrders).mockResolvedValue([]);

    renderWithProviders(<AdminMarketplacePage />);

    await waitFor(() => {
      expect(screen.getByText('Kisan Krushi Seva')).toBeInTheDocument();
      expect(screen.getByText('TL-MH-8812')).toBeInTheDocument();
      expect(screen.getByText(/Review & Decision/i)).toBeInTheDocument();
    });

    // Click Review & Decision to open modal
    fireEvent.click(screen.getByText(/Review & Decision/i));

    await waitFor(() => {
      expect(screen.getByText('Review Dealer Onboarding Application')).toBeInTheDocument();
      expect(screen.getByText('Approve Application')).toBeInTheDocument();
    });
  });

  it('supports shopping cart operations and displays toxicology details in MarketplaceCatalogPage', async () => {
    vi.mocked(marketplaceService.getCategories).mockResolvedValue([
      { id: 1, code: 'FUNGICIDE', name: 'Fungicides & Bactericides' },
    ]);
    vi.mocked(marketplaceService.getProducts).mockResolvedValue([
      {
        id: 101,
        brandName: 'Bordeaux Shield Pro',
        genericChemicalName: 'Copper Sulphate 1% + Lime',
        manufacturer: 'AgroChemicals Ltd',
        standardPackSize: '1 kg',
        targetCrop: 'Pomegranate',
        toxicityBand: 'BLUE',
        category: { id: 1, code: 'FUNGICIDE', name: 'Fungicides' },
        active: true,
        description: 'Broad-spectrum copper fungicide for bacterial blight control.',
      },
    ]);

    renderWithProviders(<MarketplaceCatalogPage />);

    await waitFor(() => {
      expect(screen.getByText('Bordeaux Shield Pro')).toBeInTheDocument();
      expect(screen.getByText(/BLUE BAND/i)).toBeInTheDocument();
    });

    // Add to cart
    fireEvent.click(screen.getByText(/Add to Cart/i));

    await waitFor(() => {
      expect(screen.getByText(/Cart Summary/i)).toBeInTheDocument();
    });

    // Click Details to open modal
    fireEvent.click(screen.getByText(/Details/i));

    await waitFor(() => {
      expect(screen.getByText(/Safety Instructions & Toxicology/i)).toBeInTheDocument();
      expect(screen.getAllByText(/Broad-spectrum copper fungicide/i).length).toBeGreaterThanOrEqual(1);
    });
  });

  it('supports order cancellation workflow in OrderHistoryPage', async () => {
    vi.mocked(marketplaceService.getFarmerOrders).mockResolvedValue([
      {
        id: 201,
        orderId: 201,
        orderNumber: 'ORD-20261101-1001',
        quotationId: 50,
        acceptedRevisionNumber: 1,
        totalAmountInPaise: 150000,
        paidAmountInPaise: 0,
        currency: 'INR',
        paymentStatus: 'PENDING',
        fulfillmentStatus: 'CREATED',
        createdAt: '2026-11-01T12:00:00Z',
        items: [],
      },
    ]);
    vi.mocked(marketplaceService.cancelOrder).mockResolvedValue({
      id: 201,
      orderId: 201,
      orderNumber: 'ORD-20261101-1001',
      quotationId: 50,
      acceptedRevisionNumber: 1,
      totalAmountInPaise: 150000,
      paidAmountInPaise: 0,
      currency: 'INR',
      paymentStatus: 'PENDING',
      fulfillmentStatus: 'CANCELLED',
      cancellationReason: 'Need to adjust order volume',
      createdAt: '2026-11-01T12:00:00Z',
      items: [],
    });

    renderWithProviders(<OrderHistoryPage />);

    await waitFor(() => {
      expect(screen.getByText('ORD-20261101-1001')).toBeInTheDocument();
    });

    // Select the order to show the details panel
    fireEvent.click(screen.getByText('ORD-20261101-1001'));

    await waitFor(() => {
      expect(screen.getByText(/Cancel Order/i)).toBeInTheDocument();
    });

    fireEvent.click(screen.getByText(/Cancel Order/i));

    await waitFor(() => {
      expect(screen.getByText(/Are you sure you want to cancel this order\?/i)).toBeInTheDocument();
      expect(screen.getByText(/Confirm Cancellation/i)).toBeInTheDocument();
    });
  });

  it('renders seller dashboard metrics in SellerPortalPage', async () => {
    vi.mocked(marketplaceService.getSellerProfile).mockResolvedValue({
      id: 1,
      businessName: 'Krishi Vikas Kendra',
      storeName: 'Krishi Vikas Kendra',
      tradeLicenseNumber: 'TL-MH-5566',
      storeAddress: 'Market Yard, Pune',
      district: 'Pune',
      taluka: 'Haveli',
      pincode: '411037',
      latitude: 18.5204,
      longitude: 73.8567,
      active: true,
      supportsDelivery: true,
      deliveryRadiusKm: 25,
    });
    vi.mocked(marketplaceService.getSellerDashboard).mockResolvedValue({
      sellerId: 1,
      businessName: 'Krishi Vikas Kendra',
      totalProducts: 12,
      activeProducts: 10,
      outOfStockProducts: 2,
      totalOrders: 25,
      pendingOrders: 3,
      dispatchedOrders: 2,
      completedOrders: 20,
      cancelledOrders: 0,
      totalRevenueInPaise: 12500000,
      recentOrders: [],
    });

    renderWithProviders(<SellerPortalPage />);

    await waitFor(() => {
      expect(screen.getByText(/Seller Dashboard/i)).toBeInTheDocument();
      expect(screen.getByText('12')).toBeInTheDocument();
      expect(screen.getByText('25')).toBeInTheDocument();
    });
  });

  it('allows admin to toggle product catalog status in AdminMarketplacePage', async () => {
    vi.mocked(marketplaceService.getAdminSellerApplications).mockResolvedValue([]);
    vi.mocked(marketplaceService.getAdminSellers).mockResolvedValue([]);
    vi.mocked(marketplaceService.getAdminOrders).mockResolvedValue([]);
    vi.mocked(marketplaceService.getAdminProducts).mockResolvedValue([
      {
        id: 301,
        brandName: 'PomeClean Bio',
        genericChemicalName: 'Bacillus subtilis',
        manufacturer: 'BioCrop Tech',
        standardPackSize: '500 ml',
        targetCrop: 'Pomegranate',
        toxicityBand: 'GREEN',
        active: true,
        category: { id: 1, code: 'BIO_STIMULANT', name: 'Bio Stimulants' },
      },
    ]);
    vi.mocked(marketplaceService.toggleProductStatus).mockResolvedValue({
      id: 301,
      brandName: 'PomeClean Bio',
      genericChemicalName: 'Bacillus subtilis',
      manufacturer: 'BioCrop Tech',
      standardPackSize: '500 ml',
      targetCrop: 'Pomegranate',
      toxicityBand: 'GREEN',
      active: false,
      category: { id: 1, code: 'BIO_STIMULANT', name: 'Bio Stimulants' },
    });

    renderWithProviders(<AdminMarketplacePage />);

    await waitFor(() => {
      expect(screen.getByText(/Product Moderation/i)).toBeInTheDocument();
    });

    fireEvent.click(screen.getByText(/Product Moderation/i));

    await waitFor(() => {
      expect(screen.getByText('PomeClean Bio')).toBeInTheDocument();
      expect(screen.getByText(/Deactivate Product/i)).toBeInTheDocument();
    });

    fireEvent.click(screen.getByText(/Deactivate Product/i));

    await waitFor(() => {
      expect(marketplaceService.toggleProductStatus).toHaveBeenCalledWith(301, false);
    });
  });

  it('supports online Razorpay payment workflow and signature verification in OrderHistoryPage', async () => {
    vi.mocked(marketplaceService.getFarmerOrders).mockResolvedValue([
      {
        id: 501,
        orderId: 501,
        orderNumber: 'ORD-20261101-5501',
        quotationId: 70,
        acceptedRevisionNumber: 1,
        totalAmountInPaise: 250000,
        paidAmountInPaise: 0,
        currency: 'INR',
        paymentStatus: 'PENDING',
        fulfillmentStatus: 'CREATED',
        createdAt: '2026-11-01T14:00:00Z',
        items: [],
      },
    ]);
    vi.mocked(marketplaceService.initiatePayment).mockResolvedValue({
      paymentAttemptId: 88,
      orderId: 501,
      orderNumber: 'ORD-20261101-5501',
      gatewayName: 'RAZORPAY',
      gatewayOrderId: 'order_rzp_test_5501',
      amountInPaise: 250000,
      currency: 'INR',
      keyId: 'rzp_test_mock',
    });
    vi.mocked(marketplaceService.verifyPayment).mockResolvedValue({
      success: true,
      paymentAttemptId: 88,
      orderId: 501,
      orderNumber: 'ORD-20261101-5501',
      paymentStatus: 'PAID',
      gatewayPaymentId: 'pay_rzp_mock_5501',
      amountInPaise: 250000,
      currency: 'INR',
      message: 'Payment verified and confirmed',
    });

    // Mock window.Razorpay
    (window as any).Razorpay = function (options: any) {
      this.open = () => {
        options.handler({
          razorpay_order_id: 'order_rzp_test_5501',
          razorpay_payment_id: 'pay_rzp_mock_5501',
          razorpay_signature: 'sig_valid_hex',
        });
      };
    };

    renderWithProviders(<OrderHistoryPage />);

    await waitFor(() => {
      expect(screen.getByText('ORD-20261101-5501')).toBeInTheDocument();
    });

    fireEvent.click(screen.getByText('ORD-20261101-5501'));

    await waitFor(() => {
      expect(screen.getByText(/Pay with Razorpay/i)).toBeInTheDocument();
    });

    fireEvent.click(screen.getByText(/Pay with Razorpay/i));

    await waitFor(() => {
      expect(marketplaceService.initiatePayment).toHaveBeenCalledWith(501, 'ONLINE_GATEWAY');
      expect(marketplaceService.verifyPayment).toHaveBeenCalledWith({
        paymentAttemptId: 88,
        orderId: 501,
        razorpayOrderId: 'order_rzp_test_5501',
        razorpayPaymentId: 'pay_rzp_mock_5501',
        razorpaySignature: 'sig_valid_hex',
      });
      expect(screen.getByText(/Payment Verified & Confirmed/i)).toBeInTheDocument();
    });
  });

  it('displays payment history records for orders in OrderHistoryPage', async () => {
    vi.mocked(marketplaceService.getFarmerOrders).mockResolvedValue([
      {
        id: 502,
        orderId: 502,
        orderNumber: 'ORD-20261101-5502',
        quotationId: 71,
        acceptedRevisionNumber: 1,
        totalAmountInPaise: 300000,
        paidAmountInPaise: 300000,
        currency: 'INR',
        paymentStatus: 'PAID',
        fulfillmentStatus: 'CONFIRMED',
        createdAt: '2026-11-01T15:00:00Z',
        items: [],
      },
    ]);
    vi.mocked(marketplaceService.getPaymentByOrderId).mockResolvedValue({
      id: 99,
      orderId: 502,
      orderNumber: 'ORD-20261101-5502',
      amountInPaise: 300000,
      currency: 'INR',
      paymentMethod: 'ONLINE_GATEWAY',
      gatewayName: 'RAZORPAY',
      gatewayOrderId: 'order_rzp_5502',
      gatewayPaymentId: 'pay_rzp_5502_confirmed',
      gatewayCaptureStatus: 'CAPTURED',
      refundStatus: 'NONE',
      signatureVerified: true,
      createdAt: '2026-11-01T15:05:00Z',
      verifiedAt: '2026-11-01T15:05:05Z',
    });

    renderWithProviders(<OrderHistoryPage />);

    await waitFor(() => {
      expect(screen.getByText('ORD-20261101-5502')).toBeInTheDocument();
    });

    fireEvent.click(screen.getByText('ORD-20261101-5502'));

    await waitFor(() => {
      expect(screen.getByText(/Payment History/i)).toBeInTheDocument();
    });

    fireEvent.click(screen.getByText(/Payment History/i));

    await waitFor(() => {
      expect(marketplaceService.getPaymentByOrderId).toHaveBeenCalledWith(502);
      expect(screen.getByText('order_rzp_5502')).toBeInTheDocument();
      expect(screen.getByText('pay_rzp_5502_confirmed')).toBeInTheDocument();
    });
  });

  it('renders admin payment metrics, transactions list, and refund modal in AdminMarketplacePage', async () => {
    vi.mocked(marketplaceService.getAdminSellerApplications).mockResolvedValue([]);
    vi.mocked(marketplaceService.getAdminSellers).mockResolvedValue([]);
    vi.mocked(marketplaceService.getAdminOrders).mockResolvedValue([]);
    vi.mocked(marketplaceService.getAdminProducts).mockResolvedValue([]);
    vi.mocked(marketplaceService.getAdminPaymentSummary).mockResolvedValue({
      totalCapturedAmountInPaise: 15000000,
      pendingPaymentAmountInPaise: 2000000,
      failedPaymentCount: 2,
      successfulPaymentCount: 45,
      refundedAmountInPaise: 500000,
      payments: [
        {
          id: 101,
          orderId: 701,
          orderNumber: 'ORD-20261101-7001',
          amountInPaise: 500000,
          currency: 'INR',
          paymentMethod: 'ONLINE_GATEWAY',
          gatewayName: 'RAZORPAY',
          gatewayOrderId: 'order_rzp_7001',
          gatewayPaymentId: 'pay_rzp_7001',
          gatewayCaptureStatus: 'CAPTURED',
          refundStatus: 'NONE',
          signatureVerified: true,
          createdAt: '2026-11-01T16:00:00Z',
        },
      ],
    });
    vi.mocked(marketplaceService.initiatePaymentRefund).mockResolvedValue({ success: true });

    renderWithProviders(<AdminMarketplacePage />);

    await waitFor(() => {
      expect(screen.getByText(/Payments & Gateway/i)).toBeInTheDocument();
    });

    fireEvent.click(screen.getByText(/Payments & Gateway/i));

    await waitFor(() => {
      expect(screen.getByText('ORD-20261101-7001')).toBeInTheDocument();
      expect(screen.getByText('pay_rzp_7001')).toBeInTheDocument();
      expect(screen.getByText(/Issue Refund/i)).toBeInTheDocument();
    });

    fireEvent.click(screen.getByText(/Issue Refund/i));

    await waitFor(() => {
      expect(screen.getByText(/Confirm Refund/i)).toBeInTheDocument();
    });

    fireEvent.click(screen.getByText(/Confirm Refund/i));

    await waitFor(() => {
      expect(marketplaceService.initiatePaymentRefund).toHaveBeenCalledWith({
        paymentAttemptId: 101,
        amountInPaise: 500000,
        reason: 'Administrative refund requested',
      });
    });
  });
});

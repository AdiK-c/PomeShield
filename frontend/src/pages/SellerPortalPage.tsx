import React, { useState, useEffect } from 'react';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';
import { marketplaceService } from '../services/marketplaceService';
import { getActiveDemoRole } from '../utils/demoMode';
import { PageContainer } from '../components/layout';
import { PageHeader, StatCard, ContentCard, DataTable, EmptyState } from '../components/dashboard';
import type { Column } from '../components/dashboard/DataTable';
import {
  SellerApplicationData,
  SellerProfileData,
  SellerInventoryItem,
  SellerDashboardData,
  Product,
  Quotation,
  TreatmentRequest,
} from '../types/marketplace';
import {
  Store,
  FileCheck,
  Package,
  Plus,
  RefreshCw,
  AlertCircle,
  CheckCircle,
  Clock,
  Send,
  Edit,
  Trash2,
  FileText,
  Truck,
  MapPin,
  X,
  Eye,
  ShieldCheck,
  ChevronRight,
  TrendingUp,
  BarChart3,
  DollarSign,
  ShoppingBag,
} from 'lucide-react';

export const SellerPortalPage: React.FC = () => {
  const { user } = useAuth();
  const { t, language } = useLanguage();

  // Portal State
  const [loading, setLoading] = useState<boolean>(() => {
    if (getActiveDemoRole() === 'seller') return false;
    return true;
  });
  const [error, setError] = useState<string | null>(null);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);

  // Application & Profile
  const [application, setApplication] = useState<SellerApplicationData | null>(() => {
    if (getActiveDemoRole() === 'seller') {
      return {
        id: 1,
        businessName: 'Kisan Krishi Seva Kendra',
        tradeLicenseNumber: 'MH-PUN-TL-2024-8891',
        gstin: '27AABCU9603R1ZM',
        district: 'Pune',
        taluka: 'Baramati',
        storeAddress: 'Main Market Yard, Baramati, Dist. Pune - 413102',
        pincode: '413102',
        latitude: 18.15,
        longitude: 74.58,
        status: 'APPROVED',
        supportsDelivery: true,
        deliveryRadiusKm: 25,
        createdAt: '2026-10-01T10:00:00Z',
      };
    }
    return null;
  });

  const [profile, setProfile] = useState<SellerProfileData | null>(() => {
    if (getActiveDemoRole() === 'seller') {
      return {
        id: 1,
        storeName: 'Kisan Krishi Seva Kendra',
        businessName: 'Kisan Krishi Seva Kendra',
        tradeLicenseNumber: 'MH-PUN-TL-2024-8891',
        gstin: '27AABCU9603R1ZM',
        district: 'Pune',
        taluka: 'Baramati',
        storeAddress: 'Main Market Yard, Baramati, Dist. Pune - 413102',
        pincode: '413102',
        latitude: 18.15,
        longitude: 74.58,
        active: true,
        supportsDelivery: true,
        deliveryRadiusKm: 25,
      };
    }
    return null;
  });

  const [dashboardData, setDashboardData] = useState<SellerDashboardData | null>(() => {
    if (getActiveDemoRole() === 'seller') {
      return {
        sellerId: 1,
        businessName: 'Kisan Krishi Seva Kendra',
        totalProducts: 24,
        activeProducts: 22,
        outOfStockProducts: 2,
        totalOrders: 18,
        pendingOrders: 3,
        dispatchedOrders: 4,
        completedOrders: 11,
        cancelledOrders: 0,
        totalRevenueInPaise: 4500000,
        recentOrders: [
          {
            orderId: 101,
            id: 101,
            orderNumber: 'ORD-2026-0891',
            quotationId: 401,
            acceptedRevisionNumber: 1,
            currency: 'INR',
            paidAmountInPaise: 116000,
            fulfillmentStatus: 'DISPATCHED' as const,
            paymentStatus: 'PAID' as const,
            createdAt: '2026-11-01T09:30:00Z',
            totalAmountInPaise: 116000,
            items: [
              { id: 1, productName: 'Copper Shield 50 WP', quantity: 2, unitPricePaise: 58000 } as any,
            ],
          } as any,
          {
            orderId: 102,
            id: 102,
            orderNumber: 'ORD-2026-0892',
            quotationId: 402,
            acceptedRevisionNumber: 1,
            currency: 'INR',
            paidAmountInPaise: 0,
            fulfillmentStatus: 'PENDING' as const,
            paymentStatus: 'PENDING' as const,
            createdAt: '2026-11-01T14:15:00Z',
            totalAmountInPaise: 42000,
            items: [
              { id: 2, productName: 'Streptocycline 90:10', quantity: 4, unitPricePaise: 10500 } as any,
            ],
          } as any,
        ] as any,
      };
    }
    return null;
  });
  const [activeTab, setActiveTab] = useState<'dashboard' | 'requests' | 'quotations' | 'inventory' | 'profile'>('dashboard');

  // Application form fields (if not yet applied)
  const [businessName, setBusinessName] = useState('');
  const [tradeLicenseNumber, setTradeLicenseNumber] = useState('');
  const [gstin, setGstin] = useState('');
  const [storeAddress, setStoreAddress] = useState('');
  const [district, setDistrict] = useState('Pune');
  const [taluka, setTaluka] = useState('');
  const [pincode, setPincode] = useState('');
  const [latitude, setLatitude] = useState('18.5204');
  const [longitude, setLongitude] = useState('73.8567');
  const [supportsDelivery, setSupportsDelivery] = useState(true);
  const [deliveryRadiusKm, setDeliveryRadiusKm] = useState('25');
  const [licenseFile, setLicenseFile] = useState<File | null>(null);
  const [licenseType, setLicenseType] = useState('PESTICIDE_RETAIL');
  const [licenseNumber, setLicenseNumber] = useState('');
  const [issuingAuthority, setIssuingAuthority] = useState('Department of Agriculture, Maharashtra');
  const [validTo, setValidTo] = useState('2028-12-31');
  const [submittingApp, setSubmittingApp] = useState(false);

  // Matched Requests State
  const [matchedRequests, setMatchedRequests] = useState<any[]>(() => {
    if (getActiveDemoRole() === 'seller') {
      return [
        {
          id: 301,
          treatmentRequestId: 301,
          requestNumber: 'REQ-2026-0301',
          matchStatus: 'MATCHED',
          diseaseName: 'Bacterial Blight (Telya)',
          farmerTaluka: 'Baramati',
          farmerDistrict: 'Pune',
          farmerNotes: 'Need urgent bactericide and copper spray formulation for 5-acre orchard.',
          createdAt: '2026-11-01T08:00:00Z',
        },
      ];
    }
    return [];
  });
  const [selectedRequestDetails, setSelectedRequestDetails] = useState<any | null>(null);

  // Quotation Creation State
  const [showQuotationModal, setShowQuotationModal] = useState(false);
  const [targetRequest, setTargetRequest] = useState<any | null>(null);
  const [quotationNotes, setQuotationNotes] = useState('');
  const [quoteItems, setQuoteItems] = useState<
    Array<{
      sellerInventoryId: number;
      productId: number;
      quantity: number;
      unitPrice: number;
      hsnCode: string;
      notes: string;
    }>
  >([]);
  const [submittingQuote, setSubmittingQuote] = useState(false);

  // Seller Quotations
  const [sellerQuotes, setSellerQuotes] = useState<Quotation[]>(() => {
    if (getActiveDemoRole() === 'seller') {
      return [
        {
          id: 401,
          quotationNumber: 'QTN-2026-0401',
          status: 'SUBMITTED',
          createdAt: '2026-11-01T10:30:00Z',
          activeRevision: {
            id: 1,
            revisionNumber: 1,
            totalAmountInPaise: 126500,
            items: [
              { id: 1, productId: 10, productName: 'Copper Shield 50 WP', quantity: 2, unitPriceInPaise: 58000 },
              { id: 2, productId: 11, productName: 'Streptocycline 90:10', quantity: 1, unitPriceInPaise: 10500 },
            ],
          },
        } as unknown as Quotation,
      ];
    }
    return [];
  });

  // Inventory State
  const [inventory, setInventory] = useState<SellerInventoryItem[]>(() => {
    if (getActiveDemoRole() === 'seller') {
      return [
        { id: 1, sellerId: 1, productId: 10, productName: 'Copper Shield 50 WP', batchNumber: 'CS-2026-08', stockQuantity: 45, reservedQuantity: 0, unitOfMeasure: 'KG', mrpInr: 650, sellingPriceInr: 580, available: true },
        { id: 2, sellerId: 1, productId: 11, productName: 'Streptocycline 90:10', batchNumber: 'ST-2026-02', stockQuantity: 80, reservedQuantity: 0, unitOfMeasure: 'PACK', mrpInr: 120, sellingPriceInr: 105, available: true },
      ];
    }
    return [];
  });
  const [catalogProducts, setCatalogProducts] = useState<Product[]>([]);
  const [showAddInventoryModal, setShowAddInventoryModal] = useState(false);
  const [newInvProductId, setNewInvProductId] = useState<number | ''>('');
  const [newInvBatch, setNewInvBatch] = useState('');
  const [newInvStock, setNewInvStock] = useState('100');
  const [newInvUom, setNewInvUom] = useState('LITRE');
  const [newInvMrp, setNewInvMrp] = useState('450');
  const [newInvPrice, setNewInvPrice] = useState('400');
  const [newInvExpiry, setNewInvExpiry] = useState('2027-12-31');
  const [submittingInventory, setSubmittingInventory] = useState(false);

  const inventoryColumns: Column<SellerInventoryItem>[] = [
    {
      header: 'Product',
      accessor: 'productName',
      render: (item) => (
        <div>
          <div style={{ fontWeight: 600, color: 'var(--color-text, #25352A)' }}>{item.productName}</div>
          <div style={{ fontSize: '0.75rem', color: 'var(--color-text-muted, #5C6E60)' }}>
            Batch: <span style={{ fontFamily: 'monospace' }}>{item.batchNumber || '-'}</span>
          </div>
        </div>
      ),
    },
    {
      header: 'Stock',
      align: 'right',
      render: (item) => (
        <span
          style={{
            fontWeight: 700,
            color: item.stockQuantity < 10 ? '#DC2626' : 'var(--color-text, #25352A)',
          }}
        >
          {item.stockQuantity} {item.unitOfMeasure}
        </span>
      ),
    },
    {
      header: 'MRP',
      align: 'right',
      render: (item) => (
        <span style={{ fontFamily: 'monospace', color: 'var(--color-text-muted, #5C6E60)' }}>
          ₹{item.mrpInr.toFixed(2)}
        </span>
      ),
    },
    {
      header: 'Selling Price',
      align: 'right',
      render: (item) => (
        <span style={{ fontFamily: 'monospace', fontWeight: 700, color: '#166534' }}>
          ₹{item.sellingPriceInr.toFixed(2)}
        </span>
      ),
    },
    {
      header: 'Actions',
      align: 'right',
      render: (item) => (
        <div style={{ display: 'inline-flex', gap: '0.4rem', justifyContent: 'flex-end' }}>
          <button
            type="button"
            onClick={() => handleStockUpdate(item, item.stockQuantity + 10)}
            className="btn btn-sm btn-outline"
            style={{ padding: '0.25rem 0.6rem', fontSize: '0.75rem' }}
          >
            +10 Stock
          </button>
          <button
            type="button"
            onClick={() => handleStockUpdate(item, Math.max(0, item.stockQuantity - 10))}
            className="btn btn-sm btn-outline"
            style={{ padding: '0.25rem 0.6rem', fontSize: '0.75rem', color: '#DC2626', borderColor: 'rgba(220, 38, 38, 0.3)' }}
          >
            -10
          </button>
        </div>
      ),
    },
  ];

  // Load Portal Data
  const loadPortalData = async () => {
    const isDemo = getActiveDemoRole() === 'seller';
    if (!isDemo) {
      setLoading(true);
    }
    setError(null);
    try {
      if (isDemo) {
        setLoading(false);
        return;
      }

      let activeSeller = user?.role === 'ROLE_SELLER';

      // 1. Try to load profile (if approved)
      try {
        const prof = await marketplaceService.getSellerProfile();
        setProfile(prof);
        if (prof?.active) {
          activeSeller = true;
        }
      } catch (err: any) {
        setProfile(null);
      }

      // 2. Try to load application
      try {
        const app = await marketplaceService.getMySellerApplication();
        setApplication(app);
      } catch (err: any) {
        setApplication(null);
      }

      // 3. Load catalog products (for inventory creation)
      try {
        const prods = await marketplaceService.getProducts();
        setCatalogProducts(prods);
        if (prods.length > 0) setNewInvProductId(prods[0].id);
      } catch (e) {
        // ignore
      }

      // 4. If approved or active seller, load operational data
      if (activeSeller) {
        const [inv, requests, quotes, dash] = await Promise.allSettled([
          marketplaceService.getSellerInventory(),
          marketplaceService.getSellerMatchedRequests(),
          marketplaceService.getSellerQuotations(),
          marketplaceService.getSellerDashboard(),
        ]);

        if (inv.status === 'fulfilled') setInventory(Array.isArray(inv.value) ? inv.value : []);
        if (requests.status === 'fulfilled') setMatchedRequests(Array.isArray(requests.value) ? requests.value : []);
        if (quotes.status === 'fulfilled') setSellerQuotes(Array.isArray(quotes.value) ? quotes.value : []);
        if (dash.status === 'fulfilled') setDashboardData(dash.value);
      }
    } catch (err: any) {
      setError(err.response?.data?.message || err.message || 'Error loading seller data.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadPortalData();
  }, [user]);

  // Handle Application Submission
  const handleApply = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!licenseFile) {
      alert('Please select a license document file to upload.');
      return;
    }
    setSubmittingApp(true);
    try {
      const app = await marketplaceService.applyAsSeller({
        businessName,
        tradeLicenseNumber,
        gstin: gstin.trim() || undefined,
        storeAddress,
        district,
        taluka,
        pincode,
        latitude: parseFloat(latitude),
        longitude: parseFloat(longitude),
        supportsDelivery,
        deliveryRadiusKm: parseFloat(deliveryRadiusKm),
      });

      // Upload license document
      const formData = new FormData();
      formData.append('file', licenseFile);
      formData.append('licenseType', licenseType);
      formData.append('licenseNumber', licenseNumber || tradeLicenseNumber);
      formData.append('issuingAuthority', issuingAuthority);
      formData.append('validTo', validTo);

      await marketplaceService.uploadSellerLicense(app.id, formData);

      setSuccessMessage('Seller onboarding application submitted successfully! It is now pending admin review.');
      loadPortalData();
    } catch (err: any) {
      alert(err.response?.data?.message || err.message || 'Failed to submit application.');
    } finally {
      setSubmittingApp(false);
    }
  };

  // Handle Adding Inventory
  const handleAddInventory = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!newInvProductId) return;
    setSubmittingInventory(true);
    try {
      await marketplaceService.addInventoryItem({
        productId: Number(newInvProductId),
        batchNumber: newInvBatch,
        stockQuantity: parseInt(newInvStock, 10),
        unitOfMeasure: newInvUom,
        mrpInr: parseFloat(newInvMrp),
        sellingPriceInr: parseFloat(newInvPrice),
        expiryDate: newInvExpiry || undefined,
      });
      setShowAddInventoryModal(false);
      setSuccessMessage('Inventory item added successfully.');
      const updatedInv = await marketplaceService.getSellerInventory();
      setInventory(updatedInv);
    } catch (err: any) {
      alert(err.response?.data?.message || err.message || 'Failed to add inventory.');
    } finally {
      setSubmittingInventory(false);
    }
  };

  // Handle Stock Update (+/-)
  const handleStockUpdate = async (item: SellerInventoryItem, adjustment: number) => {
    try {
      const updated = await marketplaceService.updateStock(item.id, adjustment);
      setInventory((prev) => prev.map((i) => (i.id === item.id ? updated : i)));
      setSuccessMessage(`Stock updated for ${item.productName}.`);
    } catch (err: any) {
      alert(err.response?.data?.message || err.message || 'Failed to update stock.');
    }
  };

  // Handle Responding to Match
  const handleRespondMatch = async (reqId: number, response: 'INTERESTED' | 'DECLINED') => {
    try {
      await marketplaceService.respondToMatch(reqId, response);
      setSuccessMessage(`Marked response as ${response}.`);
      loadPortalData();
    } catch (err: any) {
      alert(err.response?.data?.message || err.message || 'Failed to respond to request.');
    }
  };

  // Handle Viewing Consented Details
  const handleViewConsented = async (reqId: number) => {
    try {
      const details = await marketplaceService.getConsentedDetails(reqId);
      setSelectedRequestDetails(details);
    } catch (err: any) {
      alert(err.response?.data?.message || err.message || 'Failed to fetch consented details.');
    }
  };

  // Open Quotation Modal
  const handleOpenQuotation = (request: any) => {
    setTargetRequest(request);
    setQuotationNotes('');
    // default quote item if inventory available
    if (inventory.length > 0) {
      const first = inventory[0];
      setQuoteItems([
        {
          sellerInventoryId: first.id,
          productId: first.productId,
          quantity: 1,
          unitPrice: first.sellingPriceInr,
          hsnCode: '3808',
          notes: 'Standard protective treatment pack',
        },
      ]);
    } else {
      setQuoteItems([]);
    }
    setShowQuotationModal(true);
  };

  // Submit Quotation Draft & Submit to Farmer
  const handleSubmitQuotation = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!targetRequest || quoteItems.length === 0) return;
    setSubmittingQuote(true);
    try {
      // 1. Create draft
      const quotation = await marketplaceService.createQuotationDraft({
        treatmentRequestId: targetRequest.treatmentRequestId || targetRequest.id,
        farmerUserId: targetRequest.farmerUserId || 1,
        notes: quotationNotes.trim() || undefined,
        items: quoteItems.map((item) => ({
          sellerInventoryId: item.sellerInventoryId,
          productId: item.productId,
          quantity: item.quantity,
          unitPrice: Math.round(item.unitPrice * 100), // convert to paise
          hsnCode: item.hsnCode,
          notes: item.notes,
        })),
      });

      // 2. Submit to farmer
      await marketplaceService.submitQuotation(quotation.id);

      setShowQuotationModal(false);
      setSuccessMessage('Quotation submitted successfully to the farmer with real-time tax calculation.');
      loadPortalData();
    } catch (err: any) {
      alert(err.response?.data?.message || err.message || 'Failed to submit quotation.');
    } finally {
      setSubmittingQuote(false);
    }
  };

  const isApproved = profile?.active || application?.status === 'APPROVED';

  return (
    <PageContainer>
      {/* Top Banner using shared PageHeader */}
      <PageHeader
        badgeLabel={
          isApproved
            ? (language === 'mr' ? 'प्रमाणित कृषी-विक्रेता' : 'Certified Agri-Input Dealer')
            : (language === 'mr' ? 'विक्रेता नोंदणी' : 'Dealer Registration')
        }
        badgeDotColor="#8EAD67"
        badgeTextColor="#B4CE93"
        title={profile?.storeName || application?.businessName || (language === 'mr' ? 'विक्रेता पोर्टल' : 'Agri-Dealer Seller Portal')}
        subtitle={
          isApproved
            ? `Licensed Agri-Input Supplier • District: ${profile?.district || application?.district || 'Pune'} • GSTIN: ${profile?.gstin || application?.gstin || 'Registered'}`
            : 'Register and manage your certified agri-input business on PomeShield'
        }
        icon={Store}
        actions={
          application ? (
            <span
              className={`badge ${
                application.status === 'APPROVED'
                  ? 'badge-success'
                  : application.status === 'REJECTED'
                  ? 'badge-danger'
                  : 'badge-warning'
              }`}
              style={{ fontSize: '0.8rem', padding: '0.45rem 0.9rem' }}
            >
              Status: {application.status}
            </span>
          ) : undefined
        }
      />

      {successMessage && (
        <div className="p-4 bg-emerald-50 border border-emerald-300 text-emerald-800 rounded-lg flex items-center justify-between text-sm">
          <div className="flex items-center gap-2">
            <CheckCircle className="w-5 h-5 text-emerald-600" />
            <span>{successMessage}</span>
          </div>
          <button type="button" onClick={() => setSuccessMessage(null)} className="text-emerald-700 hover:text-emerald-900">
            <X className="w-4 h-4" />
          </button>
        </div>
      )}

      {/* Main Content */}
      {loading ? (
        <div className="p-16 text-center text-gray-500">
          <RefreshCw className="w-8 h-8 mx-auto animate-spin text-emerald-600 mb-3" />
          <p>Loading seller portal...</p>
        </div>
      ) : !isApproved && !application ? (
        /* Onboarding Registration Form */
        <div className="bg-white rounded-xl border border-gray-200 p-8 shadow-sm max-w-3xl mx-auto space-y-6">
          <div className="border-b pb-4">
            <h2 className="text-xl font-bold text-gray-900 flex items-center gap-2">
              <ShieldCheck className="w-6 h-6 text-emerald-600" />
              Apply for Certified Agri-Input Dealer Account
            </h2>
            <p className="text-sm text-gray-500 mt-1">
              Provide your government trade license, mandatory seed/pesticide retail authorization, and store location
              to receive matched farmer treatment requests.
            </p>
          </div>

          <form onSubmit={handleApply} className="space-y-5 text-sm">
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <label className="block text-xs font-semibold text-gray-700 mb-1">Business / Store Name *</label>
                <input
                  type="text"
                  required
                  value={businessName}
                  onChange={(e) => setBusinessName(e.target.value)}
                  placeholder="e.g. Kisan Seva Kendra"
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-emerald-500"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-gray-700 mb-1">Trade License Number *</label>
                <input
                  type="text"
                  required
                  value={tradeLicenseNumber}
                  onChange={(e) => setTradeLicenseNumber(e.target.value)}
                  placeholder="e.g. TL-MH-2024-998"
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-emerald-500"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-gray-700 mb-1">
                  GSTIN (15-character statutory GST code)
                </label>
                <input
                  type="text"
                  maxLength={15}
                  value={gstin}
                  onChange={(e) => setGstin(e.target.value.toUpperCase())}
                  placeholder="e.g. 27AAAAA0000A1Z5"
                  className="w-full px-3 py-2 border rounded-lg font-mono uppercase focus:ring-2 focus:ring-emerald-500"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-gray-700 mb-1">District *</label>
                <input
                  type="text"
                  required
                  value={district}
                  onChange={(e) => setDistrict(e.target.value)}
                  placeholder="e.g. Pune, Solapur, Nashik"
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-emerald-500"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-gray-700 mb-1">Taluka / Sub-district *</label>
                <input
                  type="text"
                  required
                  value={taluka}
                  onChange={(e) => setTaluka(e.target.value)}
                  placeholder="e.g. Baramati, Indapur"
                  className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-emerald-500"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-gray-700 mb-1">Pincode (6 digits) *</label>
                <input
                  type="text"
                  required
                  maxLength={6}
                  value={pincode}
                  onChange={(e) => setPincode(e.target.value)}
                  placeholder="e.g. 413102"
                  className="w-full px-3 py-2 border rounded-lg font-mono focus:ring-2 focus:ring-emerald-500"
                />
              </div>
            </div>

            <div>
              <label className="block text-xs font-semibold text-gray-700 mb-1">Physical Store Address *</label>
              <textarea
                rows={2}
                required
                value={storeAddress}
                onChange={(e) => setStoreAddress(e.target.value)}
                placeholder="Full street address of your retail outlet"
                className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-emerald-500"
              />
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div className="flex items-center gap-2 pt-4">
                <input
                  type="checkbox"
                  id="delivCheck"
                  checked={supportsDelivery}
                  onChange={(e) => setSupportsDelivery(e.target.checked)}
                  className="w-4 h-4 text-emerald-600 rounded"
                />
                <label htmlFor="delivCheck" className="text-xs font-medium text-gray-800">
                  Offers Farm Delivery to Orchard
                </label>
              </div>

              {supportsDelivery && (
                <div>
                  <label className="block text-xs font-semibold text-gray-700 mb-1">Delivery Radius (km)</label>
                  <input
                    type="number"
                    value={deliveryRadiusKm}
                    onChange={(e) => setDeliveryRadiusKm(e.target.value)}
                    className="w-full px-3 py-2 border rounded-lg focus:ring-2 focus:ring-emerald-500"
                  />
                </div>
              )}
            </div>

            {/* License Upload Section */}
            <div className="p-4 bg-emerald-50/50 border border-emerald-200 rounded-lg space-y-3">
              <h3 className="text-xs font-bold text-emerald-900 uppercase tracking-wider flex items-center gap-1.5">
                <FileCheck className="w-4 h-4 text-emerald-700" />
                Upload Agriculture License Document *
              </h3>
              <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
                <div>
                  <label className="block text-xs font-medium text-gray-700 mb-1">License Type</label>
                  <select
                    value={licenseType}
                    onChange={(e) => setLicenseType(e.target.value)}
                    className="w-full px-3 py-2 border rounded bg-white text-xs"
                  >
                    <option value="PESTICIDE_RETAIL">Pesticide Retail License</option>
                    <option value="FERTILIZER_SALE">Fertilizer Dealership</option>
                    <option value="SEED_SALE">Seed License</option>
                  </select>
                </div>
                <div>
                  <label className="block text-xs font-medium text-gray-700 mb-1">Issuing Authority</label>
                  <input
                    type="text"
                    value={issuingAuthority}
                    onChange={(e) => setIssuingAuthority(e.target.value)}
                    className="w-full px-3 py-2 border rounded text-xs"
                  />
                </div>
                <div>
                  <label className="block text-xs font-medium text-gray-700 mb-1">Valid Until</label>
                  <input
                    type="date"
                    value={validTo}
                    onChange={(e) => setValidTo(e.target.value)}
                    className="w-full px-3 py-2 border rounded text-xs"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-medium text-gray-700 mb-1">
                  Document File (PDF, PNG, JPG - max 10MB) *
                </label>
                <input
                  type="file"
                  required
                  accept=".pdf,.png,.jpg,.jpeg"
                  onChange={(e) => setLicenseFile(e.target.files ? e.target.files[0] : null)}
                  className="w-full text-xs text-gray-600 file:mr-4 file:py-2 file:px-4 file:rounded file:border-0 file:text-xs file:font-semibold file:bg-emerald-600 file:text-white hover:file:bg-emerald-700"
                />
              </div>
            </div>

            <button
              type="submit"
              disabled={submittingApp}
              className="w-full py-2.5 bg-emerald-600 text-white rounded-lg font-semibold hover:bg-emerald-700 disabled:opacity-50 transition"
            >
              {submittingApp ? 'Submitting Application...' : 'Submit Seller Application'}
            </button>
          </form>
        </div>
      ) : !isApproved && application?.status === 'SUBMITTED' ? (
        /* Pending Review Screen */
        <div className="bg-white rounded-xl border border-gray-200 p-12 text-center max-w-xl mx-auto space-y-4">
          <Clock className="w-16 h-16 text-amber-500 mx-auto" />
          <h2 className="text-xl font-bold text-gray-900">Application Under Verification</h2>
          <p className="text-sm text-gray-600">
            Your application for <strong>{application.businessName}</strong> (License: {application.tradeLicenseNumber}) has
            been received and is currently being verified by PomeShield agronomist administrators.
          </p>
          <div className="p-3 bg-amber-50 text-amber-800 rounded-lg text-xs">
            District: {application.district} • Taluka: {application.taluka}
          </div>
        </div>
      ) : (
        /* Approved Seller Operations Portal */
        <div style={{ display: 'flex', flexDirection: 'column', gap: '1.5rem' }}>
          {/* Navigation Tabs - PomeShield Design System */}
          <div
            style={{
              display: 'flex',
              gap: '0.6rem',
              borderBottom: '1px solid rgba(37, 53, 42, 0.12)',
              paddingBottom: '0.75rem',
              overflowX: 'auto',
              WebkitOverflowScrolling: 'touch',
            }}
          >
            <button
              type="button"
              onClick={() => setActiveTab('dashboard')}
              style={{
                background: activeTab === 'dashboard' ? 'var(--color-forest, #25352A)' : 'var(--color-surface, #F4F1E7)',
                color: activeTab === 'dashboard' ? '#FFFFFF' : 'var(--color-text-muted, #5C6E60)',
                border: activeTab === 'dashboard' ? '1px solid var(--color-forest, #25352A)' : '1px solid rgba(37, 53, 42, 0.15)',
                borderRadius: '10px',
                padding: '0.55rem 1.15rem',
                fontWeight: 600,
                fontSize: '0.85rem',
                display: 'inline-flex',
                alignItems: 'center',
                gap: '0.5rem',
                cursor: 'pointer',
                transition: 'all 0.2s ease',
                whiteSpace: 'nowrap',
              }}
            >
              <BarChart3 size={16} />
              <span>{t('sellerDashboard')}</span>
            </button>

            <button
              type="button"
              onClick={() => setActiveTab('requests')}
              style={{
                background: activeTab === 'requests' ? 'var(--color-forest, #25352A)' : 'var(--color-surface, #F4F1E7)',
                color: activeTab === 'requests' ? '#FFFFFF' : 'var(--color-text-muted, #5C6E60)',
                border: activeTab === 'requests' ? '1px solid var(--color-forest, #25352A)' : '1px solid rgba(37, 53, 42, 0.15)',
                borderRadius: '10px',
                padding: '0.55rem 1.15rem',
                fontWeight: 600,
                fontSize: '0.85rem',
                display: 'inline-flex',
                alignItems: 'center',
                gap: '0.5rem',
                cursor: 'pointer',
                transition: 'all 0.2s ease',
                whiteSpace: 'nowrap',
              }}
            >
              <FileText size={16} />
              <span>Matched Requests ({matchedRequests?.length || 0})</span>
            </button>

            <button
              type="button"
              onClick={() => setActiveTab('quotations')}
              style={{
                background: activeTab === 'quotations' ? 'var(--color-forest, #25352A)' : 'var(--color-surface, #F4F1E7)',
                color: activeTab === 'quotations' ? '#FFFFFF' : 'var(--color-text-muted, #5C6E60)',
                border: activeTab === 'quotations' ? '1px solid var(--color-forest, #25352A)' : '1px solid rgba(37, 53, 42, 0.15)',
                borderRadius: '10px',
                padding: '0.55rem 1.15rem',
                fontWeight: 600,
                fontSize: '0.85rem',
                display: 'inline-flex',
                alignItems: 'center',
                gap: '0.5rem',
                cursor: 'pointer',
                transition: 'all 0.2s ease',
                whiteSpace: 'nowrap',
              }}
            >
              <Send size={16} />
              <span>Active Quotations ({sellerQuotes?.length || 0})</span>
            </button>

            <button
              type="button"
              onClick={() => setActiveTab('inventory')}
              style={{
                background: activeTab === 'inventory' ? 'var(--color-forest, #25352A)' : 'var(--color-surface, #F4F1E7)',
                color: activeTab === 'inventory' ? '#FFFFFF' : 'var(--color-text-muted, #5C6E60)',
                border: activeTab === 'inventory' ? '1px solid var(--color-forest, #25352A)' : '1px solid rgba(37, 53, 42, 0.15)',
                borderRadius: '10px',
                padding: '0.55rem 1.15rem',
                fontWeight: 600,
                fontSize: '0.85rem',
                display: 'inline-flex',
                alignItems: 'center',
                gap: '0.5rem',
                cursor: 'pointer',
                transition: 'all 0.2s ease',
                whiteSpace: 'nowrap',
              }}
            >
              <Package size={16} />
              <span>Store Inventory ({inventory?.length || 0})</span>
            </button>
          </div>

          {/* Tab 0: Seller Real-Time Dashboard */}
          {activeTab === 'dashboard' && (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '1.5rem' }}>
              {/* Metric Cards Grid - 4 Column Responsive Grid using shared StatCard */}
              <div className="dashboard-grid-4">
                <StatCard
                  label={t('totalProducts') || 'Total Products'}
                  value={dashboardData?.totalProducts ?? inventory.length}
                  icon={Package}
                  colorTheme="forest"
                  subtext={`${dashboardData?.activeProducts ?? inventory.filter((i) => i.available).length} active • ${dashboardData?.outOfStockProducts ?? 0} out of stock`}
                />

                <StatCard
                  label="Orders Pipeline"
                  value={dashboardData?.totalOrders ?? 0}
                  icon={ShoppingBag}
                  colorTheme="info"
                  subtext={`${dashboardData?.pendingOrders ?? 0} pending • ${dashboardData?.dispatchedOrders ?? 0} dispatched`}
                />

                <StatCard
                  label="Fulfillments"
                  value={dashboardData?.completedOrders ?? 0}
                  icon={Truck}
                  colorTheme="amber"
                  subtext={`${dashboardData?.completedOrders ?? 0} delivered • ${dashboardData?.cancelledOrders ?? 0} cancelled`}
                />

                <StatCard
                  label={t('totalRevenue') || 'Total Revenue'}
                  value={`₹${(((dashboardData?.totalRevenueInPaise ?? 0) / 100)).toLocaleString('en-IN', { minimumFractionDigits: 2 })}`}
                  icon={TrendingUp}
                  colorTheme="emerald"
                  subtext="Settled offline & online orders"
                />
              </div>

              {/* Recent Orders Overview using shared ContentCard */}
              <ContentCard
                title={t('recentOrders') || 'Recent Orders Pipeline'}
                subtitle="Track fulfillment and dispatch statuses for incoming farmer orders"
                icon={ShoppingBag}
                actions={
                  <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                    <button
                      type="button"
                      onClick={loadPortalData}
                      className="btn btn-sm btn-outline"
                      style={{ padding: '0.35rem 0.75rem', fontSize: '0.8rem', display: 'inline-flex', alignItems: 'center', gap: '0.35rem' }}
                    >
                      <RefreshCw size={13} />
                      <span>Refresh Metrics</span>
                    </button>
                    <a
                      href="/orders"
                      className="btn btn-sm btn-primary"
                      style={{ padding: '0.35rem 0.75rem', fontSize: '0.8rem', display: 'inline-flex', alignItems: 'center', gap: '0.35rem' }}
                    >
                      View All Orders <ChevronRight size={13} />
                    </a>
                  </div>
                }
              >
                {dashboardData?.recentOrders && dashboardData.recentOrders.length > 0 ? (
                  <div style={{ display: 'flex', flexDirection: 'column', gap: '0.75rem' }}>
                    {dashboardData.recentOrders.map((ord) => (
                      <div
                        key={ord.orderId || ord.id}
                        style={{
                          padding: '1rem 1.25rem',
                          borderRadius: '10px',
                          border: '1px solid rgba(37, 53, 42, 0.1)',
                          backgroundColor: '#FAFAF8',
                          display: 'flex',
                          alignItems: 'center',
                          justifyContent: 'space-between',
                          flexWrap: 'wrap',
                          gap: '0.75rem',
                        }}
                      >
                        <div>
                          <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                            <span style={{ fontFamily: 'monospace', fontWeight: 700, color: 'var(--color-text, #25352A)', fontSize: '0.85rem' }}>
                              {ord.orderNumber}
                            </span>
                            <span
                              className={`badge ${
                                ord.fulfillmentStatus === 'DELIVERED'
                                  ? 'badge-success'
                                  : ord.fulfillmentStatus === 'DISPATCHED'
                                  ? 'badge-info'
                                  : ord.fulfillmentStatus === 'CANCELLED'
                                  ? 'badge-danger'
                                  : 'badge-warning'
                              }`}
                              style={{ fontSize: '0.7rem', padding: '0.2rem 0.5rem' }}
                            >
                              {ord.fulfillmentStatus}
                            </span>
                            <span
                              className={`badge ${
                                ord.paymentStatus === 'PAID'
                                  ? 'badge-success'
                                  : ord.paymentStatus === 'FAILED'
                                  ? 'badge-danger'
                                  : 'badge-neutral'
                              }`}
                              style={{ fontSize: '0.7rem', padding: '0.2rem 0.5rem' }}
                            >
                              {ord.paymentStatus}
                            </span>
                          </div>
                          <p style={{ fontSize: '0.75rem', color: 'var(--color-text-muted, #5C6E60)', margin: '0.25rem 0 0 0' }}>
                            {new Date(ord.createdAt).toLocaleString()} • {ord.items?.length || 0} items
                          </p>
                        </div>
                        <div style={{ display: 'flex', alignItems: 'center', gap: '1rem' }}>
                          <span style={{ fontFamily: 'monospace', fontWeight: 700, color: 'var(--color-text, #25352A)', fontSize: '0.95rem' }}>
                            ₹{(ord.totalAmountInPaise / 100).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
                          </span>
                          <a
                            href="/orders"
                            className="btn btn-sm btn-outline"
                            style={{ padding: '0.25rem 0.65rem', fontSize: '0.75rem' }}
                          >
                            Manage
                          </a>
                        </div>
                      </div>
                    ))}
                  </div>
                ) : (
                  <EmptyState
                    icon={ShoppingBag}
                    title="No orders placed yet"
                    description="As farmers accept your quotations, incoming orders will populate here automatically."
                  />
                )}
              </ContentCard>
            </div>
          )}

          {/* Tab 1: Matched Requests */}
          {activeTab === 'requests' && (
            <ContentCard
              title="Treatment Requests Matched to Your District"
              subtitle="Farmers who have broadcast treatment requests for pomegranate diseases in your area"
              icon={FileText}
            >
              {matchedRequests.length === 0 ? (
                <EmptyState
                  icon={FileText}
                  title="No matched requests"
                  description="No active farmer requests matching your service area currently."
                />
              ) : (
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fill, minmax(320px, 1fr))', gap: '1rem' }}>
                  {matchedRequests.map((req) => (
                    <div
                      key={req.treatmentRequestId || req.id}
                      style={{
                        padding: '1.25rem',
                        borderRadius: '12px',
                        border: '1px solid rgba(37, 53, 42, 0.12)',
                        backgroundColor: '#FFFFFF',
                        display: 'flex',
                        flexDirection: 'column',
                        gap: '0.75rem',
                      }}
                    >
                      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                        <span className="badge badge-success" style={{ fontFamily: 'monospace', fontSize: '0.75rem' }}>
                          {req.requestNumber || `REQ-${req.id}`}
                        </span>
                        <span style={{ fontSize: '0.75rem', color: 'var(--color-text-muted, #5C6E60)' }}>
                          Match: {req.matchStatus || 'MATCHED'}
                        </span>
                      </div>

                      <div>
                        <h4 style={{ fontWeight: 600, fontSize: '0.95rem', color: 'var(--color-text, #25352A)', margin: 0 }}>
                          {req.diseaseName || 'Pomegranate Health Request'}
                        </h4>
                        <p style={{ fontSize: '0.8rem', color: 'var(--color-text-muted, #5C6E60)', margin: '0.25rem 0 0 0' }}>
                          Taluka: {req.farmerTaluka || req.taluka || 'Local'} • District: {req.farmerDistrict || req.district}
                        </p>
                        {req.farmerNotes && (
                          <p style={{ fontSize: '0.8rem', color: '#4B5563', fontStyle: 'italic', margin: '0.5rem 0 0 0', backgroundColor: '#F9FAFB', padding: '0.5rem', borderRadius: '6px' }}>
                            "{req.farmerNotes}"
                          </p>
                        )}
                      </div>

                      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', paddingTop: '0.5rem', borderTop: '1px solid rgba(37, 53, 42, 0.08)' }}>
                        <div style={{ display: 'flex', gap: '0.4rem' }}>
                          <button
                            type="button"
                            onClick={() => handleRespondMatch(req.treatmentRequestId || req.id, 'INTERESTED')}
                            className="btn btn-sm btn-outline"
                            style={{ padding: '0.3rem 0.65rem', fontSize: '0.75rem' }}
                          >
                            Interested
                          </button>
                          <button
                            type="button"
                            onClick={() => handleRespondMatch(req.treatmentRequestId || req.id, 'DECLINED')}
                            className="btn btn-sm btn-outline"
                            style={{ padding: '0.3rem 0.65rem', fontSize: '0.75rem' }}
                          >
                            Decline
                          </button>
                        </div>

                        <button
                          type="button"
                          onClick={() => handleOpenQuotation(req)}
                          className="btn btn-sm btn-primary"
                          style={{ padding: '0.3rem 0.75rem', fontSize: '0.75rem', display: 'inline-flex', alignItems: 'center', gap: '0.3rem' }}
                        >
                          Send Quote <ChevronRight size={13} />
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </ContentCard>
          )}

          {/* Tab 2: Active Quotations */}
          {activeTab === 'quotations' && (
            <ContentCard
              title="Your Submitted Quotations"
              subtitle="Track and revise quotations submitted to farmers"
              icon={Send}
            >
              {sellerQuotes.length === 0 ? (
                <EmptyState
                  icon={Send}
                  title="No quotations submitted yet"
                  description="When you prepare and send quotations for matched farmer requests, they will appear here."
                />
              ) : (
                <div style={{ display: 'flex', flexDirection: 'column', gap: '0.75rem' }}>
                  {sellerQuotes.map((q) => (
                    <div
                      key={q.id}
                      style={{
                        padding: '1.25rem',
                        borderRadius: '12px',
                        border: '1px solid rgba(37, 53, 42, 0.12)',
                        backgroundColor: '#FFFFFF',
                        display: 'flex',
                        flexDirection: 'row',
                        alignItems: 'center',
                        justifyContent: 'space-between',
                        flexWrap: 'wrap',
                        gap: '1rem',
                      }}
                    >
                      <div>
                        <div style={{ display: 'flex', alignItems: 'center', gap: '0.6rem' }}>
                          <span style={{ fontFamily: 'monospace', fontWeight: 700, fontSize: '0.9rem', color: 'var(--color-text, #25352A)' }}>
                            {q.quotationNumber}
                          </span>
                          <span
                            className={`badge ${
                              q.status === 'ACCEPTED'
                                ? 'badge-success'
                                : q.status === 'SUBMITTED'
                                ? 'badge-info'
                                : 'badge-neutral'
                            }`}
                            style={{ fontSize: '0.75rem' }}
                          >
                            {q.status}
                          </span>
                        </div>
                        <p style={{ fontSize: '0.75rem', color: 'var(--color-text-muted, #5C6E60)', margin: '0.25rem 0 0 0' }}>
                          Items: {q.activeRevision?.items?.length || 0} • Created: {new Date(q.createdAt).toLocaleDateString()}
                        </p>
                      </div>

                      <div style={{ display: 'flex', alignItems: 'center', gap: '1.25rem' }}>
                        <div style={{ textAlign: 'right' }}>
                          <span style={{ fontSize: '0.75rem', color: 'var(--color-text-muted, #5C6E60)', display: 'block' }}>Total Quoted</span>
                          <span style={{ fontFamily: 'monospace', fontWeight: 700, fontSize: '1.05rem', color: 'var(--color-text, #25352A)' }}>
                            ₹{((q.activeRevision?.totalAmountInPaise || 0) / 100).toFixed(2)}
                          </span>
                        </div>

                        {q.status === 'SUBMITTED' && (
                          <button
                            type="button"
                            onClick={async () => {
                              try {
                                await marketplaceService.withdrawQuotation(q.id);
                                setSuccessMessage('Quotation withdrawn.');
                                loadPortalData();
                              } catch (e: any) {
                                alert(e.message || 'Withdraw failed');
                              }
                            }}
                            className="btn btn-sm btn-outline"
                            style={{ color: '#DC2626', borderColor: 'rgba(220, 38, 38, 0.3)', padding: '0.35rem 0.75rem', fontSize: '0.75rem' }}
                          >
                            Withdraw
                          </button>
                        )}
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </ContentCard>
          )}

          {/* Tab 3: Store Inventory */}
          {activeTab === 'inventory' && (
            <ContentCard
              title="Agri-Chemical & Fertilizer Inventory"
              subtitle="Manage stock quantities, MRPs, and active batches"
              icon={Package}
              actions={
                <button
                  type="button"
                  onClick={() => setShowAddInventoryModal(true)}
                  className="btn btn-sm btn-primary"
                  style={{ display: 'inline-flex', alignItems: 'center', gap: '0.4rem', fontSize: '0.8rem', padding: '0.4rem 0.85rem' }}
                >
                  <Plus size={14} /> Add Inventory Item
                </button>
              }
            >
              <DataTable
                columns={inventoryColumns}
                data={inventory}
                keyExtractor={(item) => item.id}
                emptyTitle="Inventory is empty"
                emptyDescription="Your store inventory is empty. Add products from the catalog to start quoting."
                emptyAction={
                  <button
                    type="button"
                    onClick={() => setShowAddInventoryModal(true)}
                    className="btn btn-sm btn-primary"
                  >
                    <Plus size={14} /> Add First Item
                  </button>
                }
              />
            </ContentCard>
          )}
        </div>
      )}

      {/* Add Inventory Modal */}
      {showAddInventoryModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <div className="bg-white rounded-xl max-w-lg w-full p-6 shadow-xl space-y-4">
            <div className="flex items-center justify-between pb-2 border-b">
              <h3 className="font-bold text-gray-900 text-base">Add Product to Store Inventory</h3>
              <button
                type="button"
                onClick={() => setShowAddInventoryModal(false)}
                className="text-gray-400 hover:text-gray-600"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleAddInventory} className="space-y-4 text-xs">
              <div>
                <label className="block font-medium text-gray-700 mb-1">Select Catalog Product *</label>
                <select
                  required
                  value={newInvProductId}
                  onChange={(e) => setNewInvProductId(Number(e.target.value))}
                  className="w-full px-3 py-2 border rounded bg-white text-xs"
                >
                  {catalogProducts.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.name} ({p.brandName})
                    </option>
                  ))}
                </select>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block font-medium text-gray-700 mb-1">Batch Number *</label>
                  <input
                    type="text"
                    required
                    value={newInvBatch}
                    onChange={(e) => setNewInvBatch(e.target.value)}
                    placeholder="e.g. BT-991"
                    className="w-full px-3 py-2 border rounded text-xs font-mono"
                  />
                </div>
                <div>
                  <label className="block font-medium text-gray-700 mb-1">Stock Quantity *</label>
                  <input
                    type="number"
                    required
                    value={newInvStock}
                    onChange={(e) => setNewInvStock(e.target.value)}
                    className="w-full px-3 py-2 border rounded text-xs"
                  />
                </div>
                <div>
                  <label className="block font-medium text-gray-700 mb-1">Unit of Measure</label>
                  <select
                    value={newInvUom}
                    onChange={(e) => setNewInvUom(e.target.value)}
                    className="w-full px-3 py-2 border rounded bg-white text-xs"
                  >
                    <option value="LITRE">Litre (L)</option>
                    <option value="KG">Kilogram (kg)</option>
                    <option value="GRAM">Gram (g)</option>
                    <option value="PACKET">Packet</option>
                  </select>
                </div>
                <div>
                  <label className="block font-medium text-gray-700 mb-1">Expiry Date</label>
                  <input
                    type="date"
                    value={newInvExpiry}
                    onChange={(e) => setNewInvExpiry(e.target.value)}
                    className="w-full px-3 py-2 border rounded text-xs"
                  />
                </div>
                <div>
                  <label className="block font-medium text-gray-700 mb-1">MRP (₹) *</label>
                  <input
                    type="number"
                    step="0.01"
                    required
                    value={newInvMrp}
                    onChange={(e) => setNewInvMrp(e.target.value)}
                    className="w-full px-3 py-2 border rounded text-xs font-mono"
                  />
                </div>
                <div>
                  <label className="block font-medium text-gray-700 mb-1">Selling Price (₹) *</label>
                  <input
                    type="number"
                    step="0.01"
                    required
                    value={newInvPrice}
                    onChange={(e) => setNewInvPrice(e.target.value)}
                    className="w-full px-3 py-2 border rounded text-xs font-mono"
                  />
                </div>
              </div>

              <div className="flex justify-end gap-2 pt-2 border-t">
                <button
                  type="button"
                  onClick={() => setShowAddInventoryModal(false)}
                  className="px-3 py-1.5 text-gray-600 hover:text-gray-800"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={submittingInventory}
                  className="px-4 py-1.5 bg-emerald-600 text-white rounded font-semibold hover:bg-emerald-700 disabled:opacity-50"
                >
                  {submittingInventory ? 'Saving...' : 'Add to Inventory'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Send Quotation Modal */}
      {showQuotationModal && targetRequest && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <div className="bg-white rounded-xl max-w-2xl w-full p-6 shadow-xl space-y-4 max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between pb-2 border-b">
              <div>
                <h3 className="font-bold text-gray-900 text-base">Prepare & Submit Quotation</h3>
                <p className="text-xs text-gray-500">
                  Target: {targetRequest.requestNumber || `REQ-${targetRequest.id}`} ({targetRequest.diseaseName || 'Treatment'})
                </p>
              </div>
              <button
                type="button"
                onClick={() => setShowQuotationModal(false)}
                className="text-gray-400 hover:text-gray-600"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleSubmitQuotation} className="space-y-4 text-xs">
              <div>
                <label className="block font-medium text-gray-700 mb-1">Quotation Notes / Guidance for Farmer</label>
                <textarea
                  rows={2}
                  value={quotationNotes}
                  onChange={(e) => setQuotationNotes(e.target.value)}
                  placeholder="e.g. Recommended application in morning or evening. Includes delivery to farm gate."
                  className="w-full px-3 py-2 border rounded text-xs focus:ring-1 focus:ring-emerald-500"
                />
              </div>

              {/* Items List */}
              <div className="space-y-3">
                <div className="flex items-center justify-between">
                  <h4 className="font-semibold text-gray-800 text-xs">Items Included in Quotation</h4>
                  <button
                    type="button"
                    onClick={() => {
                      if (inventory.length > 0) {
                        const first = inventory[0];
                        setQuoteItems([
                          ...quoteItems,
                          {
                            sellerInventoryId: first.id,
                            productId: first.productId,
                            quantity: 1,
                            unitPrice: first.sellingPriceInr,
                            hsnCode: '3808',
                            notes: '',
                          },
                        ]);
                      }
                    }}
                    className="text-xs text-emerald-600 font-semibold hover:text-emerald-700"
                  >
                    + Add Item
                  </button>
                </div>

                {quoteItems.map((item, idx) => (
                  <div key={idx} className="p-3 bg-gray-50 border rounded-lg space-y-2">
                    <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
                      <div className="sm:col-span-2">
                        <label className="block text-[11px] text-gray-600 mb-0.5">Inventory Item</label>
                        <select
                          value={item.sellerInventoryId}
                          onChange={(e) => {
                            const selectedInv = inventory.find((i) => i.id === Number(e.target.value));
                            if (selectedInv) {
                              const updated = [...quoteItems];
                              updated[idx].sellerInventoryId = selectedInv.id;
                              updated[idx].productId = selectedInv.productId;
                              updated[idx].unitPrice = selectedInv.sellingPriceInr;
                              setQuoteItems(updated);
                            }
                          }}
                          className="w-full px-2 py-1.5 border rounded bg-white text-xs"
                        >
                          {inventory.map((inv) => (
                            <option key={inv.id} value={inv.id}>
                              {inv.productName} (Stock: {inv.stockQuantity})
                            </option>
                          ))}
                        </select>
                      </div>

                      <div>
                        <label className="block text-[11px] text-gray-600 mb-0.5">HSN Code</label>
                        <input
                          type="text"
                          value={item.hsnCode}
                          onChange={(e) => {
                            const updated = [...quoteItems];
                            updated[idx].hsnCode = e.target.value;
                            setQuoteItems(updated);
                          }}
                          className="w-full px-2 py-1.5 border rounded text-xs font-mono"
                        />
                      </div>
                    </div>

                    <div className="grid grid-cols-3 gap-2 items-end">
                      <div>
                        <label className="block text-[11px] text-gray-600 mb-0.5">Quantity</label>
                        <input
                          type="number"
                          min="1"
                          value={item.quantity}
                          onChange={(e) => {
                            const updated = [...quoteItems];
                            updated[idx].quantity = Math.max(1, parseInt(e.target.value, 10) || 1);
                            setQuoteItems(updated);
                          }}
                          className="w-full px-2 py-1.5 border rounded text-xs"
                        />
                      </div>

                      <div>
                        <label className="block text-[11px] text-gray-600 mb-0.5">Unit Price (₹)</label>
                        <input
                          type="number"
                          step="0.01"
                          value={item.unitPrice}
                          onChange={(e) => {
                            const updated = [...quoteItems];
                            updated[idx].unitPrice = parseFloat(e.target.value) || 0;
                            setQuoteItems(updated);
                          }}
                          className="w-full px-2 py-1.5 border rounded text-xs font-mono"
                        />
                      </div>

                      <div className="flex justify-end pb-1">
                        <button
                          type="button"
                          onClick={() => setQuoteItems(quoteItems.filter((_, i) => i !== idx))}
                          className="text-red-500 hover:text-red-700 text-xs font-medium"
                        >
                          Remove
                        </button>
                      </div>
                    </div>
                  </div>
                ))}
              </div>

              <div className="p-3 bg-emerald-50 rounded text-xs text-emerald-800">
                Note: Exact statutory CGST/SGST/UTGST/IGST amounts will be calculated and persisted automatically by
                the backend tax engine based on the buyer and seller jurisdiction match.
              </div>

              <div className="flex justify-end gap-2 pt-2 border-t">
                <button
                  type="button"
                  onClick={() => setShowQuotationModal(false)}
                  className="px-3 py-1.5 text-gray-600 hover:text-gray-800"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={submittingQuote || quoteItems.length === 0}
                  className="px-4 py-1.5 bg-emerald-600 text-white rounded font-semibold hover:bg-emerald-700 disabled:opacity-50"
                >
                  {submittingQuote ? 'Submitting...' : 'Submit Quotation to Farmer'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </PageContainer>
  );
};

import React, { useState, useEffect } from 'react';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';
import { marketplaceService } from '../services/marketplaceService';
import {
  SellerApplicationData,
  SellerProfileData,
  OrderResponse,
  Product,
  AdminPaymentSummary,
  PaymentAttemptDTO,
} from '../types/marketplace';
import {
  ShieldCheck,
  Store,
  Users,
  FileCheck,
  CheckCircle,
  XCircle,
  AlertTriangle,
  RefreshCw,
  Package,
  Search,
  Filter,
  X,
  FileText,
  Clock,
  Eye,
  Check,
  ShoppingBag,
  CreditCard,
  DollarSign,
  RotateCcw,
} from 'lucide-react';

export const AdminMarketplacePage: React.FC = () => {
  const { user } = useAuth();
  const { t, language } = useLanguage();

  const [activeTab, setActiveTab] = useState<'applications' | 'sellers' | 'products' | 'orders' | 'disputes' | 'payments'>('applications');
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);

  // Data
  const [applications, setApplications] = useState<SellerApplicationData[]>([]);
  const [sellers, setSellers] = useState<SellerProfileData[]>([]);
  const [orders, setOrders] = useState<OrderResponse[]>([]);
  const [adminProducts, setAdminProducts] = useState<Product[]>([]);
  const [paymentSummary, setPaymentSummary] = useState<AdminPaymentSummary | null>(null);
  const [togglingProductId, setTogglingProductId] = useState<number | null>(null);
  const [productSearch, setProductSearch] = useState<string>('');
  const [productStatusFilter, setProductStatusFilter] = useState<'ALL' | 'ACTIVE' | 'INACTIVE'>('ALL');

  // Payment Moderation & Refund state
  const [paymentSearch, setPaymentSearch] = useState<string>('');
  const [paymentStatusFilter, setPaymentStatusFilter] = useState<string>('ALL');
  const [showRefundModal, setShowRefundModal] = useState<boolean>(false);
  const [selectedPaymentForRefund, setSelectedPaymentForRefund] = useState<PaymentAttemptDTO | null>(null);
  const [refundAmountPaise, setRefundAmountPaise] = useState<string>('');
  const [refundReason, setRefundReason] = useState<string>('');
  const [submittingRefund, setSubmittingRefund] = useState<boolean>(false);

  // Review Modal
  const [selectedApp, setSelectedApp] = useState<SellerApplicationData | null>(null);
  const [reviewDecision, setReviewDecision] = useState<'APPROVED' | 'REJECTED'>('APPROVED');
  const [reviewNotes, setReviewNotes] = useState<string>('');
  const [submittingReview, setSubmittingReview] = useState<boolean>(false);

  // Dispute Arbitration Modal
  const [selectedDispute, setSelectedDispute] = useState<{
    disputeId: number;
    orderNumber: string;
    receiptNumber: string;
    amountInPaise: number;
    disputeStatus: string;
  } | null>(null);
  const [disputeResolutionNotes, setDisputeResolutionNotes] = useState<string>('');
  const [submittingDisputeResolution, setSubmittingDisputeResolution] = useState<boolean>(false);

  const loadData = async () => {
    setLoading(true);
    setError(null);
    try {
      const [appsRes, sellersRes, ordersRes, prodsRes, payRes] = await Promise.allSettled([
        marketplaceService.getAdminSellerApplications(),
        marketplaceService.getAdminSellers(),
        marketplaceService.getAdminOrders(),
        marketplaceService.getAdminProducts(),
        marketplaceService.getAdminPaymentSummary(),
      ]);

      if (appsRes.status === 'fulfilled') setApplications(appsRes.value);
      if (sellersRes.status === 'fulfilled') setSellers(sellersRes.value);
      if (ordersRes.status === 'fulfilled') setOrders(ordersRes.value);
      if (prodsRes.status === 'fulfilled') setAdminProducts(prodsRes.value);
      if (payRes.status === 'fulfilled') setPaymentSummary(payRes.value);
    } catch (err: any) {
      setError(err.response?.data?.message || err.message || 'Failed to load administrative data.');
    } finally {
      setLoading(false);
    }
  };

  const handleOpenRefundModal = (pa: PaymentAttemptDTO) => {
    setSelectedPaymentForRefund(pa);
    setRefundAmountPaise(((pa.amountInPaise || 0) / 100).toString());
    setRefundReason('Administrative refund requested');
    setShowRefundModal(true);
  };

  const handleConfirmRefund = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedPaymentForRefund) return;
    setSubmittingRefund(true);
    try {
      const amountPaise = Math.round(parseFloat(refundAmountPaise) * 100);
      await marketplaceService.initiatePaymentRefund({
        paymentAttemptId: selectedPaymentForRefund.id,
        amountInPaise: amountPaise,
        reason: refundReason.trim(),
      });
      setSuccessMessage(`Refund of ₹${refundAmountPaise} processed successfully.`);
      setShowRefundModal(false);
      setSelectedPaymentForRefund(null);
      loadData();
    } catch (err: any) {
      alert(err.response?.data?.message || err.message || 'Failed to issue refund.');
    } finally {
      setSubmittingRefund(false);
    }
  };

  const handleToggleProductStatus = async (productId: number, currentActive: boolean) => {
    setTogglingProductId(productId);
    try {
      const updated = await marketplaceService.toggleProductStatus(productId, !currentActive);
      setAdminProducts((prev) => prev.map((p) => (p.id === productId ? updated : p)));
      setSuccessMessage(`Product '${updated.brandName}' status updated to ${updated.active ? 'ACTIVE' : 'INACTIVE'}.`);
    } catch (err: any) {
      alert(err.response?.data?.message || err.message || 'Failed to update product status.');
    } finally {
      setTogglingProductId(null);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleReviewApp = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedApp) return;
    setSubmittingReview(true);
    try {
      await marketplaceService.reviewSellerApplication(
        selectedApp.id,
        reviewDecision,
        reviewNotes.trim() || undefined
      );
      setSelectedApp(null);
      setReviewNotes('');
      setSuccessMessage(`Application for ${selectedApp.businessName} marked as ${reviewDecision}.`);
      loadData();
    } catch (err: any) {
      alert(err.response?.data?.message || err.message || 'Failed to submit review.');
    } finally {
      setSubmittingReview(false);
    }
  };

  const handleToggleSellerStatus = async (seller: SellerProfileData) => {
    const newActive = !seller.active;
    const confirmPrompt = window.confirm(
      `Are you sure you want to ${newActive ? 'ACTIVATE' : 'SUSPEND'} ${seller.storeName}?`
    );
    if (!confirmPrompt) return;

    try {
      await marketplaceService.updateSellerStatus(
        seller.id,
        newActive,
        newActive ? 'Re-activated by administrator' : 'Suspended for regulatory compliance review'
      );
      setSuccessMessage(`Seller ${seller.storeName} status updated to ${newActive ? 'Active' : 'Suspended'}.`);
      loadData();
    } catch (err: any) {
      alert(err.response?.data?.message || err.message || 'Failed to update seller status.');
    }
  };

  const handleResolveDispute = async (reject: boolean = false) => {
    if (!selectedDispute) return;
    setSubmittingDisputeResolution(true);
    try {
      await marketplaceService.resolveDispute(
        selectedDispute.disputeId,
        disputeResolutionNotes.trim() || 'Arbitrated by platform administrator',
        reject
      );
      setSelectedDispute(null);
      setDisputeResolutionNotes('');
      setSuccessMessage(`Dispute ${reject ? 'rejected' : 'resolved'} successfully.`);
      loadData();
    } catch (err: any) {
      alert(err.response?.data?.message || err.message || 'Failed to arbitrate dispute.');
    } finally {
      setSubmittingDisputeResolution(false);
    }
  };

  // Find disputed receipts from orders
  const disputedReceipts: Array<{
    disputeId: number;
    orderNumber: string;
    receiptNumber: string;
    amountInPaise: number;
    disputeStatus: string;
    referenceNote?: string;
  }> = [];

  orders.forEach((o) => {
    o.settlementReceipts?.forEach((r) => {
      if (r.disputeStatus && r.disputeStatus !== 'NONE') {
        disputedReceipts.push({
          disputeId: r.id || 0,
          orderNumber: o.orderNumber,
          receiptNumber: r.receiptNumber,
          amountInPaise: r.amountInPaise || 0,
          disputeStatus: r.disputeStatus,
          referenceNote: r.referenceNote,
        });
      }
    });
  });

  return (
    <div className="max-w-7xl mx-auto px-4 py-8 space-y-6">
      {/* Header */}
      <div className="bg-white rounded-xl border border-gray-200 p-6 shadow-sm flex flex-col md:flex-row md:items-center md:justify-between gap-4">
        <div>
          <div className="flex items-center gap-3">
            <div className="p-2.5 bg-slate-900 text-white rounded-lg">
              <ShieldCheck className="w-6 h-6 text-emerald-400" />
            </div>
            <div>
              <h1 className="text-2xl font-bold text-gray-900">
                {t('adminMarketplace') || 'Marketplace Governance & Compliance'}
              </h1>
              <p className="text-gray-500 text-sm mt-0.5">
                Audit dealer licenses, regulate statutory GST parameters, oversee orders, and arbitrate settlements.
              </p>
            </div>
          </div>
        </div>

        <button
          type="button"
          onClick={loadData}
          className="flex items-center gap-1.5 px-3 py-2 bg-white text-gray-700 border border-gray-300 rounded-lg text-sm font-medium hover:bg-gray-50 transition"
        >
          <RefreshCw className="w-4 h-4 text-gray-500" /> Refresh Data
        </button>
      </div>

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

      {/* Navigation Tabs */}
      <div className="flex border-b border-gray-200 space-x-6">
        <button
          type="button"
          onClick={() => setActiveTab('applications')}
          className={`pb-3 text-sm font-semibold flex items-center gap-2 border-b-2 transition ${
            activeTab === 'applications'
              ? 'border-emerald-600 text-emerald-600'
              : 'border-transparent text-gray-500 hover:text-gray-700'
          }`}
        >
          <FileCheck className="w-4 h-4" />
          Seller Onboarding Queue ({applications.filter((a) => a.status === 'SUBMITTED').length})
        </button>

        <button
          type="button"
          onClick={() => setActiveTab('sellers')}
          className={`pb-3 text-sm font-semibold flex items-center gap-2 border-b-2 transition ${
            activeTab === 'sellers'
              ? 'border-emerald-600 text-emerald-600'
              : 'border-transparent text-gray-500 hover:text-gray-700'
          }`}
        >
          <Store className="w-4 h-4" />
          Active Dealers ({sellers.length})
        </button>

        <button
          type="button"
          onClick={() => setActiveTab('products')}
          className={`pb-3 text-sm font-semibold flex items-center gap-2 border-b-2 transition ${
            activeTab === 'products'
              ? 'border-emerald-600 text-emerald-600'
              : 'border-transparent text-gray-500 hover:text-gray-700'
          }`}
        >
          <ShoppingBag className="w-4 h-4" />
          {t('productModeration')} ({adminProducts.length})
        </button>

        <button
          type="button"
          onClick={() => setActiveTab('orders')}
          className={`pb-3 text-sm font-semibold flex items-center gap-2 border-b-2 transition ${
            activeTab === 'orders'
              ? 'border-emerald-600 text-emerald-600'
              : 'border-transparent text-gray-500 hover:text-gray-700'
          }`}
        >
          <Package className="w-4 h-4" />
          Platform Orders ({orders.length})
        </button>

        <button
          type="button"
          onClick={() => setActiveTab('disputes')}
          className={`pb-3 text-sm font-semibold flex items-center gap-2 border-b-2 transition ${
            activeTab === 'disputes'
              ? 'border-emerald-600 text-emerald-600'
              : 'border-transparent text-gray-500 hover:text-gray-700'
          }`}
        >
          <AlertTriangle className="w-4 h-4" />
          Payment Disputes ({disputedReceipts.length})
        </button>

        <button
          type="button"
          onClick={() => setActiveTab('payments')}
          className={`pb-3 text-sm font-semibold flex items-center gap-2 border-b-2 transition ${
            activeTab === 'payments'
              ? 'border-emerald-600 text-emerald-600'
              : 'border-transparent text-gray-500 hover:text-gray-700'
          }`}
        >
          <CreditCard className="w-4 h-4" />
          {t('paymentsAndGateway')} ({paymentSummary?.payments?.length || 0})
        </button>
      </div>

      {/* Tab 1: Onboarding Applications Queue */}
      {activeTab === 'applications' && (
        <div className="space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="text-base font-bold text-gray-900">Dealer Verification & Licensing Applications</h3>
            <span className="text-xs text-gray-500">Verify trade license, GSTIN, and retail authorization</span>
          </div>

          {applications.length === 0 ? (
            <div className="p-12 bg-white rounded-xl border border-gray-200 text-center text-gray-500">
              <FileCheck className="w-12 h-12 text-gray-300 mx-auto mb-2" />
              <p>No seller applications found.</p>
            </div>
          ) : (
            <div className="overflow-x-auto border border-gray-200 rounded-xl bg-white shadow-sm">
              <table className="min-w-full divide-y divide-gray-200 text-xs">
                <thead className="bg-gray-50 text-gray-600 font-semibold">
                  <tr>
                    <th className="px-4 py-3 text-left">Business Name</th>
                    <th className="px-4 py-3 text-left">License #</th>
                    <th className="px-4 py-3 text-left">GSTIN</th>
                    <th className="px-4 py-3 text-left">District / Taluka</th>
                    <th className="px-4 py-3 text-left">Status</th>
                    <th className="px-4 py-3 text-left">Applied Date</th>
                    <th className="px-4 py-3 text-right">Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-200">
                  {applications.map((app) => (
                    <tr key={app.id} className="hover:bg-gray-50">
                      <td className="px-4 py-3">
                        <span className="font-semibold text-gray-900 block">{app.businessName}</span>
                        <span className="text-gray-500 text-[11px]">{app.storeAddress}</span>
                      </td>
                      <td className="px-4 py-3 font-mono font-medium text-gray-700">{app.tradeLicenseNumber}</td>
                      <td className="px-4 py-3 font-mono text-gray-600">{app.gstin || 'Unregistered'}</td>
                      <td className="px-4 py-3 text-gray-600">
                        {app.district}, {app.taluka} ({app.pincode})
                      </td>
                      <td className="px-4 py-3">
                        <span
                          className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                            app.status === 'APPROVED'
                              ? 'bg-emerald-100 text-emerald-800'
                              : app.status === 'REJECTED'
                              ? 'bg-red-100 text-red-800'
                              : 'bg-amber-100 text-amber-800'
                          }`}
                        >
                          {app.status}
                        </span>
                      </td>
                      <td className="px-4 py-3 text-gray-500">
                        {new Date(app.createdAt).toLocaleDateString()}
                      </td>
                      <td className="px-4 py-3 text-right">
                        <button
                          type="button"
                          onClick={() => {
                            setSelectedApp(app);
                            setReviewDecision('APPROVED');
                            setReviewNotes('');
                          }}
                          className="px-3 py-1.5 bg-slate-800 text-white hover:bg-slate-900 rounded text-xs font-semibold transition"
                        >
                          Review & Decision
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      {/* Tab 2: Active Dealers */}
      {activeTab === 'sellers' && (
        <div className="space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="text-base font-bold text-gray-900">Registered Agri-Dealers</h3>
            <span className="text-xs text-gray-500">Monitor dealer status and compliance</span>
          </div>

          {sellers.length === 0 ? (
            <div className="p-12 bg-white rounded-xl border border-gray-200 text-center text-gray-500">
              <Store className="w-12 h-12 text-gray-300 mx-auto mb-2" />
              <p>No registered sellers currently.</p>
            </div>
          ) : (
            <div className="overflow-x-auto border border-gray-200 rounded-xl bg-white shadow-sm">
              <table className="min-w-full divide-y divide-gray-200 text-xs">
                <thead className="bg-gray-50 text-gray-600 font-semibold">
                  <tr>
                    <th className="px-4 py-3 text-left">Store Name</th>
                    <th className="px-4 py-3 text-left">District</th>
                    <th className="px-4 py-3 text-left">GSTIN</th>
                    <th className="px-4 py-3 text-left">Delivery Radius</th>
                    <th className="px-4 py-3 text-left">Status</th>
                    <th className="px-4 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-200">
                  {sellers.map((s) => (
                    <tr key={s.id} className="hover:bg-gray-50">
                      <td className="px-4 py-3 font-semibold text-gray-900">{s.storeName}</td>
                      <td className="px-4 py-3 text-gray-600">{s.district}</td>
                      <td className="px-4 py-3 font-mono text-gray-600">{s.gstin || 'None'}</td>
                      <td className="px-4 py-3 text-gray-600">{s.deliveryRadiusKm} km</td>
                      <td className="px-4 py-3">
                        <span
                          className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                            s.active ? 'bg-emerald-100 text-emerald-800' : 'bg-red-100 text-red-800'
                          }`}
                        >
                          {s.active ? 'Active' : 'Suspended'}
                        </span>
                      </td>
                      <td className="px-4 py-3 text-right">
                        <button
                          type="button"
                          onClick={() => handleToggleSellerStatus(s)}
                          className={`px-3 py-1 rounded text-xs font-semibold ${
                            s.active
                              ? 'bg-red-50 text-red-700 hover:bg-red-100'
                              : 'bg-emerald-50 text-emerald-700 hover:bg-emerald-100'
                          }`}
                        >
                          {s.active ? 'Suspend' : 'Activate'}
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      {/* Tab: Product Catalog Moderation */}
      {activeTab === 'products' && (
        <div className="space-y-4">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div>
              <h3 className="text-base font-bold text-gray-900">{t('productModeration')}</h3>
              <span className="text-xs text-gray-500">
                Regulate and moderate inputs available for pomegranate farmers across Maharashtra
              </span>
            </div>

            <div className="flex items-center gap-2">
              <div className="relative">
                <Search className="absolute left-2.5 top-1/2 -translate-y-1/2 text-gray-400 w-3.5 h-3.5" />
                <input
                  type="text"
                  placeholder="Filter products..."
                  value={productSearch}
                  onChange={(e) => setProductSearch(e.target.value)}
                  className="pl-8 pr-3 py-1.5 border border-gray-300 rounded-lg text-xs bg-white focus:ring-1 focus:ring-emerald-500"
                />
              </div>

              <select
                value={productStatusFilter}
                onChange={(e) => setProductStatusFilter(e.target.value as any)}
                className="px-2.5 py-1.5 border border-gray-300 rounded-lg text-xs bg-white text-gray-700"
              >
                <option value="ALL">All Status</option>
                <option value="ACTIVE">Active Only</option>
                <option value="INACTIVE">Inactive Only</option>
              </select>
            </div>
          </div>

          {adminProducts.length === 0 ? (
            <div className="p-12 bg-white rounded-xl border border-gray-200 text-center text-gray-500">
              <ShoppingBag className="w-12 h-12 text-gray-300 mx-auto mb-2" />
              <p>No products registered in the catalog yet.</p>
            </div>
          ) : (
            <div className="overflow-x-auto border border-gray-200 rounded-xl bg-white shadow-sm">
              <table className="min-w-full divide-y divide-gray-200 text-xs">
                <thead className="bg-gray-50 text-gray-600 font-semibold">
                  <tr>
                    <th className="px-4 py-3 text-left">Brand Name</th>
                    <th className="px-4 py-3 text-left">Generic Composition</th>
                    <th className="px-4 py-3 text-left">Category</th>
                    <th className="px-4 py-3 text-left">Pack Size</th>
                    <th className="px-4 py-3 text-left">Toxicity</th>
                    <th className="px-4 py-3 text-left">Status</th>
                    <th className="px-4 py-3 text-right">Moderation Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-200">
                  {adminProducts
                    .filter((p) => {
                      if (productStatusFilter === 'ACTIVE') return p.active;
                      if (productStatusFilter === 'INACTIVE') return !p.active;
                      return true;
                    })
                    .filter((p) => {
                      if (!productSearch.trim()) return true;
                      const q = productSearch.toLowerCase();
                      return (
                        p.brandName.toLowerCase().includes(q) ||
                        p.genericChemicalName.toLowerCase().includes(q) ||
                        p.manufacturer.toLowerCase().includes(q)
                      );
                    })
                    .map((prod) => (
                      <tr key={prod.id} className="hover:bg-gray-50">
                        <td className="px-4 py-3 font-semibold text-gray-900">{prod.brandName}</td>
                        <td className="px-4 py-3 text-gray-600">{prod.genericChemicalName}</td>
                        <td className="px-4 py-3">
                          <span className="px-2 py-0.5 rounded bg-emerald-50 text-emerald-800 border border-emerald-200 text-[10px] font-semibold">
                            {prod.category?.name || 'Input'}
                          </span>
                        </td>
                        <td className="px-4 py-3 text-gray-600">{prod.standardPackSize}</td>
                        <td className="px-4 py-3">
                          <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                            prod.toxicityBand === 'GREEN' ? 'bg-emerald-100 text-emerald-800'
                            : prod.toxicityBand === 'BLUE' ? 'bg-blue-100 text-blue-800'
                            : prod.toxicityBand === 'YELLOW' ? 'bg-amber-100 text-amber-800'
                            : prod.toxicityBand === 'RED' ? 'bg-rose-100 text-rose-800'
                            : 'bg-gray-100 text-gray-700'
                          }`}>
                            {prod.toxicityBand || 'GREEN'}
                          </span>
                        </td>
                        <td className="px-4 py-3">
                          <span
                            className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${
                              prod.active ? 'bg-emerald-100 text-emerald-800' : 'bg-red-100 text-red-800'
                            }`}
                          >
                            {prod.active ? 'Active' : 'Inactive'}
                          </span>
                        </td>
                        <td className="px-4 py-3 text-right">
                          <button
                            type="button"
                            disabled={togglingProductId === prod.id}
                            onClick={() => handleToggleProductStatus(prod.id, prod.active)}
                            className={`px-3 py-1 rounded text-xs font-semibold transition disabled:opacity-50 ${
                              prod.active
                                ? 'bg-red-50 text-red-700 hover:bg-red-100 border border-red-200'
                                : 'bg-emerald-50 text-emerald-700 hover:bg-emerald-100 border border-emerald-200'
                            }`}
                          >
                            {togglingProductId === prod.id
                              ? 'Updating...'
                              : prod.active
                              ? t('deactivateProduct')
                              : t('activateProduct')}
                          </button>
                        </td>
                      </tr>
                    ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      {/* Tab 3: Platform Orders */}
      {activeTab === 'orders' && (
        <div className="space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="text-base font-bold text-gray-900">All Marketplace Orders</h3>
            <span className="text-xs text-gray-500">Track cross-district fulfillment and tax snapshots</span>
          </div>

          <div className="overflow-x-auto border border-gray-200 rounded-xl bg-white shadow-sm">
            <table className="min-w-full divide-y divide-gray-200 text-xs">
              <thead className="bg-gray-50 text-gray-600 font-semibold">
                <tr>
                  <th className="px-4 py-3 text-left">Order #</th>
                  <th className="px-4 py-3 text-left">Buyer</th>
                  <th className="px-4 py-3 text-left">Seller Store</th>
                  <th className="px-4 py-3 text-left">Tax Profile</th>
                  <th className="px-4 py-3 text-right">Total</th>
                  <th className="px-4 py-3 text-left">Status</th>
                  <th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-200">
                {orders.map((o) => (
                  <tr key={o.id} className="hover:bg-gray-50">
                    <td className="px-4 py-3 font-mono font-bold text-gray-900">{o.orderNumber}</td>
                    <td className="px-4 py-3 text-gray-700">{o.buyerFullName}</td>
                    <td className="px-4 py-3 text-gray-700">{o.sellerStoreName}</td>
                    <td className="px-4 py-3">
                      {(o.igstAmountInPaise || 0) > 0 ? (
                        <span className="text-indigo-700 font-medium">Interstate (IGST)</span>
                      ) : (o.utgstAmountInPaise || 0) > 0 ? (
                        <span className="text-teal-700 font-medium">Intra-UT (CGST+UTGST)</span>
                      ) : (
                        <span className="text-blue-700 font-medium">Intra-State (CGST+SGST)</span>
                      )}
                    </td>
                    <td className="px-4 py-3 text-right font-mono font-bold text-gray-900">
                      ₹{(o.totalAmountInPaise / 100).toFixed(2)}
                    </td>
                    <td className="px-4 py-3">
                      <span className="px-2 py-0.5 rounded text-[10px] font-semibold bg-gray-100 text-gray-800">
                        {o.fulfillmentStatus}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-right">
                      <button
                        type="button"
                        onClick={() => marketplaceService.downloadInvoicePdf(o.id || o.orderId, o.orderNumber)}
                        className="text-emerald-600 hover:text-emerald-800 font-semibold text-xs"
                      >
                        PDF Invoice
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Tab 4: Payment Disputes */}
      {activeTab === 'disputes' && (
        <div className="space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="text-base font-bold text-gray-900">Offline Settlement Disputes Arbitration</h3>
            <span className="text-xs text-gray-500">Resolve farmer-reported discrepancies in cash or delivery</span>
          </div>

          {disputedReceipts.length === 0 ? (
            <div className="p-12 bg-white rounded-xl border border-gray-200 text-center text-gray-500">
              <CheckCircle className="w-12 h-12 text-emerald-500 mx-auto mb-2" />
              <p>No active disputes reported. All payment settlements are in good standing.</p>
            </div>
          ) : (
            <div className="space-y-3">
              {disputedReceipts.map((d) => (
                <div
                  key={d.disputeId}
                  className="bg-white p-5 rounded-xl border border-red-200 shadow-sm flex flex-col md:flex-row md:items-center justify-between gap-4"
                >
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-mono font-bold text-gray-900 text-sm">Receipt: {d.receiptNumber}</span>
                      <span className="text-xs text-gray-500 font-mono">(Order: {d.orderNumber})</span>
                      <span className="px-2 py-0.5 bg-red-100 text-red-800 border border-red-300 rounded text-[10px] font-bold">
                        {d.disputeStatus}
                      </span>
                    </div>
                    <p className="text-xs text-gray-600 mt-1">
                      Settlement Amount: ₹{(d.amountInPaise / 100).toFixed(2)}
                    </p>
                    {d.referenceNote && (
                      <p className="text-xs text-gray-500 italic mt-0.5">Note: "{d.referenceNote}"</p>
                    )}
                  </div>

                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => setSelectedDispute(d)}
                      className="px-4 py-2 bg-slate-900 text-white rounded text-xs font-semibold hover:bg-slate-800 transition"
                    >
                      Arbitrate Dispute
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {/* Tab 6: Razorpay Payments & Gateway Moderation */}
      {activeTab === 'payments' && (
        <div className="space-y-6">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div>
              <h3 className="text-base font-bold text-gray-900">{t('paymentsAndGateway')}</h3>
              <p className="text-xs text-gray-500">
                Monitor live transactions, signature verification results, gateway capture states, and administrative refunds.
              </p>
            </div>
            <button
              type="button"
              onClick={loadData}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 border border-gray-300 rounded text-xs font-semibold text-gray-700 hover:bg-gray-50 transition"
            >
              <RefreshCw className="w-3.5 h-3.5" /> Refresh
            </button>
          </div>

          {/* Metric Cards - Strictly max 4 per row */}
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            <div className="p-4 bg-emerald-50 border border-emerald-200 rounded-xl">
              <div className="text-[11px] font-bold text-emerald-800 uppercase tracking-wider">{t('capturedRevenue')}</div>
              <div className="text-xl font-extrabold text-emerald-900 font-mono mt-1">
                ₹{(((paymentSummary?.totalCapturedAmountInPaise ?? 0) / 100)).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
              </div>
              <div className="text-[10px] text-emerald-600 mt-0.5">Verified online orders</div>
            </div>

            <div className="p-4 bg-amber-50 border border-amber-200 rounded-xl">
              <div className="text-[11px] font-bold text-amber-800 uppercase tracking-wider">{t('pendingPayments')}</div>
              <div className="text-xl font-extrabold text-amber-900 font-mono mt-1">
                ₹{(((paymentSummary?.pendingPaymentAmountInPaise ?? 0) / 100)).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
              </div>
              <div className="text-[10px] text-amber-600 mt-0.5">Awaiting capture/checkout</div>
            </div>

            <div className="p-4 bg-blue-50 border border-blue-200 rounded-xl">
              <div className="text-[11px] font-bold text-blue-800 uppercase tracking-wider">Success Count</div>
              <div className="text-xl font-extrabold text-blue-900 font-mono mt-1">
                {paymentSummary?.successfulPaymentCount ?? 0}
              </div>
              <div className="text-[10px] text-blue-600 mt-0.5">Captured payments</div>
            </div>

            <div className="p-4 bg-rose-50 border border-rose-200 rounded-xl">
              <div className="text-[11px] font-bold text-rose-800 uppercase tracking-wider">{t('failedPayments')}</div>
              <div className="text-xl font-extrabold text-rose-900 font-mono mt-1">
                {paymentSummary?.failedPaymentCount ?? 0}
              </div>
              <div className="text-[10px] text-rose-600 mt-0.5">Declined or tampered</div>
            </div>

            <div className="p-4 bg-purple-50 border border-purple-200 rounded-xl">
              <div className="text-[11px] font-bold text-purple-800 uppercase tracking-wider">{t('refundedAmount')}</div>
              <div className="text-xl font-extrabold text-purple-900 font-mono mt-1">
                ₹{(((paymentSummary?.refundedAmountInPaise ?? 0) / 100)).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
              </div>
              <div className="text-[10px] text-purple-600 mt-0.5">Completed refunds</div>
            </div>
          </div>

          {/* Search & Filter Bar */}
          <div className="p-4 bg-white rounded-xl border border-gray-200 shadow-xs flex flex-col sm:flex-row gap-3 items-center justify-between">
            <div className="relative w-full sm:w-80">
              <Search className="w-4 h-4 text-gray-400 absolute left-3 top-2.5" />
              <input
                type="text"
                value={paymentSearch}
                onChange={(e) => setPaymentSearch(e.target.value)}
                placeholder="Search by order #, payment ID, order ID..."
                className="w-full pl-9 pr-3 py-1.5 border border-gray-300 rounded text-xs focus:ring-1 focus:ring-emerald-500"
              />
            </div>

            <div className="flex items-center gap-2 w-full sm:w-auto">
              <Filter className="w-4 h-4 text-gray-400" />
              <select
                value={paymentStatusFilter}
                onChange={(e) => setPaymentStatusFilter(e.target.value)}
                className="px-3 py-1.5 border border-gray-300 rounded text-xs focus:ring-1 focus:ring-emerald-500"
              >
                <option value="ALL">All Capture States</option>
                <option value="CAPTURED">Captured</option>
                <option value="PENDING">Pending</option>
                <option value="FAILED">Failed</option>
              </select>
            </div>
          </div>

          {/* Transactions List */}
          {paymentSummary?.payments && paymentSummary.payments.length > 0 ? (
            <div className="bg-white rounded-xl border border-gray-200 shadow-xs overflow-hidden">
              <div className="overflow-x-auto">
                <table className="w-full text-left text-xs">
                  <thead className="bg-gray-50 border-b border-gray-200 text-gray-500 uppercase text-[10px] tracking-wider">
                    <tr>
                      <th className="p-3">Order Number</th>
                      <th className="p-3">Gateway Order ID</th>
                      <th className="p-3">Gateway Payment ID</th>
                      <th className="p-3">Amount</th>
                      <th className="p-3">Capture Status</th>
                      <th className="p-3">Signature</th>
                      <th className="p-3">Refund Status</th>
                      <th className="p-3">Date</th>
                      <th className="p-3 text-right">Actions</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-gray-200">
                    {paymentSummary.payments
                      .filter((p) => {
                        if (paymentStatusFilter !== 'ALL' && p.gatewayCaptureStatus !== paymentStatusFilter) {
                          return false;
                        }
                        if (paymentSearch.trim()) {
                          const q = paymentSearch.toLowerCase();
                          const matchesOrder = p.orderNumber?.toLowerCase().includes(q);
                          const matchesPayId = p.gatewayPaymentId?.toLowerCase().includes(q);
                          const matchesOrderId = p.gatewayOrderId?.toLowerCase().includes(q);
                          return matchesOrder || matchesPayId || matchesOrderId;
                        }
                        return true;
                      })
                      .map((p) => (
                        <tr key={p.id} className="hover:bg-gray-50 transition">
                          <td className="p-3 font-mono font-bold text-gray-900">{p.orderNumber}</td>
                          <td className="p-3 font-mono text-gray-500">{p.gatewayOrderId}</td>
                          <td className="p-3 font-mono text-emerald-700 font-semibold">
                            {p.gatewayPaymentId || <span className="text-gray-400 italic">None</span>}
                          </td>
                          <td className="p-3 font-bold text-gray-900 font-mono">
                            ₹{(p.amountInPaise / 100).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
                          </td>
                          <td className="p-3">
                            <span className={`px-2 py-0.5 rounded text-[10px] font-bold ${
                              p.gatewayCaptureStatus === 'CAPTURED' ? 'bg-emerald-100 text-emerald-800'
                              : p.gatewayCaptureStatus === 'FAILED' ? 'bg-rose-100 text-rose-800'
                              : 'bg-amber-100 text-amber-800'
                            }`}>
                              {p.gatewayCaptureStatus}
                            </span>
                          </td>
                          <td className="p-3">
                            <span className={`px-2 py-0.5 rounded text-[10px] font-semibold ${
                              p.signatureVerified ? 'bg-emerald-50 text-emerald-700 border border-emerald-200'
                              : 'bg-gray-100 text-gray-500'
                            }`}>
                              {p.signatureVerified ? 'Verified' : 'Pending'}
                            </span>
                          </td>
                          <td className="p-3">
                            <span className={`px-2 py-0.5 rounded text-[10px] font-bold ${
                              p.refundStatus === 'REFUNDED' ? 'bg-purple-100 text-purple-800'
                              : p.refundStatus === 'PARTIALLY_REFUNDED' ? 'bg-indigo-100 text-indigo-800'
                              : 'bg-gray-100 text-gray-500'
                            }`}>
                              {p.refundStatus}
                            </span>
                          </td>
                          <td className="p-3 text-gray-500">{new Date(p.createdAt).toLocaleDateString()}</td>
                          <td className="p-3 text-right">
                            {p.gatewayCaptureStatus === 'CAPTURED' && p.refundStatus !== 'REFUNDED' && (
                              <button
                                type="button"
                                onClick={() => handleOpenRefundModal(p)}
                                className="inline-flex items-center gap-1 px-2.5 py-1 bg-purple-50 text-purple-700 border border-purple-200 rounded text-xs font-semibold hover:bg-purple-100 transition"
                              >
                                <RotateCcw className="w-3 h-3" /> {t('issueRefund')}
                              </button>
                            )}
                          </td>
                        </tr>
                      ))}
                  </tbody>
                </table>
              </div>
            </div>
          ) : (
            <div className="p-12 bg-white rounded-xl border border-gray-200 text-center text-xs text-gray-500">
              <CreditCard className="w-8 h-8 text-gray-300 mx-auto mb-2" />
              No payment transactions recorded yet.
            </div>
          )}
        </div>
      )}

      {/* Review Application Modal */}
      {selectedApp && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <div className="bg-white rounded-xl max-w-lg w-full p-6 shadow-xl space-y-4">
            <div className="flex items-center justify-between pb-2 border-b">
              <h3 className="font-bold text-gray-900 text-base">Review Dealer Onboarding Application</h3>
              <button
                type="button"
                onClick={() => setSelectedApp(null)}
                className="text-gray-400 hover:text-gray-600"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="p-3 bg-gray-50 rounded-lg text-xs space-y-1">
              <p>
                <strong>Business:</strong> {selectedApp.businessName}
              </p>
              <p>
                <strong>License Number:</strong> {selectedApp.tradeLicenseNumber}
              </p>
              <p>
                <strong>GSTIN:</strong> {selectedApp.gstin || 'None (Unregistered)'}
              </p>
              <p>
                <strong>Jurisdiction:</strong> {selectedApp.district}, {selectedApp.taluka} ({selectedApp.pincode})
              </p>
            </div>

            <form onSubmit={handleReviewApp} className="space-y-4 text-xs">
              <div>
                <label className="block font-medium text-gray-700 mb-1">Decision</label>
                <div className="grid grid-cols-2 gap-3">
                  <button
                    type="button"
                    onClick={() => setReviewDecision('APPROVED')}
                    className={`py-2 rounded font-semibold border flex items-center justify-center gap-1.5 transition ${
                      reviewDecision === 'APPROVED'
                        ? 'bg-emerald-600 text-white border-emerald-600 shadow-sm'
                        : 'bg-white text-gray-700 border-gray-300'
                    }`}
                  >
                    <Check className="w-4 h-4" /> Approve Application
                  </button>
                  <button
                    type="button"
                    onClick={() => setReviewDecision('REJECTED')}
                    className={`py-2 rounded font-semibold border flex items-center justify-center gap-1.5 transition ${
                      reviewDecision === 'REJECTED'
                        ? 'bg-red-600 text-white border-red-600 shadow-sm'
                        : 'bg-white text-gray-700 border-gray-300'
                    }`}
                  >
                    <X className="w-4 h-4" /> Reject Application
                  </button>
                </div>
              </div>

              <div>
                <label className="block font-medium text-gray-700 mb-1">Administrative Notes</label>
                <textarea
                  rows={3}
                  value={reviewNotes}
                  onChange={(e) => setReviewNotes(e.target.value)}
                  placeholder="e.g. Verified against state agricultural retailer directory. Valid until 2028."
                  className="w-full px-3 py-2 border rounded text-xs focus:ring-1 focus:ring-slate-500"
                />
              </div>

              <div className="flex justify-end gap-2 pt-2 border-t">
                <button
                  type="button"
                  onClick={() => setSelectedApp(null)}
                  className="px-3 py-1.5 text-gray-600 hover:text-gray-800"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={submittingReview}
                  className="px-4 py-1.5 bg-slate-900 text-white rounded font-semibold hover:bg-slate-800 disabled:opacity-50"
                >
                  {submittingReview ? 'Committing...' : 'Commit Review'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Arbitrate Dispute Modal */}
      {selectedDispute && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <div className="bg-white rounded-xl max-w-lg w-full p-6 shadow-xl space-y-4">
            <div className="flex items-center justify-between pb-2 border-b">
              <h3 className="font-bold text-gray-900 text-base">Arbitrate Settlement Dispute</h3>
              <button
                type="button"
                onClick={() => setSelectedDispute(null)}
                className="text-gray-400 hover:text-gray-600"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="p-3 bg-red-50 border border-red-200 rounded-lg text-xs space-y-1">
              <p>
                <strong>Receipt:</strong> {selectedDispute.receiptNumber} (Order: {selectedDispute.orderNumber})
              </p>
              <p>
                <strong>Disputed Amount:</strong> ₹{(selectedDispute.amountInPaise / 100).toFixed(2)}
              </p>
              <p>
                <strong>Status:</strong> {selectedDispute.disputeStatus}
              </p>
            </div>

            <div className="space-y-4 text-xs">
              <div>
                <label className="block font-medium text-gray-700 mb-1">Arbitration & Resolution Notes</label>
                <textarea
                  rows={3}
                  value={disputeResolutionNotes}
                  onChange={(e) => setDisputeResolutionNotes(e.target.value)}
                  placeholder="e.g. Confirmed driver collected ₹500 extra. Adjustment refunded to buyer."
                  className="w-full px-3 py-2 border rounded text-xs focus:ring-1 focus:ring-slate-500"
                />
              </div>

              <div className="flex justify-end gap-2 pt-2 border-t">
                <button
                  type="button"
                  onClick={() => setSelectedDispute(null)}
                  className="px-3 py-1.5 text-gray-600 hover:text-gray-800"
                >
                  Cancel
                </button>
                <button
                  type="button"
                  onClick={() => handleResolveDispute(true)}
                  disabled={submittingDisputeResolution}
                  className="px-3.5 py-1.5 bg-red-600 text-white rounded font-semibold hover:bg-red-700 disabled:opacity-50"
                >
                  Reject Dispute Claim
                </button>
                <button
                  type="button"
                  onClick={() => handleResolveDispute(false)}
                  disabled={submittingDisputeResolution}
                  className="px-4 py-1.5 bg-emerald-600 text-white rounded font-semibold hover:bg-emerald-700 disabled:opacity-50"
                >
                  {submittingDisputeResolution ? 'Arbitrating...' : 'Resolve Dispute in Favor of Buyer'}
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Admin Payment Refund Modal */}
      {showRefundModal && selectedPaymentForRefund && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <div className="bg-white rounded-xl max-w-md w-full p-6 shadow-xl space-y-4">
            <div className="flex items-center justify-between pb-2 border-b">
              <h3 className="font-bold text-gray-900 text-base flex items-center gap-2">
                <RotateCcw className="w-4 h-4 text-purple-600" />
                {t('issueRefund')}
              </h3>
              <button
                type="button"
                onClick={() => setShowRefundModal(false)}
                className="text-gray-400 hover:text-gray-600"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="p-3 bg-gray-50 rounded-lg text-xs space-y-1">
              <p>
                <strong>Order:</strong> {selectedPaymentForRefund.orderNumber}
              </p>
              <p>
                <strong>Payment ID:</strong> {selectedPaymentForRefund.gatewayPaymentId || 'N/A'}
              </p>
              <p>
                <strong>Captured Amount:</strong> ₹{((selectedPaymentForRefund.amountInPaise || 0) / 100).toFixed(2)}
              </p>
            </div>

            <form onSubmit={handleConfirmRefund} className="space-y-4 text-xs">
              <div>
                <label className="block font-medium text-gray-700 mb-1">{t('refundAmountPaise')}</label>
                <input
                  type="number"
                  step="0.01"
                  required
                  value={refundAmountPaise}
                  onChange={(e) => setRefundAmountPaise(e.target.value)}
                  className="w-full px-3 py-2 border rounded text-xs focus:ring-1 focus:ring-purple-500 font-mono"
                />
              </div>

              <div>
                <label className="block font-medium text-gray-700 mb-1">{t('refundReason')}</label>
                <textarea
                  rows={2}
                  required
                  value={refundReason}
                  onChange={(e) => setRefundReason(e.target.value)}
                  placeholder="e.g. Order cancelled before dispatch, partial crop adjustment..."
                  className="w-full px-3 py-2 border rounded text-xs focus:ring-1 focus:ring-purple-500"
                />
              </div>

              <div className="flex justify-end gap-2 pt-2 border-t">
                <button
                  type="button"
                  onClick={() => setShowRefundModal(false)}
                  className="px-3 py-1.5 text-gray-600 hover:text-gray-800"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={submittingRefund}
                  className="px-4 py-1.5 bg-purple-600 text-white rounded font-semibold hover:bg-purple-700 disabled:opacity-50 transition"
                >
                  {submittingRefund ? 'Processing...' : t('confirmRefund')}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

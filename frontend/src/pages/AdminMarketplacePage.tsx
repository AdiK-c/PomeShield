import React, { useState, useEffect } from 'react';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';
import { marketplaceService } from '../services/marketplaceService';
import {
  SellerApplicationData,
  SellerProfileData,
  OrderResponse,
  Product,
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
} from 'lucide-react';

export const AdminMarketplacePage: React.FC = () => {
  const { user } = useAuth();
  const { t, language } = useLanguage();

  const [activeTab, setActiveTab] = useState<'applications' | 'sellers' | 'products' | 'orders' | 'disputes'>('applications');
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);

  // Data
  const [applications, setApplications] = useState<SellerApplicationData[]>([]);
  const [sellers, setSellers] = useState<SellerProfileData[]>([]);
  const [orders, setOrders] = useState<OrderResponse[]>([]);
  const [adminProducts, setAdminProducts] = useState<Product[]>([]);
  const [togglingProductId, setTogglingProductId] = useState<number | null>(null);
  const [productSearch, setProductSearch] = useState<string>('');
  const [productStatusFilter, setProductStatusFilter] = useState<'ALL' | 'ACTIVE' | 'INACTIVE'>('ALL');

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
      const [appsRes, sellersRes, ordersRes, prodsRes] = await Promise.allSettled([
        marketplaceService.getAdminSellerApplications(),
        marketplaceService.getAdminSellers(),
        marketplaceService.getAdminOrders(),
        marketplaceService.getAdminProducts(),
      ]);

      if (appsRes.status === 'fulfilled') setApplications(appsRes.value);
      if (sellersRes.status === 'fulfilled') setSellers(sellersRes.value);
      if (ordersRes.status === 'fulfilled') setOrders(ordersRes.value);
      if (prodsRes.status === 'fulfilled') setAdminProducts(prodsRes.value);
    } catch (err: any) {
      setError(err.response?.data?.message || err.message || 'Failed to load administrative data.');
    } finally {
      setLoading(false);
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
    </div>
  );
};

import React, { useState, useEffect } from 'react';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';
import { marketplaceService } from '../services/marketplaceService';
import { OrderResponse, OrderFulfillmentStatus, PaymentAttemptDTO } from '../types/marketplace';
import { loadRazorpayCheckoutScript } from '../utils/razorpay';
import {
  Package,
  FileText,
  Truck,
  CheckCircle,
  AlertCircle,
  Clock,
  MapPin,
  Phone,
  Store,
  DollarSign,
  Download,
  AlertTriangle,
  RefreshCw,
  Search,
  Filter,
  X,
  CreditCard,
  ShieldCheck,
} from 'lucide-react';

export const OrderHistoryPage: React.FC = () => {
  const { user } = useAuth();
  const { t, language } = useLanguage();

  const [orders, setOrders] = useState<OrderResponse[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [selectedOrder, setSelectedOrder] = useState<OrderResponse | null>(null);

  // Filters
  const [statusFilter, setStatusFilter] = useState<string>('ALL');
  const [searchQuery, setSearchQuery] = useState<string>('');
  const [viewMode, setViewMode] = useState<'farmer' | 'seller' | 'admin'>(
    user?.role === 'ROLE_ADMIN' ? 'admin' : user?.role === 'ROLE_SELLER' ? 'seller' : 'farmer'
  );

  // Fulfillment update state (for sellers)
  const [updatingFulfillment, setUpdatingFulfillment] = useState<boolean>(false);
  const [newStatus, setNewStatus] = useState<OrderFulfillmentStatus>('CONFIRMED');
  const [trackingNumber, setTrackingNumber] = useState<string>('');
  const [fulfillmentNotes, setFulfillmentNotes] = useState<string>('');

  // Offline settlement state
  const [showSettlementModal, setShowSettlementModal] = useState<boolean>(false);
  const [settlementAmount, setSettlementAmount] = useState<string>('');
  const [settlementType, setSettlementType] = useState<string>('CASH_ON_DELIVERY');
  const [settlementNote, setSettlementNote] = useState<string>('');
  const [submittingSettlement, setSubmittingSettlement] = useState<boolean>(false);

  // Dispute state
  const [showDisputeModal, setShowDisputeModal] = useState<boolean>(false);
  const [disputeReceiptId, setDisputeReceiptId] = useState<number | null>(null);
  const [disputeReason, setDisputeReason] = useState<string>('AMOUNT_MISMATCH');
  const [disputeNotes, setDisputeNotes] = useState<string>('');
  const [disputeClaimedAmount, setDisputeClaimedAmount] = useState<string>('');
  const [submittingDispute, setSubmittingDispute] = useState<boolean>(false);

  // Cancel order state
  const [showCancelModal, setShowCancelModal] = useState<boolean>(false);
  const [cancelReason, setCancelReason] = useState<string>('');
  const [cancellingOrder, setCancellingOrder] = useState<boolean>(false);

  // Phase 5 Razorpay Payment state
  const [payingOrder, setPayingOrder] = useState<boolean>(false);
  const [paymentError, setPaymentError] = useState<string | null>(null);
  const [paymentSuccessData, setPaymentSuccessData] = useState<{
    orderNumber: string;
    paymentId: string;
    amountInPaise: number;
  } | null>(null);

  // Payment history modal state
  const [showPaymentHistoryModal, setShowPaymentHistoryModal] = useState<boolean>(false);
  const [orderPaymentHistory, setOrderPaymentHistory] = useState<PaymentAttemptDTO | null>(null);
  const [loadingPaymentHistory, setLoadingPaymentHistory] = useState<boolean>(false);

  const [actionSuccess, setActionSuccess] = useState<string | null>(null);

  const handlePayOnline = async (order: OrderResponse) => {
    setPayingOrder(true);
    setPaymentError(null);
    try {
      const orderId = order.id || order.orderId;
      const initResp = await marketplaceService.initiatePayment(orderId, 'ONLINE_GATEWAY');

      await loadRazorpayCheckoutScript();

      if (typeof window !== 'undefined' && (window as any).Razorpay) {
        const RazorpayClass = (window as any).Razorpay;
        const options = {
          key: initResp.keyId,
          amount: initResp.amountInPaise,
          currency: initResp.currency || 'INR',
          name: 'PomeShield',
          description: `Order #${initResp.orderNumber}`,
          order_id: initResp.gatewayOrderId,
          prefill: {
            name: user?.fullName || '',
            contact: user?.phoneNumber || '',
          },
          theme: {
            color: '#059669',
          },
          handler: async (resp: any) => {
            try {
              const verifyRes = await marketplaceService.verifyPayment({
                paymentAttemptId: initResp.paymentAttemptId,
                orderId: initResp.orderId,
                razorpayOrderId: resp.razorpay_order_id,
                razorpayPaymentId: resp.razorpay_payment_id,
                razorpaySignature: resp.razorpay_signature,
              });
              if (verifyRes.success) {
                setPaymentSuccessData({
                  orderNumber: verifyRes.orderNumber,
                  paymentId: verifyRes.gatewayPaymentId,
                  amountInPaise: verifyRes.amountInPaise,
                });
                fetchOrders();
              }
            } catch (err: any) {
              setPaymentError(err.response?.data?.message || err.message || 'Payment verification failed');
            } finally {
              setPayingOrder(false);
            }
          },
          modal: {
            ondismiss: () => {
              setPayingOrder(false);
            },
          },
        };
        const rzp = new RazorpayClass(options);
        rzp.open();
      } else {
        setPaymentError('Razorpay Checkout SDK is not available in offline mode.');
        setPayingOrder(false);
      }
    } catch (err: any) {
      setPaymentError(err.response?.data?.message || err.message || 'Failed to initiate online payment.');
      setPayingOrder(false);
    }
  };

  const handleViewPaymentHistory = async (orderId: number) => {
    setLoadingPaymentHistory(true);
    setShowPaymentHistoryModal(true);
    try {
      const attempt = await marketplaceService.getPaymentByOrderId(orderId);
      setOrderPaymentHistory(attempt);
    } catch (e) {
      setOrderPaymentHistory(null);
    } finally {
      setLoadingPaymentHistory(false);
    }
  };

  const handleCancelOrder = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedOrder) return;
    setCancellingOrder(true);
    try {
      const orderId = selectedOrder.id || selectedOrder.orderId;
      const updated = await marketplaceService.cancelOrder(orderId, cancelReason.trim() || undefined);
      setActionSuccess(t('orderCancelledSuccess'));
      setShowCancelModal(false);
      setCancelReason('');
      setSelectedOrder(updated);
      fetchOrders();
    } catch (err: any) {
      alert(err.response?.data?.message || err.message || 'Failed to cancel order.');
    } finally {
      setCancellingOrder(false);
    }
  };

  const canCancel = (order: OrderResponse | null) => {
    if (!order) return false;
    const isFarmer = viewMode === 'farmer';
    if (order.fulfillmentStatus === 'DELIVERED' || order.fulfillmentStatus === 'CANCELLED') return false;
    if (isFarmer) {
      return order.fulfillmentStatus === 'CREATED' || order.fulfillmentStatus === 'CONFIRMED';
    }
    return true;
  };

  const fetchOrders = async () => {
    setLoading(true);
    setError(null);
    try {
      let data: OrderResponse[] = [];
      if (viewMode === 'admin') {
        data = await marketplaceService.getAdminOrders();
      } else if (viewMode === 'seller') {
        data = await marketplaceService.getSellerOrders();
      } else {
        data = await marketplaceService.getFarmerOrders();
      }
      setOrders(data);
      if (selectedOrder) {
        const refreshed = data.find((o) => o.id === selectedOrder.id);
        if (refreshed) setSelectedOrder(refreshed);
      }
    } catch (err: any) {
      setError(err.response?.data?.message || err.message || 'Failed to load orders.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchOrders();
  }, [viewMode]);

  const handleUpdateFulfillment = async () => {
    if (!selectedOrder) return;
    setUpdatingFulfillment(true);
    try {
      const updated = await marketplaceService.updateFulfillmentStatus(
        selectedOrder.id,
        newStatus,
        fulfillmentNotes.trim() || undefined,
        trackingNumber.trim() || undefined
      );
      setSelectedOrder(updated);
      setActionSuccess(`Fulfillment status updated to ${newStatus}.`);
      setFulfillmentNotes('');
      setTrackingNumber('');
      fetchOrders();
    } catch (err: any) {
      alert(err.response?.data?.message || err.message || 'Failed to update fulfillment status.');
    } finally {
      setUpdatingFulfillment(false);
    }
  };

  const handleRecordSettlement = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedOrder) return;
    const amountInr = parseFloat(settlementAmount);
    if (isNaN(amountInr) || amountInr <= 0) {
      alert('Please enter a valid amount.');
      return;
    }
    setSubmittingSettlement(true);
    try {
      await marketplaceService.recordOfflineSettlement({
        orderId: selectedOrder.id,
        amountInPaise: Math.round(amountInr * 100),
        settlementType,
        referenceNote: settlementNote.trim() || undefined,
      });
      setShowSettlementModal(false);
      setSettlementAmount('');
      setSettlementNote('');
      setActionSuccess('Payment settlement recorded successfully.');
      fetchOrders();
    } catch (err: any) {
      alert(err.response?.data?.message || err.message || 'Failed to record settlement.');
    } finally {
      setSubmittingSettlement(false);
    }
  };

  const handleRaiseDispute = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedOrder || !disputeReceiptId) return;
    setSubmittingDispute(true);
    try {
      const claimed = disputeClaimedAmount ? Math.round(parseFloat(disputeClaimedAmount) * 100) : undefined;
      await marketplaceService.raiseDispute({
        receiptId: disputeReceiptId,
        reason: disputeReason,
        farmerNotes: disputeNotes,
        claimedAmountInPaise: claimed,
      });
      setShowDisputeModal(false);
      setDisputeNotes('');
      setDisputeClaimedAmount('');
      setActionSuccess('Dispute submitted successfully. Admin review is pending.');
      fetchOrders();
    } catch (err: any) {
      alert(err.response?.data?.message || err.message || 'Failed to raise dispute.');
    } finally {
      setSubmittingDispute(false);
    }
  };

  const handleDownloadInvoice = async (order: OrderResponse) => {
    try {
      await marketplaceService.downloadInvoicePdf(order.id, order.orderNumber);
    } catch (err: any) {
      alert(err.response?.data?.message || err.message || 'Failed to download tax invoice PDF.');
    }
  };

  const handleDownloadReceipt = async (orderId: number, receiptNumber: string) => {
    try {
      await marketplaceService.downloadReceiptPdf(orderId, receiptNumber);
    } catch (err: any) {
      alert(err.response?.data?.message || err.message || 'Failed to download receipt PDF.');
    }
  };

  const getStatusBadge = (status: OrderFulfillmentStatus) => {
    switch (status) {
      case 'DELIVERED':
        return (
          <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-semibold bg-emerald-100 text-emerald-800 border border-emerald-300">
            <CheckCircle className="w-3.5 h-3.5" /> Delivered
          </span>
        );
      case 'DISPATCHED':
        return (
          <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-semibold bg-amber-100 text-amber-800 border border-amber-300">
            <Truck className="w-3.5 h-3.5" /> Dispatched / Out for Delivery
          </span>
        );
      case 'READY_FOR_PICKUP':
        return (
          <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-semibold bg-indigo-100 text-indigo-800 border border-indigo-300">
            <Store className="w-3.5 h-3.5" /> Ready for Pickup
          </span>
        );
      case 'CONFIRMED':
        return (
          <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-semibold bg-blue-100 text-blue-800 border border-blue-300">
            <Clock className="w-3.5 h-3.5" /> Confirmed / Packing
          </span>
        );
      case 'CANCELLED':
        return (
          <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-semibold bg-red-100 text-red-800 border border-red-300">
            <AlertCircle className="w-3.5 h-3.5" /> Cancelled
          </span>
        );
      case 'CREATED':
      default:
        return (
          <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-xs font-semibold bg-gray-100 text-gray-800 border border-gray-300">
            <Clock className="w-3.5 h-3.5" /> Order Placed
          </span>
        );
    }
  };

  const filteredOrders = orders.filter((order) => {
    const matchesStatus = statusFilter === 'ALL' || order.fulfillmentStatus === statusFilter;
    const matchesQuery =
      searchQuery.trim() === '' ||
      order.orderNumber.toLowerCase().includes(searchQuery.toLowerCase()) ||
      order.sellerStoreName?.toLowerCase().includes(searchQuery.toLowerCase()) ||
      order.buyerFullName?.toLowerCase().includes(searchQuery.toLowerCase());
    return matchesStatus && matchesQuery;
  });

  return (
    <div className="max-w-7xl mx-auto px-4 py-8 space-y-6">
      {/* Header */}
      <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-4">
        <div>
          <h1 className="text-2xl md:text-3xl font-bold text-gray-900 flex items-center gap-3">
            <Package className="w-8 h-8 text-emerald-600" />
            {t('myOrders') || 'Order Management & Invoices'}
          </h1>
          <p className="text-gray-600 text-sm mt-1">
            {language === 'mr'
              ? 'आपल्या ऑर्डर्सची स्थिती तपासा, कर बीजक (Tax Invoice) डाउनलोड करा आणि पावती पहा.'
              : 'Track fulfillment, download statutory GST tax invoices, and manage payment receipts.'}
          </p>
        </div>

        <div className="flex items-center gap-3">
          {user?.role === 'ROLE_ADMIN' && (
            <div className="flex bg-gray-100 p-1 rounded-lg border border-gray-200">
              <button
                type="button"
                onClick={() => setViewMode('admin')}
                className={`px-3 py-1.5 rounded-md text-xs font-medium transition ${
                  viewMode === 'admin' ? 'bg-white text-gray-900 shadow-sm' : 'text-gray-600 hover:text-gray-900'
                }`}
              >
                All Orders (Admin)
              </button>
              <button
                type="button"
                onClick={() => setViewMode('farmer')}
                className={`px-3 py-1.5 rounded-md text-xs font-medium transition ${
                  viewMode === 'farmer' ? 'bg-white text-gray-900 shadow-sm' : 'text-gray-600 hover:text-gray-900'
                }`}
              >
                My Purchases
              </button>
            </div>
          )}

          {user?.role === 'ROLE_SELLER' && (
            <div className="flex bg-gray-100 p-1 rounded-lg border border-gray-200">
              <button
                type="button"
                onClick={() => setViewMode('seller')}
                className={`px-3 py-1.5 rounded-md text-xs font-medium transition ${
                  viewMode === 'seller' ? 'bg-white text-gray-900 shadow-sm' : 'text-gray-600 hover:text-gray-900'
                }`}
              >
                Seller Fulfilment
              </button>
              <button
                type="button"
                onClick={() => setViewMode('farmer')}
                className={`px-3 py-1.5 rounded-md text-xs font-medium transition ${
                  viewMode === 'farmer' ? 'bg-white text-gray-900 shadow-sm' : 'text-gray-600 hover:text-gray-900'
                }`}
              >
                My Purchases
              </button>
            </div>
          )}

          <button
            type="button"
            onClick={fetchOrders}
            className="flex items-center gap-1.5 px-3 py-2 bg-white text-gray-700 border border-gray-300 rounded-lg text-sm font-medium hover:bg-gray-50 transition"
          >
            <RefreshCw className="w-4 h-4 text-gray-500" /> Refresh
          </button>
        </div>
      </div>

      {actionSuccess && (
        <div className="p-4 bg-emerald-50 border border-emerald-300 text-emerald-800 rounded-lg flex items-center justify-between text-sm">
          <div className="flex items-center gap-2">
            <CheckCircle className="w-5 h-5 text-emerald-600" />
            <span>{actionSuccess}</span>
          </div>
          <button type="button" onClick={() => setActionSuccess(null)} className="text-emerald-700 hover:text-emerald-900">
            <X className="w-4 h-4" />
          </button>
        </div>
      )}

      {/* Search & Filters */}
      <div className="flex flex-col sm:flex-row gap-3">
        <div className="relative flex-1">
          <Search className="w-4 h-4 text-gray-400 absolute left-3 top-3" />
          <input
            type="text"
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            placeholder={
              language === 'mr'
                ? 'ऑर्डर क्रमांक किंवा दुकानाच्या नावाने शोधा...'
                : 'Search by order #, seller store, or buyer name...'
            }
            className="w-full pl-9 pr-4 py-2 border border-gray-300 rounded-lg text-sm focus:outline-none focus:ring-2 focus:ring-emerald-500"
          />
        </div>

        <div className="flex items-center gap-2">
          <Filter className="w-4 h-4 text-gray-500" />
          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            className="px-3 py-2 border border-gray-300 rounded-lg text-sm bg-white text-gray-700 focus:outline-none focus:ring-2 focus:ring-emerald-500"
          >
            <option value="ALL">All Statuses</option>
            <option value="CREATED">Order Placed</option>
            <option value="CONFIRMED">Confirmed</option>
            <option value="READY_FOR_PICKUP">Ready for Pickup</option>
            <option value="DISPATCHED">Dispatched</option>
            <option value="DELIVERED">Delivered</option>
            <option value="CANCELLED">Cancelled</option>
          </select>
        </div>
      </div>

      {/* Orders Grid & Detail View */}
      {loading ? (
        <div className="p-12 text-center text-gray-500">
          <RefreshCw className="w-8 h-8 mx-auto animate-spin text-emerald-600 mb-3" />
          <p>Loading orders...</p>
        </div>
      ) : error ? (
        <div className="p-6 bg-red-50 border border-red-200 text-red-700 rounded-xl flex items-center gap-3">
          <AlertCircle className="w-6 h-6 flex-shrink-0" />
          <div>
            <h4 className="font-semibold">Failed to load orders</h4>
            <p className="text-sm">{error}</p>
          </div>
        </div>
      ) : filteredOrders.length === 0 ? (
        <div className="p-12 bg-white rounded-xl border border-gray-200 text-center">
          <Package className="w-12 h-12 text-gray-300 mx-auto mb-3" />
          <h3 className="text-lg font-semibold text-gray-800">No Orders Found</h3>
          <p className="text-gray-500 text-sm mt-1">
            {searchQuery || statusFilter !== 'ALL'
              ? 'Try adjusting your filters or search keywords.'
              : 'You have not placed or received any orders yet.'}
          </p>
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          {/* Order List */}
          <div className="lg:col-span-1 space-y-3">
            {filteredOrders.map((order) => {
              const isSelected = selectedOrder?.id === order.id;
              return (
                <div
                  key={order.id}
                  onClick={() => setSelectedOrder(order)}
                  className={`p-4 rounded-xl border cursor-pointer transition ${
                    isSelected
                      ? 'border-emerald-500 bg-emerald-50/40 shadow-sm ring-1 ring-emerald-400'
                      : 'border-gray-200 bg-white hover:border-gray-300'
                  }`}
                >
                  <div className="flex items-center justify-between">
                    <span className="font-mono text-sm font-bold text-gray-900">{order.orderNumber}</span>
                    {getStatusBadge(order.fulfillmentStatus)}
                  </div>

                  <div className="mt-2 text-xs text-gray-500 space-y-1">
                    <div className="flex items-center justify-between">
                      <span>Seller:</span>
                      <span className="font-medium text-gray-700">{order.sellerStoreName || 'Authorized Agri-Store'}</span>
                    </div>
                    {order.buyerFullName && (
                      <div className="flex items-center justify-between">
                        <span>Buyer:</span>
                        <span className="font-medium text-gray-700">{order.buyerFullName}</span>
                      </div>
                    )}
                    <div className="flex items-center justify-between">
                      <span>Date:</span>
                      <span>{new Date(order.createdAt).toLocaleDateString()}</span>
                    </div>
                  </div>

                  <div className="mt-3 pt-2 border-t border-gray-100 flex items-center justify-between">
                    <span className="text-xs text-gray-500">
                      {order.items?.length || 0} {order.items?.length === 1 ? 'item' : 'items'}
                    </span>
                    <span className="font-bold text-sm text-gray-900">
                      ₹{(order.totalAmountInPaise / 100).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
                    </span>
                  </div>
                </div>
              );
            })}
          </div>

          {/* Order Details Panel */}
          <div className="lg:col-span-2">
            {selectedOrder ? (
              <div className="bg-white rounded-xl border border-gray-200 shadow-sm p-6 space-y-6">
                {/* Header with actions */}
                <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between pb-4 border-b border-gray-200 gap-4">
                  <div>
                    <div className="flex items-center gap-3">
                      <h2 className="text-xl font-bold text-gray-900 font-mono">{selectedOrder.orderNumber}</h2>
                      {getStatusBadge(selectedOrder.fulfillmentStatus)}
                    </div>
                    <p className="text-xs text-gray-500 mt-1">
                      Placed on {new Date(selectedOrder.createdAt).toLocaleString()}
                    </p>
                  </div>

                  <div className="flex flex-wrap items-center gap-2">
                    {(selectedOrder.paymentStatus === 'PENDING' || selectedOrder.paymentStatus === 'FAILED') &&
                      selectedOrder.fulfillmentStatus !== 'CANCELLED' && (
                        <button
                          type="button"
                          disabled={payingOrder}
                          onClick={() => handlePayOnline(selectedOrder)}
                          className="inline-flex items-center gap-1.5 px-3 py-2 bg-emerald-600 text-white rounded-lg text-xs font-semibold hover:bg-emerald-700 shadow-sm transition disabled:opacity-50"
                        >
                          <CreditCard className="w-3.5 h-3.5" />
                          {payingOrder ? t('initiatingPayment') : t('payWithRazorpay')}
                        </button>
                      )}
                    <button
                      type="button"
                      onClick={() => handleViewPaymentHistory(selectedOrder.id || selectedOrder.orderId)}
                      className="inline-flex items-center gap-1.5 px-3 py-2 bg-indigo-50 text-indigo-700 border border-indigo-200 rounded-lg text-xs font-semibold hover:bg-indigo-100 transition"
                    >
                      <ShieldCheck className="w-3.5 h-3.5" />
                      {t('paymentHistory')}
                    </button>
                    {canCancel(selectedOrder) && (
                      <button
                        type="button"
                        onClick={() => setShowCancelModal(true)}
                        className="inline-flex items-center gap-1.5 px-3 py-2 bg-rose-50 text-rose-700 border border-rose-200 rounded-lg text-xs font-semibold hover:bg-rose-100 transition"
                      >
                        <X className="w-3.5 h-3.5" />
                        {t('cancelOrder')}
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={() => handleDownloadInvoice(selectedOrder)}
                      className="inline-flex items-center gap-2 px-3 py-2 bg-gray-100 text-gray-700 rounded-lg text-xs font-semibold hover:bg-gray-200 shadow-xs transition"
                    >
                      <Download className="w-3.5 h-3.5" />
                      Download Tax Invoice (PDF)
                    </button>
                  </div>
                </div>

                {/* Payment Alert if Error */}
                {paymentError && (
                  <div className="p-3 bg-rose-50 border border-rose-200 text-rose-800 rounded-lg text-xs flex items-center justify-between">
                    <div className="flex items-center gap-2">
                      <AlertCircle className="w-4 h-4 text-rose-600 shrink-0" />
                      <span>{paymentError}</span>
                    </div>
                    <button type="button" onClick={() => setPaymentError(null)} className="text-rose-500 hover:text-rose-700">
                      <X className="w-3.5 h-3.5" />
                    </button>
                  </div>
                )}

                {/* Cancellation Reason Alert if Cancelled */}
                {selectedOrder.cancellationReason && (
                  <div className="p-3 bg-rose-50 border border-rose-200 text-rose-800 rounded-lg text-xs flex items-center gap-2">
                    <AlertCircle className="w-4 h-4 text-rose-600 shrink-0" />
                    <div>
                      <span className="font-bold">{t('cancellationReason')}: </span>
                      {selectedOrder.cancellationReason}
                    </div>
                  </div>
                )}

                {/* Seller & Buyer Info Cards */}
                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                  <div className="p-4 bg-gray-50 rounded-lg border border-gray-200">
                    <h4 className="text-xs font-bold text-gray-500 uppercase tracking-wider mb-2 flex items-center gap-1.5">
                      <Store className="w-4 h-4 text-gray-600" /> Seller Information
                    </h4>
                    <p className="font-semibold text-gray-800 text-sm">{selectedOrder.sellerStoreName}</p>
                    {selectedOrder.sellerGstin && (
                      <p className="text-xs text-gray-600 font-mono mt-0.5">GSTIN: {selectedOrder.sellerGstin}</p>
                    )}
                    {selectedOrder.sellerDistrict && (
                      <p className="text-xs text-gray-600 mt-0.5">District: {selectedOrder.sellerDistrict}</p>
                    )}
                  </div>

                  <div className="p-4 bg-gray-50 rounded-lg border border-gray-200">
                    <h4 className="text-xs font-bold text-gray-500 uppercase tracking-wider mb-2 flex items-center gap-1.5">
                      <MapPin className="w-4 h-4 text-gray-600" /> Delivery & Buyer Information
                    </h4>
                    <p className="font-semibold text-gray-800 text-sm">{selectedOrder.buyerFullName}</p>
                    {selectedOrder.contactPhone && (
                      <p className="text-xs text-gray-600 flex items-center gap-1 mt-0.5">
                        <Phone className="w-3 h-3" /> {selectedOrder.contactPhone}
                      </p>
                    )}
                    <p className="text-xs text-gray-600 mt-1">
                      <span className="font-medium text-gray-700">Fulfilment Type: </span>
                      {selectedOrder.deliveryType === 'HOME_DELIVERY' ? 'Doorstep Delivery' : 'Store Pickup'}
                    </p>
                    {selectedOrder.shippingAddress && (
                      <p className="text-xs text-gray-600 mt-0.5">
                        <span className="font-medium text-gray-700">Address: </span>
                        {selectedOrder.shippingAddress}
                      </p>
                    )}
                    {selectedOrder.trackingNumber && (
                      <p className="text-xs font-mono text-emerald-700 mt-1 bg-emerald-50 px-2 py-0.5 rounded border border-emerald-200 inline-block">
                        Tracking #: {selectedOrder.trackingNumber}
                      </p>
                    )}
                  </div>
                </div>

                {/* Items Table */}
                <div>
                  <h4 className="text-xs font-bold text-gray-500 uppercase tracking-wider mb-3">Order Items & Taxes</h4>
                  <div className="overflow-x-auto border border-gray-200 rounded-lg">
                    <table className="min-w-full divide-y divide-gray-200 text-xs">
                      <thead className="bg-gray-50 text-gray-600 font-semibold">
                        <tr>
                          <th className="px-3 py-2 text-left">Item</th>
                          <th className="px-3 py-2 text-left">HSN</th>
                          <th className="px-3 py-2 text-right">Qty</th>
                          <th className="px-3 py-2 text-right">Unit Price</th>
                          <th className="px-3 py-2 text-right">Taxable</th>
                          <th className="px-3 py-2 text-right">Tax Component</th>
                          <th className="px-3 py-2 text-right">Total</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-gray-200 bg-white">
                        {selectedOrder.items?.map((item) => {
                          const hasIgst = (item.igstRate || 0) > 0 || (item.igstAmountInPaise || 0) > 0;
                          const hasUtgst = (item.utgstRate || 0) > 0 || (item.utgstAmountInPaise || 0) > 0;
                          const hasSgst = (item.sgstRate || 0) > 0 || (item.sgstAmountInPaise || 0) > 0;

                          return (
                            <tr key={item.id} className="hover:bg-gray-50">
                              <td className="px-3 py-2.5">
                                <p className="font-semibold text-gray-900">{item.productName}</p>
                                {item.batchNumber && (
                                  <p className="text-[11px] text-gray-500 font-mono">Batch: {item.batchNumber}</p>
                                )}
                              </td>
                              <td className="px-3 py-2.5 font-mono text-gray-600">{item.hsnCode || '3808'}</td>
                              <td className="px-3 py-2.5 text-right font-medium text-gray-900">{item.quantity}</td>
                              <td className="px-3 py-2.5 text-right font-mono text-gray-700">
                                ₹{((item.unitPriceInPaise ?? Math.round(item.unitPrice * 100)) / 100).toFixed(2)}
                              </td>
                              <td className="px-3 py-2.5 text-right font-mono text-gray-700">
                                ₹{((item.taxableAmountInPaise ?? Math.round((item.lineTotal || 0) * 100)) / 100).toFixed(2)}
                              </td>
                              <td className="px-3 py-2.5 text-right">
                                {hasIgst ? (
                                  <span className="text-indigo-700 font-medium">
                                    IGST ({item.igstRate}%) ₹{((item.igstAmountInPaise || 0) / 100).toFixed(2)}
                                  </span>
                                ) : hasUtgst ? (
                                  <div className="space-y-0.5">
                                    <div className="text-gray-700">
                                      CGST ({item.cgstRate}%) ₹{((item.cgstAmountInPaise || 0) / 100).toFixed(2)}
                                    </div>
                                    <div className="text-teal-700 font-medium">
                                      UTGST ({item.utgstRate}%) ₹{((item.utgstAmountInPaise || 0) / 100).toFixed(2)}
                                    </div>
                                  </div>
                                ) : hasSgst ? (
                                  <div className="space-y-0.5">
                                    <div className="text-gray-700">
                                      CGST ({item.cgstRate}%) ₹{((item.cgstAmountInPaise || 0) / 100).toFixed(2)}
                                    </div>
                                    <div className="text-blue-700 font-medium">
                                      SGST ({item.sgstRate}%) ₹{((item.sgstAmountInPaise || 0) / 100).toFixed(2)}
                                    </div>
                                  </div>
                                ) : (
                                  <span className="text-gray-500 font-medium">Zero-Rated (0%)</span>
                                )}
                              </td>
                              <td className="px-3 py-2.5 text-right font-bold text-gray-900 font-mono">
                                ₹{((item.totalAmountInPaise ?? Math.round((item.lineTotal || 0) * 100)) / 100).toFixed(2)}
                              </td>
                            </tr>
                          );
                        })}
                      </tbody>
                    </table>
                  </div>
                </div>

                {/* Statutory Tax Summary Breakdown Box */}
                <div className="bg-slate-50 border border-slate-200 rounded-lg p-4 space-y-2">
                  <h5 className="text-xs font-bold text-slate-700 uppercase tracking-wider mb-2">
                    Persisted Statutory Tax Summary
                  </h5>
                  <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-xs">
                    <div className="p-2.5 bg-white rounded border border-slate-200">
                      <span className="text-gray-500 block">CGST Amount</span>
                      <span className="font-mono font-bold text-gray-900 text-sm">
                        ₹{((selectedOrder.cgstAmountInPaise || 0) / 100).toFixed(2)}
                      </span>
                    </div>

                    <div className="p-2.5 bg-white rounded border border-slate-200">
                      <span className="text-gray-500 block">
                        {(selectedOrder.utgstAmountInPaise || 0) > 0 ? 'UTGST Amount (UT)' : 'SGST Amount (State)'}
                      </span>
                      <span className="font-mono font-bold text-gray-900 text-sm">
                        {(selectedOrder.utgstAmountInPaise || 0) > 0
                          ? `₹${((selectedOrder.utgstAmountInPaise || 0) / 100).toFixed(2)}`
                          : `₹${((selectedOrder.sgstAmountInPaise || 0) / 100).toFixed(2)}`}
                      </span>
                    </div>

                    <div className="p-2.5 bg-white rounded border border-slate-200">
                      <span className="text-gray-500 block">IGST Amount (Interstate)</span>
                      <span className="font-mono font-bold text-gray-900 text-sm">
                        ₹{((selectedOrder.igstAmountInPaise || 0) / 100).toFixed(2)}
                      </span>
                    </div>

                    <div className="p-2.5 bg-emerald-50 rounded border border-emerald-300">
                      <span className="text-emerald-800 font-medium block">Total Payable</span>
                      <span className="font-mono font-bold text-emerald-900 text-base">
                        ₹{(selectedOrder.totalAmountInPaise / 100).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
                      </span>
                    </div>
                  </div>
                </div>

                {/* Offline Payment Receipts & Disputes */}
                <div className="space-y-3">
                  <div className="flex items-center justify-between">
                    <h4 className="text-xs font-bold text-gray-500 uppercase tracking-wider flex items-center gap-1.5">
                      <DollarSign className="w-4 h-4 text-emerald-600" />
                      Payment & Settlement Receipts
                    </h4>
                    {(viewMode === 'seller' || user?.role === 'ROLE_SELLER') && (
                      <button
                        type="button"
                        onClick={() => setShowSettlementModal(true)}
                        className="inline-flex items-center gap-1.5 px-3 py-1 bg-emerald-100 text-emerald-800 rounded text-xs font-semibold hover:bg-emerald-200 transition"
                      >
                        + Record Offline Payment
                      </button>
                    )}
                  </div>

                  {selectedOrder.settlementReceipts && selectedOrder.settlementReceipts.length > 0 ? (
                    <div className="space-y-2">
                      {selectedOrder.settlementReceipts.map((receipt) => (
                        <div
                          key={receipt.id}
                          className="p-3 bg-white border border-gray-200 rounded-lg flex flex-col sm:flex-row sm:items-center justify-between gap-3 text-xs"
                        >
                          <div>
                            <div className="flex items-center gap-2">
                              <span className="font-mono font-bold text-gray-900">{receipt.receiptNumber}</span>
                              <span className="px-2 py-0.5 rounded text-[10px] font-semibold bg-gray-100 text-gray-700">
                                {receipt.settlementType}
                              </span>
                              {receipt.disputeStatus && receipt.disputeStatus !== 'NONE' && (
                                <span className="px-2 py-0.5 rounded text-[10px] font-semibold bg-red-100 text-red-800 border border-red-300">
                                  Dispute: {receipt.disputeStatus}
                                </span>
                              )}
                            </div>
                            <div className="text-gray-500 mt-1 flex items-center gap-3">
                              <span>
                                Amount: ₹{(((receipt.amountInPaise ?? receipt.amountPaidInPaise) || 0) / 100).toFixed(2)}
                              </span>
                              <span>
                                Date: {new Date(receipt.createdAt || receipt.settledAt || Date.now()).toLocaleString()}
                              </span>
                            </div>
                            {receipt.referenceNote && (
                              <p className="text-gray-600 text-[11px] mt-0.5 italic">{receipt.referenceNote}</p>
                            )}
                          </div>

                          <div className="flex items-center gap-2">
                            <button
                              type="button"
                              onClick={() => handleDownloadReceipt(selectedOrder.id || selectedOrder.orderId, receipt.receiptNumber)}
                              className="inline-flex items-center gap-1 px-2.5 py-1.5 bg-gray-100 hover:bg-gray-200 text-gray-800 rounded text-xs font-medium transition"
                            >
                              <Download className="w-3.5 h-3.5" /> PDF Receipt
                            </button>
                            {(!receipt.disputeStatus || receipt.disputeStatus === 'NONE') && (
                              <button
                                type="button"
                                onClick={() => {
                                  setDisputeReceiptId(receipt.id || 0);
                                  setShowDisputeModal(true);
                                }}
                                className="inline-flex items-center gap-1 px-2.5 py-1.5 bg-red-50 hover:bg-red-100 text-red-700 rounded text-xs font-medium border border-red-200 transition"
                              >
                                <AlertTriangle className="w-3.5 h-3.5" /> Report Discrepancy
                              </button>
                            )}
                          </div>
                        </div>
                      ))}
                    </div>
                  ) : (
                    <p className="text-xs text-gray-500 italic">No offline settlement receipts recorded yet.</p>
                  )}
                </div>

                {/* Seller Fulfilment Actions */}
                {(viewMode === 'seller' || user?.role === 'ROLE_SELLER' || user?.role === 'ROLE_ADMIN') && (
                  <div className="p-4 bg-amber-50/60 border border-amber-200 rounded-lg space-y-3">
                    <h4 className="text-xs font-bold text-amber-900 uppercase tracking-wider flex items-center gap-1.5">
                      <Truck className="w-4 h-4 text-amber-700" />
                      Update Fulfilment Lifecycle (Seller / Dispatcher)
                    </h4>

                    <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                      <div>
                        <label className="block text-xs font-medium text-gray-700 mb-1">Target Status</label>
                        <select
                          value={newStatus}
                          onChange={(e) => setNewStatus(e.target.value as OrderFulfillmentStatus)}
                          className="w-full px-2.5 py-1.5 border border-gray-300 rounded text-xs bg-white text-gray-800 focus:outline-none focus:ring-1 focus:ring-amber-500"
                        >
                          <option value="CONFIRMED">CONFIRMED (Order Confirmed)</option>
                          <option value="READY_FOR_PICKUP">READY_FOR_PICKUP (Packed)</option>
                          <option value="DISPATCHED">DISPATCHED (Out for delivery)</option>
                          <option value="DELIVERED">DELIVERED (Handed over)</option>
                          <option value="CANCELLED">CANCELLED</option>
                        </select>
                      </div>

                      <div>
                        <label className="block text-xs font-medium text-gray-700 mb-1">
                          Tracking / Dispatch Ref (Optional)
                        </label>
                        <input
                          type="text"
                          value={trackingNumber}
                          onChange={(e) => setTrackingNumber(e.target.value)}
                          placeholder="e.g. TRK-2026-9921"
                          className="w-full px-2.5 py-1.5 border border-gray-300 rounded text-xs focus:outline-none focus:ring-1 focus:ring-amber-500"
                        />
                      </div>

                      <div>
                        <label className="block text-xs font-medium text-gray-700 mb-1">Notes / Remarks</label>
                        <input
                          type="text"
                          value={fulfillmentNotes}
                          onChange={(e) => setFulfillmentNotes(e.target.value)}
                          placeholder="e.g. Package handed to driver"
                          className="w-full px-2.5 py-1.5 border border-gray-300 rounded text-xs focus:outline-none focus:ring-1 focus:ring-amber-500"
                        />
                      </div>
                    </div>

                    <div className="flex justify-end">
                      <button
                        type="button"
                        disabled={updatingFulfillment}
                        onClick={handleUpdateFulfillment}
                        className="px-4 py-1.5 bg-amber-600 text-white rounded text-xs font-semibold hover:bg-amber-700 disabled:opacity-50 transition"
                      >
                        {updatingFulfillment ? 'Updating...' : 'Commit Status Update'}
                      </button>
                    </div>
                  </div>
                )}
              </div>
            ) : (
              <div className="bg-white rounded-xl border border-gray-200 p-12 text-center text-gray-500">
                <FileText className="w-12 h-12 text-gray-300 mx-auto mb-2" />
                <p>Select an order from the list to view statutory invoice details, tax components, and receipts.</p>
              </div>
            )}
          </div>
        </div>
      )}

      {/* Record Offline Settlement Modal */}
      {showSettlementModal && selectedOrder && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <div className="bg-white rounded-xl max-w-md w-full p-6 shadow-xl space-y-4">
            <div className="flex items-center justify-between pb-2 border-b">
              <h3 className="font-bold text-gray-900 text-base">Record Payment / Settlement</h3>
              <button
                type="button"
                onClick={() => setShowSettlementModal(false)}
                className="text-gray-400 hover:text-gray-600"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleRecordSettlement} className="space-y-4 text-xs">
              <div>
                <label className="block font-medium text-gray-700 mb-1">Settlement Mode</label>
                <select
                  value={settlementType}
                  onChange={(e) => setSettlementType(e.target.value)}
                  className="w-full px-3 py-2 border border-gray-300 rounded text-xs bg-white focus:ring-1 focus:ring-emerald-500"
                >
                  <option value="CASH_ON_DELIVERY">Cash on Delivery (COD)</option>
                  <option value="DIRECT_UPI">Direct UPI / QR Code</option>
                  <option value="STORE_CASH">In-Store Cash</option>
                  <option value="BANK_TRANSFER">Bank NEFT/RTGS</option>
                </select>
              </div>

              <div>
                <label className="block font-medium text-gray-700 mb-1">Amount Collected (₹)</label>
                <input
                  type="number"
                  step="0.01"
                  required
                  value={settlementAmount}
                  onChange={(e) => setSettlementAmount(e.target.value)}
                  placeholder={`Order total: ${(selectedOrder.totalAmountInPaise / 100).toFixed(2)}`}
                  className="w-full px-3 py-2 border border-gray-300 rounded text-xs font-mono focus:ring-1 focus:ring-emerald-500"
                />
              </div>

              <div>
                <label className="block font-medium text-gray-700 mb-1">Reference / Note</label>
                <textarea
                  rows={2}
                  value={settlementNote}
                  onChange={(e) => setSettlementNote(e.target.value)}
                  placeholder="e.g. Cash received by delivery driver Suresh"
                  className="w-full px-3 py-2 border border-gray-300 rounded text-xs focus:ring-1 focus:ring-emerald-500"
                />
              </div>

              <div className="flex justify-end gap-2 pt-2 border-t">
                <button
                  type="button"
                  onClick={() => setShowSettlementModal(false)}
                  className="px-3 py-1.5 text-gray-600 hover:text-gray-800"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={submittingSettlement}
                  className="px-4 py-1.5 bg-emerald-600 text-white rounded font-semibold hover:bg-emerald-700 disabled:opacity-50"
                >
                  {submittingSettlement ? 'Recording...' : 'Generate Receipt'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Raise Dispute Modal */}
      {showDisputeModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4">
          <div className="bg-white rounded-xl max-w-md w-full p-6 shadow-xl space-y-4">
            <div className="flex items-center justify-between pb-2 border-b">
              <h3 className="font-bold text-red-700 text-base flex items-center gap-2">
                <AlertTriangle className="w-5 h-5 text-red-600" /> Report Payment Discrepancy
              </h3>
              <button
                type="button"
                onClick={() => setShowDisputeModal(false)}
                className="text-gray-400 hover:text-gray-600"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleRaiseDispute} className="space-y-4 text-xs">
              <div>
                <label className="block font-medium text-gray-700 mb-1">Dispute Reason</label>
                <select
                  value={disputeReason}
                  onChange={(e) => setDisputeReason(e.target.value)}
                  className="w-full px-3 py-2 border border-gray-300 rounded text-xs bg-white focus:ring-1 focus:ring-red-500"
                >
                  <option value="AMOUNT_MISMATCH">Amount Collected Mismatch</option>
                  <option value="PAYMENT_NOT_RECEIVED">Paid but Not Recorded / Double Charged</option>
                  <option value="DAMAGED_GOODS">Damaged / Expired Goods</option>
                  <option value="SHORT_DELIVERY">Short Quantity Delivered</option>
                  <option value="OTHER">Other Issue</option>
                </select>
              </div>

              <div>
                <label className="block font-medium text-gray-700 mb-1">Claimed Amount in Dispute (₹)</label>
                <input
                  type="number"
                  step="0.01"
                  value={disputeClaimedAmount}
                  onChange={(e) => setDisputeClaimedAmount(e.target.value)}
                  placeholder="Optional claimed discrepancy amount"
                  className="w-full px-3 py-2 border border-gray-300 rounded text-xs font-mono focus:ring-1 focus:ring-red-500"
                />
              </div>

              <div>
                <label className="block font-medium text-gray-700 mb-1">Details & Remarks</label>
                <textarea
                  rows={3}
                  required
                  value={disputeNotes}
                  onChange={(e) => setDisputeNotes(e.target.value)}
                  placeholder="Explain the discrepancy clearly for admin arbitration..."
                  className="w-full px-3 py-2 border border-gray-300 rounded text-xs focus:ring-1 focus:ring-red-500"
                />
              </div>

              <div className="flex justify-end gap-2 pt-2 border-t">
                <button
                  type="button"
                  onClick={() => setShowDisputeModal(false)}
                  className="px-3 py-1.5 text-gray-600 hover:text-gray-800"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={submittingDispute}
                  className="px-4 py-1.5 bg-red-600 text-white rounded font-semibold hover:bg-red-700 disabled:opacity-50"
                >
                  {submittingDispute ? 'Submitting...' : 'Submit Dispute'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Cancel Order Modal */}
      {showCancelModal && selectedOrder && (
        <div className="fixed inset-0 bg-black/50 z-50 flex items-center justify-center p-4">
          <div className="bg-white rounded-xl max-w-md w-full p-6 shadow-xl">
            <div className="flex items-center justify-between pb-3 border-b mb-4">
              <h3 className="font-bold text-gray-900 text-sm flex items-center gap-2">
                <X className="w-4 h-4 text-rose-600" />
                {t('cancelOrder')} ({selectedOrder.orderNumber})
              </h3>
              <button
                type="button"
                onClick={() => setShowCancelModal(false)}
                className="text-gray-400 hover:text-gray-600"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleCancelOrder} className="space-y-4 text-xs">
              <p className="text-gray-600 text-xs">
                {t('cancelOrderConfirm')}
              </p>

              <div>
                <label className="block font-medium text-gray-700 mb-1">
                  {t('cancellationReason')}
                </label>
                <textarea
                  rows={3}
                  required
                  value={cancelReason}
                  onChange={(e) => setCancelReason(e.target.value)}
                  placeholder="State the reason for cancellation (e.g. crop needs changed, duplicate order)..."
                  className="w-full px-3 py-2 border border-gray-300 rounded text-xs focus:ring-1 focus:ring-rose-500"
                />
              </div>

              <div className="flex justify-end gap-2 pt-2 border-t">
                <button
                  type="button"
                  onClick={() => setShowCancelModal(false)}
                  className="px-3 py-1.5 text-gray-600 hover:text-gray-800"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={cancellingOrder}
                  className="px-4 py-1.5 bg-rose-600 text-white rounded font-semibold hover:bg-rose-700 disabled:opacity-50 transition"
                >
                  {cancellingOrder ? 'Cancelling...' : 'Confirm Cancellation'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Payment Success Modal */}
      {paymentSuccessData && (
        <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-md w-full p-6 text-center space-y-4 shadow-xl">
            <div className="w-12 h-12 rounded-full bg-emerald-100 text-emerald-600 mx-auto flex items-center justify-center">
              <CheckCircle className="w-6 h-6" />
            </div>
            <h3 className="text-lg font-bold text-gray-900">{t('paymentSuccessTitle')}</h3>
            <p className="text-xs text-gray-600">{t('paymentSuccessMsg')}</p>
            <div className="bg-gray-50 p-4 rounded-xl text-xs space-y-2 text-left">
              <div className="flex justify-between">
                <span className="text-gray-500">Order:</span>
                <span className="font-mono font-bold text-gray-900">{paymentSuccessData.orderNumber}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-gray-500">{t('gatewayPaymentId')}:</span>
                <span className="font-mono font-semibold text-emerald-700">{paymentSuccessData.paymentId}</span>
              </div>
              <div className="flex justify-between border-t pt-2">
                <span className="text-gray-500">Amount Paid:</span>
                <span className="font-bold text-gray-900">
                  ₹{(paymentSuccessData.amountInPaise / 100).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
                </span>
              </div>
            </div>
            <button
              type="button"
              onClick={() => setPaymentSuccessData(null)}
              className="w-full py-2 bg-emerald-600 text-white rounded-lg text-xs font-semibold hover:bg-emerald-700 transition"
            >
              Continue
            </button>
          </div>
        </div>
      )}

      {/* Payment History Modal */}
      {showPaymentHistoryModal && (
        <div className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-lg w-full p-6 space-y-4 shadow-xl">
            <div className="flex items-center justify-between pb-3 border-b">
              <h3 className="font-bold text-gray-900 text-sm flex items-center gap-2">
                <ShieldCheck className="w-4 h-4 text-emerald-600" />
                {t('paymentHistory')}
              </h3>
              <button
                type="button"
                onClick={() => setShowPaymentHistoryModal(false)}
                className="text-gray-400 hover:text-gray-600"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {loadingPaymentHistory ? (
              <div className="p-8 text-center text-gray-500 text-xs">
                <RefreshCw className="w-6 h-6 mx-auto animate-spin text-emerald-600 mb-2" />
                Loading payment records...
              </div>
            ) : orderPaymentHistory ? (
              <div className="space-y-3 text-xs">
                <div className="p-3 bg-gray-50 rounded-lg space-y-2">
                  <div className="flex justify-between">
                    <span className="text-gray-500">Gateway:</span>
                    <span className="font-semibold">{orderPaymentHistory.gatewayName}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-gray-500">{t('gatewayOrderId')}:</span>
                    <span className="font-mono text-gray-700">{orderPaymentHistory.gatewayOrderId}</span>
                  </div>
                  {orderPaymentHistory.gatewayPaymentId && (
                    <div className="flex justify-between">
                      <span className="text-gray-500">{t('gatewayPaymentId')}:</span>
                      <span className="font-mono text-emerald-700 font-semibold">{orderPaymentHistory.gatewayPaymentId}</span>
                    </div>
                  )}
                  <div className="flex justify-between">
                    <span className="text-gray-500">Capture Status:</span>
                    <span className={`px-2 py-0.5 rounded text-[10px] font-bold ${
                      orderPaymentHistory.gatewayCaptureStatus === 'CAPTURED' ? 'bg-emerald-100 text-emerald-800'
                      : orderPaymentHistory.gatewayCaptureStatus === 'FAILED' ? 'bg-rose-100 text-rose-800'
                      : 'bg-amber-100 text-amber-800'
                    }`}>
                      {orderPaymentHistory.gatewayCaptureStatus}
                    </span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-gray-500">{t('signatureVerified')}:</span>
                    <span className="font-semibold text-emerald-700">
                      {orderPaymentHistory.signatureVerified ? 'Verified' : 'Pending / Not Verified'}
                    </span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-gray-500">Amount:</span>
                    <span className="font-bold text-gray-900">
                      ₹{(orderPaymentHistory.amountInPaise / 100).toLocaleString('en-IN', { minimumFractionDigits: 2 })}
                    </span>
                  </div>
                  <div className="flex justify-between border-t pt-2 text-[11px] text-gray-400">
                    <span>Date:</span>
                    <span>{new Date(orderPaymentHistory.createdAt).toLocaleString()}</span>
                  </div>
                </div>
              </div>
            ) : (
              <div className="p-6 text-center text-gray-500 text-xs">
                No online payment attempts found for this order.
              </div>
            )}

            <div className="flex justify-end pt-2 border-t">
              <button
                type="button"
                onClick={() => setShowPaymentHistoryModal(false)}
                className="px-4 py-1.5 bg-gray-100 hover:bg-gray-200 text-gray-700 rounded text-xs font-semibold"
              >
                Close
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

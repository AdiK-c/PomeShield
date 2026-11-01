import React, { useEffect, useState } from 'react';
import { useLanguage } from '../context/LanguageContext';
import { marketplaceService } from '../services/marketplaceService';
import {
  TreatmentRequest,
  SellerMatch,
  Quotation,
  FarmerConsentGrantPayload,
} from '../types/marketplace';
import {
  FileText,
  Clock,
  ShieldAlert,
  ShieldCheck,
  CheckCircle2,
  ChevronRight,
  AlertCircle,
  Eye,
  Check,
  ArrowRight,
  Lock,
  Unlock,
  Building,
  Tag
} from 'lucide-react';
import { useNavigate } from 'react-router-dom';

export const TreatmentRequestsPage: React.FC = () => {
  const { language } = useLanguage();
  const navigate = useNavigate();

  const [requests, setRequests] = useState<TreatmentRequest[]>([]);
  const [selectedRequest, setSelectedRequest] = useState<TreatmentRequest | null>(null);
  const [matches, setMatches] = useState<SellerMatch[]>([]);
  const [quotations, setQuotations] = useState<Quotation[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [actionSuccess, setActionSuccess] = useState<string | null>(null);

  // Consent modal state
  const [consentTargetSeller, setConsentTargetSeller] = useState<SellerMatch | null>(null);
  const [consentPayload, setConsentPayload] = useState<FarmerConsentGrantPayload>({
    purpose: 'Crop treatment quotation and farm delivery',
    shareProblemDescription: true,
    shareLocation: true,
    sharePhoneNumber: true,
    shareExactAddress: true,
    shareDiagnosisSummary: true,
    validityDays: 14,
  });

  // Quotation comparison modal
  const [viewingQuotation, setViewingQuotation] = useState<Quotation | null>(null);
  const [acceptingQuoteId, setAcceptingQuoteId] = useState<number | null>(null);

  // Checkout modal
  const [checkoutQuotation, setCheckoutQuotation] = useState<Quotation | null>(null);
  const [checkoutShippingAddress, setCheckoutShippingAddress] = useState('Market Yard Delivery Hub, Pandharpur, Solapur');
  const [checkoutPhone, setCheckoutPhone] = useState('+919833000001');
  const [checkoutPaymentMethod, setCheckoutPaymentMethod] = useState('OFFLINE_CASH_ON_DELIVERY');
  const [checkoutLoading, setCheckoutLoading] = useState(false);

  useEffect(() => {
    loadRequests();
  }, []);

  const loadRequests = async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await marketplaceService.getFarmerTreatmentRequests();
      setRequests(data);
      if (data.length > 0) {
        selectRequest(data[0]);
      }
    } catch (err: any) {
      setError(err?.message || 'Failed to load treatment requests');
    } finally {
      setLoading(false);
    }
  };

  const selectRequest = async (req: TreatmentRequest) => {
    setSelectedRequest(req);
    setError(null);
    try {
      const [matchedSellers, quotes] = await Promise.all([
        marketplaceService.getMatchedSellers(req.id),
        marketplaceService.getQuotationsForRequest(req.id),
      ]);
      setMatches(matchedSellers);
      setQuotations(quotes);
    } catch (err: any) {
      setError(err?.message || 'Failed to load matches and quotes for this request');
    }
  };

  const handleGrantConsent = async () => {
    if (!selectedRequest || !consentTargetSeller) return;
    try {
      await marketplaceService.grantConsent(selectedRequest.id, consentPayload);
      setActionSuccess(`Consent granted securely to ${consentTargetSeller.sellerStoreName}`);
      setConsentTargetSeller(null);
      selectRequest(selectedRequest);
      setTimeout(() => setActionSuccess(null), 3000);
    } catch (err: any) {
      setError(err?.message || 'Failed to grant consent');
    }
  };

  const handleRevokeConsent = async () => {
    if (!selectedRequest) return;
    try {
      await marketplaceService.revokeConsent(selectedRequest.id);
      setActionSuccess('Consent revoked. Seller access to your address and phone number has been removed.');
      selectRequest(selectedRequest);
      setTimeout(() => setActionSuccess(null), 3000);
    } catch (err: any) {
      setError(err?.message || 'Failed to revoke consent');
    }
  };

  const handleAcceptQuotation = async (q: Quotation) => {
    setAcceptingQuoteId(q.id);
    setError(null);
    try {
      const accepted = await marketplaceService.acceptRevision(q.id, q.currentRevision.revisionNumber);
      setActionSuccess(`Quotation #${q.quotationNumber} accepted successfully! Stock has been reserved for checkout.`);
      setViewingQuotation(null);
      // Open checkout dialog directly
      setCheckoutQuotation(accepted);
      selectRequest(selectedRequest!);
    } catch (err: any) {
      setError(err?.message || 'Failed to accept quotation');
    } finally {
      setAcceptingQuoteId(null);
    }
  };

  const handleCheckoutSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!checkoutQuotation) return;
    setCheckoutLoading(true);
    setError(null);
    try {
      const order = await marketplaceService.checkoutOrder({
        quotationId: checkoutQuotation.id,
        shippingAddress: checkoutShippingAddress,
        contactPhone: checkoutPhone,
        paymentMethod: checkoutPaymentMethod,
      });
      setActionSuccess(`Order #${order.orderNumber} placed successfully!`);
      setCheckoutQuotation(null);
      setTimeout(() => {
        navigate(`/orders`);
      }, 1500);
    } catch (err: any) {
      setError(err?.message || 'Checkout failed');
    } finally {
      setCheckoutLoading(false);
    }
  };

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      {/* Header */}
      <div className="flex flex-col md:flex-row md:items-center justify-between pb-6 border-b border-slate-200 gap-4">
        <div>
          <h1 className="text-3xl font-extrabold text-slate-900 tracking-tight flex items-center gap-3">
            <FileText className="text-emerald-700" size={32} />
            {language === 'mr' ? 'उपचार विनंत्या आणि कोटेशन्स' : 'Treatment Requests & Seller Bids'}
          </h1>
          <p className="mt-1 text-slate-600 text-sm">
            {language === 'mr'
              ? 'स्थानिक परवानाधारक विक्रेत्यांशी स्पर्धात्मक कोटेशन्स मिळवा, तुलना करा आणि सुरक्षितपणे स्वीकारा.'
              : 'Broadcast crop disease requests to verified local dealers, compare bids, review statutory taxes, and accept quotes.'}
          </p>
        </div>
        <button
          onClick={() => navigate('/marketplace')}
          className="inline-flex items-center gap-2 px-4 py-2.5 rounded-lg bg-emerald-800 hover:bg-emerald-900 text-white font-semibold text-sm shadow-xs transition"
        >
          {language === 'mr' ? '+ नवीन निविष्ठा मागणी' : '+ Broadcast New Request'}
        </button>
      </div>

      {actionSuccess && (
        <div className="my-4 p-4 bg-emerald-50 border border-emerald-200 rounded-xl flex items-center gap-3 text-emerald-800 text-sm">
          <CheckCircle2 size={20} className="shrink-0" />
          <span className="font-semibold">{actionSuccess}</span>
        </div>
      )}

      {error && (
        <div className="my-4 p-4 bg-rose-50 border border-rose-200 rounded-xl flex items-center gap-3 text-rose-700 text-sm">
          <AlertCircle size={20} className="shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {loading ? (
        <div className="py-16 text-center text-slate-400">Loading your treatment requests...</div>
      ) : requests.length === 0 ? (
        <div className="text-center py-16 bg-white rounded-2xl border border-slate-200 p-8 my-6">
          <Clock className="mx-auto text-slate-300 mb-3" size={48} />
          <h3 className="text-lg font-bold text-slate-800">
            {language === 'mr' ? 'कोणत्याही सक्रिय विनंत्या नाहीत' : 'No Active Treatment Requests'}
          </h3>
          <p className="text-slate-500 text-sm mt-1 max-w-md mx-auto">
            {language === 'mr'
              ? 'आपल्या पिकाच्या निदानासाठी औषधे व निविष्ठा मिळवण्यासाठी बाजारपेठेत जाऊन मागणी करा.'
              : 'Browse our catalog or diagnosis advisory to broadcast treatment requirements to local sellers.'}
          </p>
          <button
            onClick={() => navigate('/marketplace')}
            className="mt-4 px-4 py-2 bg-emerald-700 text-white text-xs font-bold rounded-lg hover:bg-emerald-800"
          >
            Go to Marketplace Catalog
          </button>
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 my-6">
          {/* Requests List Column */}
          <div className="lg:col-span-1 space-y-3">
            <h3 className="text-xs font-bold uppercase tracking-wider text-slate-500 px-1">
              {language === 'mr' ? 'तुमच्या विनंत्या' : 'Your Requests'} ({requests.length})
            </h3>
            {requests.map((req) => {
              const isSelected = selectedRequest?.id === req.id;
              return (
                <div
                  key={req.id}
                  onClick={() => selectRequest(req)}
                  className={`p-4 rounded-xl border cursor-pointer transition ${
                    isSelected
                      ? 'bg-emerald-50/70 border-emerald-500 shadow-xs'
                      : 'bg-white border-slate-200 hover:border-slate-300'
                  }`}
                >
                  <div className="flex items-center justify-between mb-1.5">
                    <span className="text-xs font-bold text-slate-900">Request #{req.id}</span>
                    <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-slate-100 text-slate-700 border border-slate-200">
                      {req.status}
                    </span>
                  </div>
                  <p className="text-xs font-medium text-slate-800 line-clamp-1">{req.problemDescription}</p>
                  <div className="mt-2.5 flex items-center justify-between text-[11px] text-slate-500">
                    <span>{req.deliveryDistrict}, {req.deliveryPincode}</span>
                    <span className="font-semibold text-emerald-800">{req.quantityNeeded}</span>
                  </div>
                </div>
              );
            })}
          </div>

          {/* Details & Matches & Quotations Column */}
          <div className="lg:col-span-2 space-y-6">
            {selectedRequest && (
              <>
                {/* Request Overview Card */}
                <div className="bg-white p-5 rounded-2xl border border-slate-200 shadow-xs space-y-4">
                  <div className="flex flex-col sm:flex-row sm:items-center justify-between pb-3 border-b border-slate-100 gap-2">
                    <div>
                      <div className="flex items-center gap-2">
                        <h2 className="text-lg font-extrabold text-slate-900">Request #{selectedRequest.id}</h2>
                        <span className="text-xs font-semibold px-2 py-0.5 rounded bg-amber-50 text-amber-800 border border-amber-200">
                          {selectedRequest.urgencyLevel} Urgency
                        </span>
                      </div>
                      <p className="text-xs text-slate-500 mt-0.5">
                        Target: {selectedRequest.targetDiseaseKey.replace('_', ' ').toUpperCase()} • Crop Stage: {selectedRequest.cropStage} • Area: {selectedRequest.orchardAreaAcres} Acres
                      </p>
                    </div>

                    {/* Privacy & Consent Quick Action */}
                    <div className="flex items-center gap-2">
                      <button
                        onClick={handleRevokeConsent}
                        className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-slate-300 text-slate-600 hover:bg-slate-50 text-xs font-medium transition"
                        title="Revoke farmer contact and location disclosure from all sellers"
                      >
                        <Lock size={14} />
                        {language === 'mr' ? 'माहिती गुप्त ठेवा' : 'Revoke Consent'}
                      </button>
                    </div>
                  </div>

                  <div className="text-xs text-slate-700 bg-slate-50 p-3 rounded-xl border border-slate-100">
                    <span className="font-semibold text-slate-900">Requirement Note: </span>
                    {selectedRequest.problemDescription}
                  </div>

                  {/* Matched Sellers Card */}
                  <div>
                    <h4 className="text-xs font-bold uppercase tracking-wider text-slate-500 mb-2 flex items-center justify-between">
                      <span>Matched Local Licensed Dealers ({matches.length})</span>
                      <span className="text-[10px] text-emerald-700 font-medium">Verified by State Govt Agricultural Registry</span>
                    </h4>

                    {matches.length === 0 ? (
                      <div className="p-4 bg-slate-50 rounded-xl text-center text-xs text-slate-400">
                        Searching for certified dealers in {selectedRequest.deliveryDistrict} ({selectedRequest.deliveryPincode})...
                      </div>
                    ) : (
                      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                        {matches.map((m) => (
                          <div key={m.id} className="p-3 bg-white rounded-xl border border-slate-200 shadow-xs flex flex-col justify-between">
                            <div>
                              <div className="flex items-start justify-between">
                                <h5 className="font-bold text-slate-900 text-xs flex items-center gap-1.5">
                                  <Building size={14} className="text-emerald-700" />
                                  {m.sellerStoreName}
                                </h5>
                                <span className={`text-[10px] font-semibold px-2 py-0.5 rounded-full ${
                                  m.matchStatus === 'INTERESTED' ? 'bg-emerald-100 text-emerald-800' : 'bg-slate-100 text-slate-600'
                                }`}>
                                  {m.matchStatus}
                                </span>
                              </div>
                              <p className="text-[11px] text-slate-500 mt-1">
                                {m.sellerTaluka}, {m.sellerDistrict} • GST State {m.sellerGstStateCode}
                              </p>
                            </div>

                            <div className="mt-3 pt-2 border-t border-slate-100 flex items-center justify-between">
                              <span className="text-[10px] flex items-center gap-1 font-medium text-slate-600">
                                {m.consentGranted ? (
                                  <span className="text-emerald-700 flex items-center gap-1"><Unlock size={12} /> Consented</span>
                                ) : (
                                  <span className="text-slate-400 flex items-center gap-1"><Lock size={12} /> Confidential</span>
                                )}
                              </span>
                              {!m.consentGranted && (
                                <button
                                  onClick={() => setConsentTargetSeller(m)}
                                  className="text-[11px] font-bold text-emerald-800 hover:text-emerald-900 underline"
                                >
                                  Grant Contact Consent
                                </button>
                              )}
                            </div>
                          </div>
                        ))}
                      </div>
                    )}
                  </div>
                </div>

                {/* Received Quotations & Statutory Tax Breakdown Section */}
                <div className="bg-white p-5 rounded-2xl border border-slate-200 shadow-xs space-y-4">
                  <h3 className="text-sm font-bold text-slate-900 flex items-center justify-between">
                    <span className="flex items-center gap-2">
                      <Tag className="text-emerald-700" size={18} />
                      {language === 'mr' ? 'प्राप्त कोटेशन्स आणि दर' : 'Competitive Dealer Quotations'} ({quotations.length})
                    </span>
                    <span className="text-xs text-slate-400 font-normal">
                      Includes Statutory CGST, SGST, UTGST or IGST
                    </span>
                  </h3>

                  {quotations.length === 0 ? (
                    <div className="text-center py-8 bg-slate-50 rounded-xl text-xs text-slate-500">
                      No quotation submitted yet. Dealers in your district have been notified to bid.
                    </div>
                  ) : (
                    <div className="space-y-3">
                      {quotations.map((q) => {
                        const rev = q.currentRevision;
                        const isAccepted = q.status === 'ACCEPTED';
                        return (
                          <div
                            key={q.id}
                            className={`p-4 rounded-xl border transition ${
                              isAccepted ? 'bg-emerald-50/60 border-emerald-400' : 'bg-white border-slate-200'
                            }`}
                          >
                            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 pb-2 border-b border-slate-100">
                              <div>
                                <span className="font-bold text-slate-900 text-sm">{q.sellerStoreName}</span>
                                <span className="text-xs text-slate-500 ml-2">Quote #{q.quotationNumber} (Rev {rev.revisionNumber})</span>
                              </div>
                              <span className={`text-[10px] font-bold px-2.5 py-0.5 rounded-full ${
                                isAccepted ? 'bg-emerald-600 text-white' : 'bg-amber-100 text-amber-800'
                              }`}>
                                {q.status}
                              </span>
                            </div>

                            {/* Line item summary */}
                            <div className="mt-3 space-y-1.5">
                              {rev.items.map((it) => (
                                <div key={it.id} className="flex justify-between items-center text-xs">
                                  <span className="text-slate-800 font-medium">
                                    {it.quantity}x {it.productName} <span className="text-slate-400">(HSN {it.hsnCode})</span>
                                  </span>
                                  <div className="text-right">
                                    <span className="font-semibold text-slate-900">₹{it.lineTotal.toFixed(2)}</span>
                                    <span className="block text-[10px] text-emerald-800 font-medium">
                                      {it.taxComponentLabel} ({it.taxRate}%)
                                    </span>
                                  </div>
                                </div>
                              ))}
                            </div>

                            {/* Tax and Total Bar */}
                            <div className="mt-4 pt-3 border-t border-slate-100 flex flex-col sm:flex-row justify-between items-start sm:items-center gap-3">
                              <div className="text-xs text-slate-600">
                                <span>Subtotal: ₹{rev.subtotal.toFixed(2)}</span>
                                <span className="mx-2">•</span>
                                <span>Tax: ₹{rev.taxTotal.toFixed(2)}</span>
                                <span className="mx-2">•</span>
                                <span className="font-extrabold text-slate-900 text-sm">Grand Total: ₹{rev.grandTotal.toFixed(2)}</span>
                              </div>

                              <div className="flex gap-2 w-full sm:w-auto">
                                <button
                                  onClick={() => setViewingQuotation(q)}
                                  className="flex-1 sm:flex-initial inline-flex items-center justify-center gap-1.5 px-3 py-1.5 rounded-lg border border-slate-300 text-slate-700 hover:bg-slate-50 text-xs font-semibold"
                                >
                                  <Eye size={14} /> Full Breakdown
                                </button>
                                {q.status === 'SUBMITTED' && (
                                  <button
                                    onClick={() => handleAcceptQuotation(q)}
                                    disabled={acceptingQuoteId === q.id}
                                    className="flex-1 sm:flex-initial inline-flex items-center justify-center gap-1.5 px-4 py-1.5 rounded-lg bg-emerald-800 hover:bg-emerald-900 text-white text-xs font-bold shadow-xs transition"
                                  >
                                    <Check size={14} />
                                    {acceptingQuoteId === q.id ? 'Accepting...' : 'Accept & Proceed'}
                                  </button>
                                )}
                                {isAccepted && (
                                  <button
                                    onClick={() => setCheckoutQuotation(q)}
                                    className="flex-1 sm:flex-initial inline-flex items-center justify-center gap-1.5 px-4 py-1.5 rounded-lg bg-emerald-700 hover:bg-emerald-800 text-white text-xs font-bold shadow-xs transition"
                                  >
                                    <ArrowRight size={14} /> Proceed to Order
                                  </button>
                                )}
                              </div>
                            </div>
                          </div>
                        );
                      })}
                    </div>
                  )}
                </div>
              </>
            )}
          </div>
        </div>
      )}

      {/* Grant Consent Modal */}
      {consentTargetSeller && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 backdrop-blur-xs p-4">
          <div className="bg-white rounded-2xl shadow-xl max-w-md w-full p-6">
            <h3 className="text-base font-bold text-slate-900 flex items-center gap-2">
              <ShieldCheck className="text-emerald-700" size={20} />
              Consent Privacy Controls
            </h3>
            <p className="text-xs text-slate-500 mt-1">
              Grant permissions to {consentTargetSeller.sellerStoreName} to view your farm details to formulate delivery quotes.
            </p>

            <div className="mt-4 space-y-2 text-xs">
              <label className="flex items-center gap-2 cursor-pointer">
                <input
                  type="checkbox"
                  checked={consentPayload.sharePhoneNumber}
                  onChange={(e) => setConsentPayload({ ...consentPayload, sharePhoneNumber: e.target.checked })}
                  className="rounded text-emerald-700"
                />
                <span>Share Contact Phone Number</span>
              </label>
              <label className="flex items-center gap-2 cursor-pointer">
                <input
                  type="checkbox"
                  checked={consentPayload.shareLocation}
                  onChange={(e) => setConsentPayload({ ...consentPayload, shareLocation: e.target.checked })}
                  className="rounded text-emerald-700"
                />
                <span>Share Orchard Location / Taluka</span>
              </label>
              <label className="flex items-center gap-2 cursor-pointer">
                <input
                  type="checkbox"
                  checked={consentPayload.shareExactAddress}
                  onChange={(e) => setConsentPayload({ ...consentPayload, shareExactAddress: e.target.checked })}
                  className="rounded text-emerald-700"
                />
                <span>Share Exact Delivery Address for Fulfillment</span>
              </label>
              <label className="flex items-center gap-2 cursor-pointer">
                <input
                  type="checkbox"
                  checked={consentPayload.shareDiagnosisSummary}
                  onChange={(e) => setConsentPayload({ ...consentPayload, shareDiagnosisSummary: e.target.checked })}
                  className="rounded text-emerald-700"
                />
                <span>Share Disease Diagnosis Evaluation</span>
              </label>
            </div>

            <div className="mt-6 flex justify-end gap-3 pt-3 border-t border-slate-100">
              <button
                onClick={() => setConsentTargetSeller(null)}
                className="px-3 py-1.5 text-xs text-slate-600 hover:bg-slate-100 rounded-lg"
              >
                Cancel
              </button>
              <button
                onClick={handleGrantConsent}
                className="px-4 py-1.5 text-xs font-bold bg-emerald-800 text-white rounded-lg hover:bg-emerald-900"
              >
                Confirm & Disclose
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Quotation Full Breakdown Modal */}
      {viewingQuotation && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 backdrop-blur-xs p-4">
          <div className="bg-white rounded-2xl shadow-xl max-w-2xl w-full p-6 max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between pb-4 border-b border-slate-100">
              <div>
                <h3 className="text-base font-bold text-slate-900">
                  Quotation #{viewingQuotation.quotationNumber} Details
                </h3>
                <p className="text-xs text-slate-500">Seller: {viewingQuotation.sellerStoreName}</p>
              </div>
              <button onClick={() => setViewingQuotation(null)} className="text-slate-400 hover:text-slate-600">
                ✕
              </button>
            </div>

            <div className="my-4 overflow-x-auto">
              <table className="w-full text-xs text-left">
                <thead className="bg-slate-50 text-slate-600 font-semibold border-b border-slate-200">
                  <tr>
                    <th className="p-2">Product</th>
                    <th className="p-2">HSN</th>
                    <th className="p-2 text-center">Qty</th>
                    <th className="p-2 text-right">Unit Price</th>
                    <th className="p-2 text-right">Tax Component</th>
                    <th className="p-2 text-right">Line Total</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {viewingQuotation.currentRevision.items.map((it) => (
                    <tr key={it.id}>
                      <td className="p-2 font-medium text-slate-900">{it.productName}</td>
                      <td className="p-2 text-slate-500">{it.hsnCode}</td>
                      <td className="p-2 text-center font-bold">{it.quantity}</td>
                      <td className="p-2 text-right">₹{it.unitPrice.toFixed(2)}</td>
                      <td className="p-2 text-right">
                        <span className="font-semibold text-emerald-800">{it.taxComponentLabel}</span>
                        <span className="block text-[10px] text-slate-500">₹{it.taxAmount.toFixed(2)} ({it.taxRate}%)</span>
                      </td>
                      <td className="p-2 text-right font-bold text-slate-900">₹{it.lineTotal.toFixed(2)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="bg-slate-50 p-4 rounded-xl border border-slate-200 space-y-1 text-xs">
              <div className="flex justify-between text-slate-600">
                <span>Taxable Subtotal:</span>
                <span>₹{viewingQuotation.currentRevision.subtotal.toFixed(2)}</span>
              </div>
              <div className="flex justify-between text-slate-600">
                <span>Statutory GST / UTGST Tax:</span>
                <span>₹{viewingQuotation.currentRevision.taxTotal.toFixed(2)}</span>
              </div>
              <div className="flex justify-between font-extrabold text-slate-900 text-sm pt-2 border-t border-slate-200">
                <span>Grand Total:</span>
                <span>₹{viewingQuotation.currentRevision.grandTotal.toFixed(2)}</span>
              </div>
            </div>

            <div className="mt-5 flex justify-end gap-3">
              <button
                onClick={() => setViewingQuotation(null)}
                className="px-4 py-2 border border-slate-300 text-slate-700 rounded-lg text-xs font-semibold hover:bg-slate-50"
              >
                Close
              </button>
              {viewingQuotation.status === 'SUBMITTED' && (
                <button
                  onClick={() => handleAcceptQuotation(viewingQuotation)}
                  className="px-4 py-2 bg-emerald-800 text-white rounded-lg text-xs font-bold hover:bg-emerald-900"
                >
                  Accept Quotation
                </button>
              )}
            </div>
          </div>
        </div>
      )}

      {/* Checkout Modal */}
      {checkoutQuotation && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 backdrop-blur-xs p-4">
          <div className="bg-white rounded-2xl shadow-xl max-w-lg w-full p-6">
            <h3 className="text-lg font-bold text-slate-900">
              Confirm Order & Delivery Details
            </h3>
            <p className="text-xs text-slate-500 mt-1">
              Quotation #{checkoutQuotation.quotationNumber} from {checkoutQuotation.sellerStoreName}
            </p>

            <form onSubmit={handleCheckoutSubmit} className="mt-4 space-y-4 text-xs">
              <div>
                <label className="block font-semibold text-slate-700 mb-1">
                  Delivery / Shipping Address
                </label>
                <textarea
                  rows={2}
                  value={checkoutShippingAddress}
                  onChange={(e) => setCheckoutShippingAddress(e.target.value)}
                  className="w-full p-2 border border-slate-300 rounded-lg text-xs"
                  required
                />
              </div>

              <div>
                <label className="block font-semibold text-slate-700 mb-1">
                  Contact Phone for Delivery
                </label>
                <input
                  type="text"
                  value={checkoutPhone}
                  onChange={(e) => setCheckoutPhone(e.target.value)}
                  className="w-full p-2 border border-slate-300 rounded-lg text-xs"
                  required
                />
              </div>

              <div>
                <label className="block font-semibold text-slate-700 mb-1">
                  Payment Method
                </label>
                <select
                  value={checkoutPaymentMethod}
                  onChange={(e) => setCheckoutPaymentMethod(e.target.value)}
                  className="w-full p-2 border border-slate-300 rounded-lg text-xs font-medium"
                >
                  <option value="OFFLINE_CASH_ON_DELIVERY">Cash on Delivery (COD) / Direct Settlement</option>
                  <option value="ONLINE_PAYMENT">Online Gateway (UPI, Cards, NetBanking)</option>
                </select>
              </div>

              <div className="p-3 bg-emerald-50 border border-emerald-200 rounded-xl flex justify-between items-center text-emerald-900 font-bold text-sm">
                <span>Payable Amount:</span>
                <span>₹{checkoutQuotation.currentRevision.grandTotal.toFixed(2)}</span>
              </div>

              <div className="flex justify-end gap-3 pt-3 border-t border-slate-100">
                <button
                  type="button"
                  onClick={() => setCheckoutQuotation(null)}
                  className="px-4 py-2 border border-slate-300 text-slate-700 rounded-lg text-xs font-semibold"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={checkoutLoading}
                  className="px-5 py-2 bg-emerald-800 text-white rounded-lg text-xs font-bold hover:bg-emerald-900 disabled:opacity-50"
                >
                  {checkoutLoading ? 'Placing Order...' : 'Place Confirmed Order'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};

import React, { useEffect, useState } from 'react';
import { useLanguage } from '../context/LanguageContext';
import { useAuth } from '../context/AuthContext';
import { marketplaceService } from '../services/marketplaceService';
import { Product, ProductCategory, TreatmentRequestCreatePayload } from '../types/marketplace';
import {
  ShoppingBag,
  Search,
  Filter,
  ShieldCheck,
  AlertTriangle,
  PlusCircle,
  Truck,
  CheckCircle,
  X,
  FileText
} from 'lucide-react';
import { useNavigate } from 'react-router-dom';

export const MarketplaceCatalogPage: React.FC = () => {
  const { language } = useLanguage();
  const { user } = useAuth();
  const navigate = useNavigate();

  const [categories, setCategories] = useState<ProductCategory[]>([]);
  const [products, setProducts] = useState<Product[]>([]);
  const [selectedCategory, setSelectedCategory] = useState<number | undefined>(undefined);
  const [searchQuery, setSearchQuery] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Modal for creating treatment request
  const [selectedProductForRequest, setSelectedProductForRequest] = useState<Product | null>(null);
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [requestSuccess, setRequestSuccess] = useState<string | null>(null);

  const [formData, setFormData] = useState<TreatmentRequestCreatePayload>({
    requiredCategoryId: 1,
    cropStage: 'FRUIT_SET',
    orchardAreaAcres: 2.5,
    targetDiseaseKey: 'bacterial_blight',
    problemDescription: '',
    quantityNeeded: '5 kg',
    preferredFulfillmentMode: 'ANY',
    deliveryDistrict: 'Solapur',
    deliveryTaluka: 'Pandharpur',
    deliveryPincode: '413304',
    deliveryStateCode: '27',
    urgencyLevel: 'HIGH',
  });

  useEffect(() => {
    loadCatalog();
  }, [selectedCategory]);

  const loadCatalog = async () => {
    setLoading(true);
    setError(null);
    try {
      const [cats, prods] = await Promise.all([
        marketplaceService.getCategories(),
        marketplaceService.getProducts(selectedCategory, searchQuery)
      ]);
      setCategories(cats);
      setProducts(prods);
    } catch (err: any) {
      setError(err?.message || 'Failed to load marketplace catalog');
    } finally {
      setLoading(false);
    }
  };

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    loadCatalog();
  };

  const handleOpenRequest = (prod: Product) => {
    setSelectedProductForRequest(prod);
    setFormData(prev => ({
      ...prev,
      requiredCategoryId: prod.category.id,
      problemDescription: `Need delivery of ${prod.brandName} (${prod.genericChemicalName}) for crop protection.`,
    }));
    setIsModalOpen(true);
  };

  const handleSubmitRequest = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      const created = await marketplaceService.createTreatmentRequest(formData);
      setRequestSuccess(`Treatment request #${created.id} broadcast successfully! Matched with verified local sellers.`);
      setTimeout(() => {
        setIsModalOpen(false);
        setRequestSuccess(null);
        navigate('/treatment-requests');
      }, 1800);
    } catch (err: any) {
      setError(err?.message || 'Failed to create treatment request');
    } finally {
      setSubmitting(false);
    }
  };

  const getToxicityBadgeColor = (band?: string) => {
    switch (band?.toUpperCase()) {
      case 'GREEN': return 'bg-emerald-100 text-emerald-800 border-emerald-300';
      case 'BLUE': return 'bg-blue-100 text-blue-800 border-blue-300';
      case 'YELLOW': return 'bg-amber-100 text-amber-800 border-amber-300';
      case 'RED': return 'bg-rose-100 text-rose-800 border-rose-300';
      default: return 'bg-slate-100 text-slate-700 border-slate-300';
    }
  };

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
      {/* Header */}
      <div className="flex flex-col md:flex-row md:items-center justify-between pb-6 border-b border-slate-200 gap-4">
        <div>
          <h1 className="text-3xl font-extrabold text-slate-900 tracking-tight flex items-center gap-3">
            <ShoppingBag className="text-emerald-700" size={32} />
            {language === 'mr' ? 'डाळिंब कृषी निविष्ठा बाजारपेठ' : 'PomeShield Agricultural Inputs Marketplace'}
          </h1>
          <p className="mt-1 text-slate-600 text-sm">
            {language === 'mr'
              ? 'अधिकृत कीटकनाशके, बुरशीनाशके आणि जैविक संजीवक थेट परवानाधारक कृषी विक्रेत्यांकडून मिळवा.'
              : 'Procure verified fungicides, bactericides and biostimulants directly from licensed agro-dealers.'}
          </p>
        </div>
        <div className="flex gap-3">
          <button
            onClick={() => navigate('/treatment-requests')}
            className="inline-flex items-center gap-2 px-4 py-2.5 rounded-lg border border-emerald-700 text-emerald-800 bg-emerald-50 hover:bg-emerald-100 font-semibold text-sm transition"
          >
            <FileText size={18} />
            {language === 'mr' ? 'माझ्या विनंत्या आणि कोट्स' : 'My Requests & Quotes'}
          </button>
          <button
            onClick={() => navigate('/orders')}
            className="inline-flex items-center gap-2 px-4 py-2.5 rounded-lg bg-emerald-800 hover:bg-emerald-900 text-white font-semibold text-sm shadow-sm transition"
          >
            <Truck size={18} />
            {language === 'mr' ? 'माझ्या ऑर्डर्स' : 'My Orders'}
          </button>
        </div>
      </div>

      {/* Filter and Search Bar */}
      <div className="my-6 flex flex-col md:flex-row gap-4 items-center justify-between bg-white p-4 rounded-xl shadow-sm border border-slate-200">
        <form onSubmit={handleSearch} className="relative flex-1 w-full">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" size={18} />
          <input
            type="text"
            placeholder={language === 'mr' ? 'उत्पादन किंवा घटक रासायनिक नाव शोधा...' : 'Search brand or generic chemical name...'}
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            className="w-full pl-10 pr-4 py-2 text-sm rounded-lg border border-slate-300 focus:outline-none focus:ring-2 focus:ring-emerald-600"
          />
        </form>

        <div className="flex items-center gap-2 overflow-x-auto w-full md:w-auto pb-1 md:pb-0">
          <button
            onClick={() => setSelectedCategory(undefined)}
            className={`px-3.5 py-1.5 rounded-full text-xs font-semibold whitespace-nowrap transition ${
              selectedCategory === undefined
                ? 'bg-emerald-800 text-white shadow-xs'
                : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
            }`}
          >
            {language === 'mr' ? 'सर्व वर्ग' : 'All Categories'}
          </button>
          {categories.map((cat) => (
            <button
              key={cat.id}
              onClick={() => setSelectedCategory(cat.id)}
              className={`px-3.5 py-1.5 rounded-full text-xs font-semibold whitespace-nowrap transition ${
                selectedCategory === cat.id
                  ? 'bg-emerald-800 text-white shadow-xs'
                  : 'bg-slate-100 text-slate-600 hover:bg-slate-200'
              }`}
            >
              {cat.name}
            </button>
          ))}
        </div>
      </div>

      {/* Error state */}
      {error && (
        <div className="mb-6 p-4 bg-rose-50 border border-rose-200 rounded-xl flex items-center gap-3 text-rose-700 text-sm">
          <AlertTriangle size={20} className="shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {/* Loading state */}
      {loading ? (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6 animate-pulse">
          {[1, 2, 3, 4, 5, 6].map((i) => (
            <div key={i} className="h-64 bg-slate-100 rounded-xl border border-slate-200" />
          ))}
        </div>
      ) : products.length === 0 ? (
        <div className="text-center py-16 bg-white rounded-xl border border-slate-200 p-8">
          <ShoppingBag className="mx-auto text-slate-300 mb-3" size={48} />
          <h3 className="text-lg font-bold text-slate-800">
            {language === 'mr' ? 'कोणतीही उत्पादने सापडली नाहीत' : 'No Products Found'}
          </h3>
          <p className="text-slate-500 text-sm mt-1">
            {language === 'mr' ? 'कृपया शोध निकष बदला किंवा वर्ग निवडा.' : 'Try adjusting your search criteria or selecting another category.'}
          </p>
        </div>
      ) : (
        /* Product Cards Grid */
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {products.map((prod) => (
            <div
              key={prod.id}
              className="bg-white rounded-xl border border-slate-200 shadow-xs hover:shadow-md transition flex flex-col justify-between overflow-hidden"
            >
              <div className="p-5">
                <div className="flex items-start justify-between gap-2 mb-2">
                  <span className="text-xs font-semibold px-2.5 py-0.5 rounded-md bg-emerald-50 text-emerald-800 border border-emerald-200">
                    {prod.category.name}
                  </span>
                  {prod.toxicityBand && (
                    <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full border ${getToxicityBadgeColor(prod.toxicityBand)}`}>
                      {prod.toxicityBand} BAND
                    </span>
                  )}
                </div>

                <h3 className="text-lg font-bold text-slate-900 mt-1">{prod.brandName}</h3>
                <p className="text-xs text-slate-500 font-medium">{prod.genericChemicalName}</p>

                <div className="mt-4 space-y-1.5 text-xs text-slate-600 bg-slate-50 p-3 rounded-lg border border-slate-100">
                  <div className="flex justify-between">
                    <span className="text-slate-400">{language === 'mr' ? 'निर्माता' : 'Manufacturer'}:</span>
                    <span className="font-semibold text-slate-700">{prod.manufacturer}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-slate-400">{language === 'mr' ? 'पॅक आकार' : 'Pack Size'}:</span>
                    <span className="font-semibold text-slate-700">{prod.standardPackSize}</span>
                  </div>
                  <div className="flex justify-between">
                    <span className="text-slate-400">{language === 'mr' ? 'लक्षित पीक' : 'Target Crop'}:</span>
                    <span className="font-semibold text-slate-700">{prod.targetCrop}</span>
                  </div>
                  {prod.waitingPeriodDays !== undefined && prod.waitingPeriodDays > 0 && (
                    <div className="flex justify-between">
                      <span className="text-slate-400">{language === 'mr' ? 'प्रतीक्षा काळ' : 'Waiting Period'}:</span>
                      <span className="font-semibold text-slate-700">{prod.waitingPeriodDays} days</span>
                    </div>
                  )}
                </div>
              </div>

              <div className="p-4 bg-slate-50 border-t border-slate-100 flex items-center justify-between">
                <div className="text-xs text-emerald-700 font-medium flex items-center gap-1.5">
                  <ShieldCheck size={16} />
                  <span>{language === 'mr' ? 'परवानाधारक पुरवठा' : 'Govt Verified Input'}</span>
                </div>
                <button
                  onClick={() => handleOpenRequest(prod)}
                  className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-emerald-700 hover:bg-emerald-800 text-white text-xs font-bold transition shadow-xs"
                >
                  <PlusCircle size={15} />
                  {language === 'mr' ? 'मागणी करा' : 'Request Input'}
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Broadcast Treatment Request Modal */}
      {isModalOpen && selectedProductForRequest && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 backdrop-blur-xs p-4">
          <div className="bg-white rounded-2xl shadow-xl max-w-xl w-full p-6 max-h-[90vh] overflow-y-auto">
            <div className="flex items-center justify-between pb-4 border-b border-slate-100">
              <div>
                <h3 className="text-lg font-bold text-slate-900">
                  {language === 'mr' ? 'कृषी निविष्ठा खरेदी मागणी तयार करा' : 'Broadcast Treatment Request to Local Sellers'}
                </h3>
                <p className="text-xs text-slate-500 mt-0.5">
                  {selectedProductForRequest.brandName} • {selectedProductForRequest.category.name}
                </p>
              </div>
              <button
                onClick={() => setIsModalOpen(false)}
                className="text-slate-400 hover:text-slate-600 p-1 rounded-lg"
              >
                <X size={20} />
              </button>
            </div>

            {requestSuccess ? (
              <div className="py-8 text-center space-y-3">
                <CheckCircle size={48} className="mx-auto text-emerald-600" />
                <h4 className="text-base font-bold text-slate-900">{requestSuccess}</h4>
                <p className="text-xs text-slate-500">Redirecting to your requests and quotation comparison...</p>
              </div>
            ) : (
              <form onSubmit={handleSubmitRequest} className="mt-4 space-y-4 text-xs">
                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="block font-semibold text-slate-700 mb-1">
                      {language === 'mr' ? 'पिकाची अवस्था' : 'Crop Stage'}
                    </label>
                    <select
                      value={formData.cropStage}
                      onChange={(e) => setFormData({ ...formData, cropStage: e.target.value })}
                      className="w-full p-2 border border-slate-300 rounded-lg text-xs"
                    >
                      <option value="FLOWERING">Flowering (बहार/फुलोरा)</option>
                      <option value="FRUIT_SET">Fruit Set (फळधारणा)</option>
                      <option value="DEVELOPING">Fruit Growth (फळ वाढ)</option>
                      <option value="HARVEST">Near Harvest (काढणी)</option>
                    </select>
                  </div>
                  <div>
                    <label className="block font-semibold text-slate-700 mb-1">
                      {language === 'mr' ? 'बागेचे क्षेत्र (एकर)' : 'Orchard Area (Acres)'}
                    </label>
                    <input
                      type="number"
                      step="0.5"
                      min="0.5"
                      value={formData.orchardAreaAcres}
                      onChange={(e) => setFormData({ ...formData, orchardAreaAcres: parseFloat(e.target.value) || 1 })}
                      className="w-full p-2 border border-slate-300 rounded-lg text-xs"
                      required
                    />
                  </div>
                </div>

                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label className="block font-semibold text-slate-700 mb-1">
                      {language === 'mr' ? 'लक्षित रोग / प्रादुर्भाव' : 'Target Disease / Pest'}
                    </label>
                    <select
                      value={formData.targetDiseaseKey}
                      onChange={(e) => setFormData({ ...formData, targetDiseaseKey: e.target.value })}
                      className="w-full p-2 border border-slate-300 rounded-lg text-xs"
                    >
                      <option value="bacterial_blight">Bacterial Blight / Telya (तेल्या)</option>
                      <option value="anthracnose">Anthracnose (अँथ्रॅकनोज)</option>
                      <option value="cercospora">Cercospora Fruit Spot (करपा)</option>
                      <option value="alternaria">Alternaria Spot (अल्टरनेरिया)</option>
                      <option value="aphid_infestation">Aphids / Insect Pest (मावा/तुडतुडे)</option>
                      <option value="healthy">Preventive Maintenance (प्रतिबंधक फवारणी)</option>
                    </select>
                  </div>
                  <div>
                    <label className="block font-semibold text-slate-700 mb-1">
                      {language === 'mr' ? 'अपेक्षित प्रमाण' : 'Quantity Needed'}
                    </label>
                    <input
                      type="text"
                      value={formData.quantityNeeded}
                      onChange={(e) => setFormData({ ...formData, quantityNeeded: e.target.value })}
                      className="w-full p-2 border border-slate-300 rounded-lg text-xs"
                      required
                    />
                  </div>
                </div>

                <div>
                  <label className="block font-semibold text-slate-700 mb-1">
                    {language === 'mr' ? 'समस्या किंवा आवश्यकतेचे वर्णन' : 'Problem Description'}
                  </label>
                  <textarea
                    rows={2}
                    value={formData.problemDescription}
                    onChange={(e) => setFormData({ ...formData, problemDescription: e.target.value })}
                    className="w-full p-2 border border-slate-300 rounded-lg text-xs"
                    required
                  />
                </div>

                <div className="p-3 bg-slate-50 border border-slate-200 rounded-lg space-y-2">
                  <div className="font-semibold text-slate-800 text-[11px] uppercase tracking-wider">
                    {language === 'mr' ? 'डिलिव्हरी व पत्ता तपशील' : 'Delivery Jurisdiction & Location'}
                  </div>
                  <div className="grid grid-cols-3 gap-2">
                    <div>
                      <label className="text-[10px] text-slate-500">{language === 'mr' ? 'जिल्हा' : 'District'}</label>
                      <input
                        type="text"
                        value={formData.deliveryDistrict}
                        onChange={(e) => setFormData({ ...formData, deliveryDistrict: e.target.value })}
                        className="w-full p-1.5 border border-slate-300 rounded text-xs bg-white"
                        required
                      />
                    </div>
                    <div>
                      <label className="text-[10px] text-slate-500">{language === 'mr' ? 'तालुका' : 'Taluka'}</label>
                      <input
                        type="text"
                        value={formData.deliveryTaluka}
                        onChange={(e) => setFormData({ ...formData, deliveryTaluka: e.target.value })}
                        className="w-full p-1.5 border border-slate-300 rounded text-xs bg-white"
                        required
                      />
                    </div>
                    <div>
                      <label className="text-[10px] text-slate-500">{language === 'mr' ? 'पिनकोड' : 'Pincode'}</label>
                      <input
                        type="text"
                        maxLength={6}
                        value={formData.deliveryPincode}
                        onChange={(e) => setFormData({ ...formData, deliveryPincode: e.target.value })}
                        className="w-full p-1.5 border border-slate-300 rounded text-xs bg-white"
                        required
                      />
                    </div>
                  </div>
                </div>

                <div className="flex items-center justify-end gap-3 pt-3 border-t border-slate-100">
                  <button
                    type="button"
                    onClick={() => setIsModalOpen(false)}
                    className="px-4 py-2 border border-slate-300 text-slate-700 rounded-lg font-semibold hover:bg-slate-50"
                  >
                    Cancel
                  </button>
                  <button
                    type="submit"
                    disabled={submitting}
                    className="px-4 py-2 bg-emerald-800 text-white rounded-lg font-bold hover:bg-emerald-900 disabled:opacity-50"
                  >
                    {submitting ? 'Broadcasting...' : 'Broadcast to Local Sellers'}
                  </button>
                </div>
              </form>
            )}
          </div>
        </div>
      )}
    </div>
  );
};

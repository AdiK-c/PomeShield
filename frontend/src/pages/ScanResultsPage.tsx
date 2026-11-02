import React, { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { useLanguage } from '../context/LanguageContext';
import { scanApi, advisoryApi } from '../services/api';
import { ScanResponse, AdvisoryDetails, ExplainResponse, ApiError } from '../types';
import { StatusBadge } from '../components/common/StatusBadge';
import { PageContainer } from '../components/layout';
import {
  FileDown,
  CheckCircle2,
  AlertTriangle,
  Info,
  Calendar,
  Layers,
  Activity,
  ShieldCheck,
  Eye,
  ExternalLink,
  BookOpen,
  ArrowLeft,
  HelpCircle,
  Clock,
  Sparkles,
} from 'lucide-react';

export const ScanResultsPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const { language, t } = useLanguage();

  const [scan, setScan] = useState<ScanResponse | null>(null);
  const [advisoryDetails, setAdvisoryDetails] = useState<AdvisoryDetails | null>(null);
  const [explainData, setExplainData] = useState<ExplainResponse | null>(null);
  const [loadingExplain, setLoadingExplain] = useState<boolean>(false);
  const [imageBlobUrl, setImageBlobUrl] = useState<string | null>(null);

  const [loading, setLoading] = useState<boolean>(true);
  const [downloadingPdf, setDownloadingPdf] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  useEffect(() => {
    const fetchScanData = async () => {
      if (!id) return;
      setLoading(true);
      setErrorMsg(null);
      try {
        const scanData = await scanApi.getScanById(Number(id));
        setScan(scanData);

        // Fetch image blob securely
        try {
          const blobUrl = await scanApi.fetchScanImageBlob(Number(id));
          setImageBlobUrl(blobUrl);
        } catch {
          // Fallback if image blob not loadable
        }

        // Fetch grounded advisory details
        const diagClass = scanData.predictions?.finalDiagnosis || 'healthy';
        if (diagClass) {
          try {
            const adv = await advisoryApi.getAdvisory(diagClass, language);
            setAdvisoryDetails(adv);
          } catch {
            // Non-fatal if advisory fetch fails
          }
        }
      } catch (err: unknown) {
        const apiErr = err as ApiError;
        setErrorMsg(apiErr.message || 'Could not load diagnostic scan details.');
      } finally {
        setLoading(false);
      }
    };

    fetchScanData();
  }, [id, language]);

  // Handle Grad-CAM explanation fetch on demand
  const [explainError, setExplainError] = useState<string | null>(null);

  const handleLoadExplain = async () => {
    if (!scan) return;
    setLoadingExplain(true);
    setExplainError(null);
    try {
      const explainRes = await scanApi.getScanExplanation(scan.scanId);
      setExplainData(explainRes);
    } catch {
      setExplainError(
        language === 'mr'
          ? 'स्पष्टीकरण नकाशा सध्या अनुपलब्ध आहे. प्राथमिक निदान व व्यवस्थापन सल्ला खाली उपलब्ध आहेत.'
          : 'Visual feature attribution is temporarily unavailable. Diagnostic classification and agronomic advisory remain accessible.'
      );
    } finally {
      setLoadingExplain(false);
    }
  };

  const [downloadError, setDownloadError] = useState<string | null>(null);

  const handleDownloadPdf = async (lang: 'en' | 'mr') => {
    if (!scan || downloadingPdf) return;
    setDownloadingPdf(lang);
    setDownloadError(null);
    try {
      await scanApi.downloadReport(scan.scanId, lang);
    } catch (err: unknown) {
      const apiErr = err as ApiError;
      const fallbackMsg =
        language === 'mr'
          ? 'आरोग्य पत्रिका डाउनलोड अयशस्वी. कृपया पुन्हा प्रयत्न करा.'
          : 'Failed to download PDF health bulletin. Please try again.';
      setDownloadError(apiErr?.message || fallbackMsg);
    } finally {
      setDownloadingPdf(null);
    }
  };

  if (loading) {
    return (
      <div className="container" style={{ padding: '4rem 1rem', textAlign: 'center' }}>
        <div style={{
          width: '44px',
          height: '44px',
          border: '4px solid var(--neutral-200)',
          borderTop: '4px solid var(--primary)',
          borderRadius: '50%',
          animation: 'spin 1s linear infinite',
          margin: '0 auto 1rem',
        }} />
        <p style={{ color: 'var(--neutral-600)' }}>
          {language === 'mr' ? 'तपासणी निकाल लोड होत आहेत...' : 'Loading diagnostic evaluation...'}
        </p>
      </div>
    );
  }

  if (errorMsg || !scan) {
    return (
      <PageContainer>
        <div className="alert alert-danger" style={{ marginBottom: '1.5rem' }}>
          <AlertTriangle size={20} />
          <span>{errorMsg || 'Scan not found'}</span>
        </div>
        <Link to="/history" className="btn btn-secondary">
          <ArrowLeft size={16} /> {t('scanHistory')}
        </Link>
      </PageContainer>
    );
  }

  const pred = scan.predictions;
  const isUncertain = pred?.reviewRequired;
  const finalClassKey = pred?.finalDiagnosis || 'healthy';

  const isLeaf = scan.organType?.toUpperCase() === 'LEAF';

  const getCategoryBadge = () => {
    const diag = scan.predictions?.finalDiagnosis?.toLowerCase() || '';
    if (isLeaf) {
      if (diag === 'aphid_infestation') {
        return (
          <span className="pill-badge pill-amber" style={{ display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
            {language === 'mr' ? 'कीटक प्रादुर्भाव (Entomological Pest)' : 'Entomological Pest Infestation'}
          </span>
        );
      }
      if (diag === 'leaf_cutting_bee_damage') {
        return (
          <span className="pill-badge pill-cyan" style={{ display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
            {language === 'mr' ? 'उपयुक्त कीटक कर्तन (Beneficial Pollinator)' : 'Beneficial Pollinator Foliar Activity'}
          </span>
        );
      }
      if (diag === 'healthy_leaf') {
        return (
          <span className="pill-badge pill-emerald" style={{ display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
            {language === 'mr' ? 'वानस्पतिक आरोग्य (Vegetative Health)' : 'Vegetative Foliar Health'}
          </span>
        );
      }
      if (diag.endsWith('_leaf') || isUncertain) {
        return (
          <span className="pill-badge pill-ruby" style={{ display: 'inline-flex', alignItems: 'center', gap: '4px' }}>
            {language === 'mr' ? 'पानांवरील करपा / बुरशी (तज्ज्ञ पडताळणी आवश्यक)' : 'Foliar Pathogen (Expert Review Required)'}
          </span>
        );
      }
    } else {
      if (diag === 'healthy') {
        return (
          <span className="pill-badge pill-emerald">
            {language === 'mr' ? 'फळ आरोग्य (Pericarp Health)' : 'Pericarp Health'}
          </span>
        );
      }
      return (
        <span className="pill-badge pill-ruby">
          {language === 'mr' ? 'फळ रोग (Fruit Pathology)' : 'Fruit Pathology'}
        </span>
      );
    }
    return null;
  };

  return (
    <PageContainer maxWidth={1040}>
      {/* Top Navigation & Action Bar */}
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1.5rem', flexWrap: 'wrap', gap: '1rem' }}>
        <Link to="/history" className="btn btn-secondary" style={{ padding: '0.5rem 0.9rem', fontSize: '0.875rem' }}>
          <ArrowLeft size={16} /> {t('scanHistory')}
        </Link>

        {/* Bilingual PDF Download Buttons */}
        <div style={{ display: 'flex', gap: '0.75rem', flexWrap: 'wrap' }}>
          <button
            type="button"
            onClick={() => handleDownloadPdf('en')}
            className="btn btn-secondary"
            disabled={!!downloadingPdf}
            style={{ fontSize: '0.85rem', padding: '0.5rem 0.9rem' }}
          >
            <FileDown size={16} />
            {downloadingPdf === 'en' ? 'Generating PDF...' : 'Download Report (English)'}
          </button>
          <button
            type="button"
            onClick={() => handleDownloadPdf('mr')}
            className="btn btn-primary"
            disabled={!!downloadingPdf}
            style={{ fontSize: '0.85rem', padding: '0.5rem 0.9rem' }}
          >
            <FileDown size={16} />
            {downloadingPdf === 'mr' ? 'निर्मिती होत आहे...' : 'आरोग्य पत्रिका (मराठी PDF)'}
          </button>
        </div>
      </div>

      {downloadError && (
        <div className="alert alert-danger" style={{ marginBottom: '1.5rem', display: 'flex', alignItems: 'center', gap: '0.6rem' }}>
          <AlertTriangle size={18} style={{ flexShrink: 0 }} />
          <span>{downloadError}</span>
        </div>
      )}

      {/* Main Diagnostic Header Card */}
      <div className="card" style={{
        marginBottom: '2rem',
        borderTop: `5px solid ${isUncertain ? 'var(--warning)' : 'var(--accent)'}`,
      }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', flexWrap: 'wrap', gap: '1rem', marginBottom: '1rem' }}>
          <div>
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.6rem', marginBottom: '0.4rem', flexWrap: 'wrap' }}>
              <span style={{ fontSize: '0.85rem', color: 'var(--neutral-500)', fontWeight: 600 }}>
                Scan #{scan.scanId} &bull; {new Date(scan.scannedAt).toLocaleString()}
              </span>
              <span className={`badge ${isLeaf ? 'badge-info' : 'badge-neutral'}`}>
                {isLeaf ? (language === 'mr' ? 'अंग: पान (Leaf)' : 'Plant Organ: Leaf') : (language === 'mr' ? 'अंग: फळ (Fruit)' : 'Plant Organ: Fruit')}
              </span>
              {getCategoryBadge()}
            </div>
            <h1 style={{ fontSize: '2.1rem', color: isUncertain ? 'var(--warning)' : 'var(--primary-dark)', marginBottom: '0.25rem' }}>
              {t(finalClassKey)}
            </h1>
            <div style={{ fontSize: '0.95rem', color: 'var(--neutral-600)' }}>
              {advisoryDetails?.causalOrganism ? (
                <em>{advisoryDetails.causalOrganism}</em>
              ) : (
                'Pomegranate Diagnostic Assessment'
              )}
            </div>
          </div>

          <StatusBadge status={pred?.decisionStatus || 'PENDING'} />
        </div>

        {/* Uncertainty Alert Banner if Flagged */}
        {isUncertain && (
          <div className="alert alert-warning" style={{ margin: '1rem 0' }}>
            <AlertTriangle size={22} style={{ flexShrink: 0, marginTop: '2px' }} />
            <div>
              <strong>{language === 'mr' ? 'तज्ज्ञ पुनरावलोकन शिफारसीय:' : 'Expert Review Recommended:'}</strong>{' '}
              {pred?.uncertaintyReason ||
                (language === 'mr'
                  ? 'लक्षण तपासणीत विसंगती अथवा उच्च अनिश्चितता नोंदवली गेली आहे.'
                  : 'Classifiers flagged a discrepancy or high uncertainty.')}
            </div>
          </div>
        )}

        {/* Assessment Summary */}
        <div style={{
          backgroundColor: '#FAF8F2',
          borderRadius: '12px',
          border: '1px solid rgba(37, 53, 42, 0.1)',
          padding: '1.35rem',
          marginTop: '1.25rem',
        }}>
          <h4 style={{ fontSize: '1rem', marginBottom: '1rem', display: 'flex', alignItems: 'center', gap: '0.5rem', color: 'var(--color-forest)', fontWeight: 700 }}>
            <Layers size={18} color="var(--color-forest)" /> {language === 'mr' ? 'रोग निदान सारांश' : 'Assessment Summary'}
          </h4>

          {/* Primary Farmer Assessment Row */}
          <div style={{
            display: 'grid',
            gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))',
            gap: '1.25rem',
            backgroundColor: '#FFFFFF',
            padding: '1.35rem',
            borderRadius: '10px',
            border: '1.5px solid var(--success-border)',
            boxShadow: 'var(--shadow-sm)',
          }}>
            <div>
              <div style={{ fontSize: '0.78rem', color: 'var(--color-text-muted)', textTransform: 'uppercase', letterSpacing: '0.04em', marginBottom: '0.25rem', fontWeight: 600 }}>
                {isLeaf ? (language === 'mr' ? 'तपासलेली पानांची स्थिती' : 'Assessed Foliar Condition') : (language === 'mr' ? 'संभाव्य रोग' : 'Possible Disease')}
              </div>
              <div style={{ fontSize: '1.35rem', fontWeight: 800, color: 'var(--color-forest)' }}>
                {t(finalClassKey)}
              </div>
            </div>
            <div>
              <div style={{ fontSize: '0.78rem', color: 'var(--color-text-muted)', textTransform: 'uppercase', letterSpacing: '0.04em', marginBottom: '0.25rem', fontWeight: 600 }}>
                {language === 'mr' ? 'मॉडेल अंदाज गुण' : 'Model Confidence Score'}
              </div>
              <div style={{ fontSize: '1.35rem', fontWeight: 800, color: 'var(--success-text)' }}>
                {pred?.xgboostConfidence ? `${(pred.xgboostConfidence * 100).toFixed(1)}%` : 'N/A'}
              </div>
            </div>
            <div>
              <div style={{ fontSize: '0.78rem', color: 'var(--color-text-muted)', textTransform: 'uppercase', letterSpacing: '0.04em', marginBottom: '0.25rem', fontWeight: 600 }}>
                {language === 'mr' ? 'शिफारस स्थिती' : 'Guidance Status'}
              </div>
              <div style={{ fontSize: '1rem', fontWeight: 700, color: isUncertain ? '#C97A16' : 'var(--success-text)', paddingTop: '0.2rem' }}>
                {isUncertain
                  ? (language === 'mr' ? 'कृषी तज्ज्ञांचा सल्ला शिफारसीय' : 'Expert Review Recommended')
                  : (language === 'mr' ? 'प्राथमिक सल्ला उपलब्ध' : 'Preliminary Guidance Available')}
              </div>
            </div>
          </div>

          {/* Collapsible Technical Details for Experts */}
          <details style={{ marginTop: '1.25rem', borderTop: '1px solid rgba(37, 53, 42, 0.08)', paddingTop: '0.85rem' }}>
            <summary style={{ cursor: 'pointer', color: 'var(--color-forest)', fontSize: '0.85rem', fontWeight: 600 }}>
              {language === 'mr' ? 'तांत्रिक पडताळणी तपशील (तज्ज्ञ माहिती)' : 'Technical Assessment Details (Expert Diagnostics)'}
            </summary>
            <div className="grid grid-cols-2" style={{ marginTop: '0.85rem' }}>
              {/* Model A: XGBoost */}
              <div style={{
                backgroundColor: '#FFFFFF',
                padding: '1.25rem',
                borderRadius: '10px',
                border: '1px solid rgba(37, 53, 42, 0.12)',
              }}>
                <div style={{ fontWeight: 700, color: 'var(--color-forest)', marginBottom: '0.4rem', fontSize: '0.95rem', display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                  <span>Model A: XGBoost</span>
                  <span className="pill-badge pill-emerald">Non-linear Softmax</span>
                </div>
                <div style={{ fontSize: '0.875rem', color: 'var(--color-text-muted)', marginBottom: '0.35rem' }}>
                  {language === 'mr' ? 'अंदाजित वर्ग: ' : 'Predicted Class: '}
                  <strong style={{ color: 'var(--color-forest)', fontSize: '1rem' }}>{t(pred?.xgboostClass || 'healthy')}</strong>
                </div>
                <div style={{ fontSize: '0.875rem', color: 'var(--color-text-muted)' }}>
                  {language === 'mr' ? 'मॉडेल निर्णय गुण: ' : 'Model Decision Score: '}
                  <strong style={{ color: 'var(--success-text)', fontSize: '1.1rem' }}>
                    {pred?.xgboostConfidence ? `${(pred.xgboostConfidence * 100).toFixed(1)}%` : 'N/A'}
                  </strong>{' '}
                  <span style={{ fontSize: '0.75rem', color: 'var(--color-text-subtle)' }}>(Internal decision score, NOT a calibrated probability)</span>
                </div>
              </div>

              {/* Model B: Ridge Classifier */}
              <div style={{
                backgroundColor: '#FFFFFF',
                padding: '1.25rem',
                borderRadius: '10px',
                border: '1px solid rgba(37, 53, 42, 0.12)',
              }}>
                <div style={{ fontWeight: 700, color: '#BD3228', marginBottom: '0.4rem', fontSize: '0.95rem', display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                  <span>Model B: Ridge Classifier</span>
                  <span className="pill-badge pill-ruby">Linear L2 Margin</span>
                </div>
                <div style={{ fontSize: '0.875rem', color: '#cbd5e1', marginBottom: '0.35rem' }}>
                  {language === 'mr' ? 'अंदाजित वर्ग: ' : 'Predicted Class: '}
                  <strong style={{ color: '#ffffff', fontSize: '1rem' }}>{t(pred?.ridgeClass || 'healthy')}</strong>
                </div>
                <div style={{ fontSize: '0.875rem', color: '#cbd5e1' }}>
                  {language === 'mr' ? 'निर्णय मार्जिन अंतर: ' : 'Decision Margin Gap: '}
                  <strong style={{ color: '#fb7185', fontSize: '1.1rem' }}>
                    {pred?.ridgeConfidence !== undefined ? pred.ridgeConfidence.toFixed(2) : 'N/A'}
                  </strong>{' '}
                  <span style={{ fontSize: '0.75rem', color: '#94a3b8' }}>(Linear margin, NOT a probability)</span>
                </div>
              </div>
            </div>
          </details>
        </div>
      </div>

      {/* Visual Inspection Section: Image & Grad-CAM */}
      <div className="grid grid-cols-2" style={{ marginBottom: '2rem' }}>
        {/* Submitted Image Card */}
        <div className="card">
          <h3 style={{ fontSize: '1.1rem', marginBottom: '1rem', display: 'flex', alignItems: 'center', gap: '0.5rem', color: '#f8fafc' }}>
            <Eye size={18} color="#4ade80" /> {t('originalSample')}
          </h3>
          <div style={{
            backgroundColor: 'rgba(0, 0, 0, 0.45)',
            border: '1px solid var(--border-subtle)',
            borderRadius: '8px',
            overflow: 'hidden',
            minHeight: '260px',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
          }}>
            {imageBlobUrl ? (
              <img
                src={imageBlobUrl}
                alt="Scanned Sample"
                style={{ width: '100%', maxHeight: '320px', objectFit: 'contain' }}
              />
            ) : (
              <div style={{ color: '#94a3b8', fontSize: '0.85rem' }}>
                {language === 'mr' ? '[ छायाचित्र लोड होत आहे... ]' : '[ Image available in secure vault ]'}
              </div>
            )}
          </div>
        </div>

        {/* Explainability / Grad-CAM Saliency Card */}
        <div className="card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1rem', flexWrap: 'wrap', gap: '0.5rem' }}>
            <h3 style={{ fontSize: '1.1rem', display: 'flex', alignItems: 'center', gap: '0.5rem', color: '#f8fafc' }}>
              <Sparkles size={18} color="#4ade80" /> {t('gradcamExplain')}
            </h3>
            {!explainData && (
              <button
                onClick={handleLoadExplain}
                disabled={loadingExplain}
                className="btn btn-secondary btn-sm"
              >
                {loadingExplain
                  ? (language === 'mr' ? 'गणना सुरू...' : 'Generating...')
                  : (language === 'mr' ? 'हीटमॅप पहा' : 'View Heatmap')}
              </button>
            )}
          </div>

          {explainError && (
            <div className="alert alert-warning" style={{ fontSize: '0.85rem', marginBottom: '0.75rem', padding: '0.65rem 0.85rem', display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              <AlertTriangle size={16} style={{ flexShrink: 0 }} />
              <span style={{ flex: 1 }}>{explainError}</span>
              <button
                onClick={handleLoadExplain}
                className="btn btn-sm btn-secondary"
                style={{ padding: '0.2rem 0.6rem', fontSize: '0.75rem' }}
              >
                Retry
              </button>
            </div>
          )}

          {explainData?.gradcam_heatmap_base64 ? (
            <div>
              <div style={{
                backgroundColor: 'rgba(0, 0, 0, 0.45)',
                border: '1px solid var(--border-subtle)',
                borderRadius: '8px',
                overflow: 'hidden',
                maxHeight: '320px',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                marginBottom: '0.75rem',
              }}>
                <img
                  src={`data:image/png;base64,${explainData.gradcam_heatmap_base64}`}
                  alt="Grad-CAM Saliency Overlay"
                  style={{ width: '100%', maxHeight: '320px', objectFit: 'contain' }}
                />
              </div>

              {/* Heatmap Legend */}
              <div style={{
                backgroundColor: 'rgba(0, 0, 0, 0.35)',
                padding: '0.65rem 0.85rem',
                borderRadius: '6px',
                border: '1px solid rgba(255, 255, 255, 0.08)',
                marginBottom: '0.75rem',
                fontSize: '0.8rem',
              }}>
                <div style={{ fontWeight: 600, color: '#f8fafc', marginBottom: '0.35rem' }}>
                  {language === 'mr' ? 'हीटमॅप रंग स्पष्टीकरण (Feature Attribution Legend):' : 'Heatmap Color Legend (Feature Attribution):'}
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: '1rem', flexWrap: 'wrap', color: '#cbd5e1' }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: '0.4rem' }}>
                    <span style={{ width: '12px', height: '12px', backgroundColor: '#dc2626', borderRadius: '2px', display: 'inline-block' }} />
                    <span>{language === 'mr' ? 'लाल/उबदार: उच्च मॉडेल लक्ष' : 'Red / Warm: High model focus'}</span>
                  </div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: '0.4rem' }}>
                    <span style={{ width: '12px', height: '12px', backgroundColor: '#eab308', borderRadius: '2px', display: 'inline-block' }} />
                    <span>{language === 'mr' ? 'पिवळा: मध्यम प्रभाव' : 'Yellow: Moderate influence'}</span>
                  </div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: '0.4rem' }}>
                    <span style={{ width: '12px', height: '12px', backgroundColor: '#2563eb', borderRadius: '2px', display: 'inline-block' }} />
                    <span>{language === 'mr' ? 'निळा/गार: कमी लक्ष / पार्श्वभूमी' : 'Blue / Cool: Low focus / background'}</span>
                  </div>
                </div>
              </div>

              <p style={{ fontSize: '0.8rem', color: '#cbd5e1', fontStyle: 'italic', lineHeight: '1.4' }}>
                <strong>{language === 'mr' ? 'महत्त्वाची वैज्ञानिक नोंद:' : 'Notice:'}</strong>{' '}
                {language === 'mr'
                  ? 'हा हीटमॅप न्यूरल नेटवर्कच्या निर्णयावर प्रभाव पाडणारे भाग दर्शवतो (Grad-CAM Feature Attribution). हा जखमेचा बाह्यरेषा मास्क (lesion segmentation mask) नाही आणि यावरून रोगाची निश्चित व्याप्ती मोजली जात नाही.'
                  : 'This visual overlay illustrates MobileNetV2 convolutional feature attention (Grad-CAM). It represents neural network focus, NOT a pixel-accurate lesion segmentation mask.'}
              </p>
            </div>
          ) : (
            <div style={{
              backgroundColor: 'rgba(8, 26, 16, 0.55)',
              border: '1px dashed var(--border-medium)',
              borderRadius: '8px',
              padding: '2.5rem 1.5rem',
              textAlign: 'center',
              color: '#cbd5e1',
              fontSize: '0.875rem',
            }}>
              <p style={{ marginBottom: '1rem', lineHeight: '1.5' }}>
                {language === 'mr'
                  ? 'छायाचित्रातील रोगाची संशयित लक्षणे अधोरेखित करण्यासाठी खालील बटण दाबा.'
                  : 'Click "Highlight Key Areas" to inspect visual regions that influenced the crop assessment.'}
              </p>
              <button
                onClick={handleLoadExplain}
                disabled={loadingExplain}
                className="btn btn-outline-emerald btn-sm"
              >
                {loadingExplain ? (language === 'mr' ? 'प्रक्रिया सुरू...' : 'Processing...') : (language === 'mr' ? 'महत्त्वाचे भाग अधोरेखित करा' : 'Highlight Key Areas')}
              </button>
            </div>
          )}
        </div>
      </div>

      {/* Honest Severity Assessment Section */}
      <div className="card" style={{
        marginBottom: '2rem',
        backgroundColor: 'rgba(16, 46, 27, 0.65)',
        border: '1px solid var(--border-medium)',
        borderLeft: scan?.severity?.status === 'MANUAL_EXPERT_ESTIMATE' ? '4px solid #10b981' : '4px solid #f59e0b',
      }}>
        <div style={{ display: 'flex', alignItems: 'flex-start', gap: '0.85rem' }}>
          {scan?.severity?.status === 'MANUAL_EXPERT_ESTIMATE' ? (
            <ShieldCheck size={24} color="#34d399" style={{ flexShrink: 0, marginTop: '2px' }} />
          ) : (
            <HelpCircle size={22} color="#fbbf24" style={{ flexShrink: 0, marginTop: '2px' }} />
          )}
          <div style={{ width: '100%' }}>
            <h4 style={{ fontSize: '1.05rem', marginBottom: '0.35rem', color: '#f8fafc', display: 'flex', alignItems: 'center', gap: '0.5rem', flexWrap: 'wrap' }}>
              <span>
                {scan?.severity?.status === 'MANUAL_EXPERT_ESTIMATE'
                  ? (language === 'mr' ? 'रोग तीव्रता: तज्ज्ञ प्रत्यक्ष अंदाज' : 'Disease Severity: Manual Agronomist Estimate')
                  : t('severityUnavailable')}
              </span>
              <span className={`pill-badge ${scan?.severity?.status === 'MANUAL_EXPERT_ESTIMATE' ? 'pill-emerald' : 'pill-amber'}`}>
                {scan?.severity?.status === 'MANUAL_EXPERT_ESTIMATE' ? 'Agronomist Triage' : 'Honest Research Protocol'}
              </span>
            </h4>

            {scan?.severity?.status === 'MANUAL_EXPERT_ESTIMATE' ? (
              <div style={{ fontSize: '0.875rem', color: '#cbd5e1', lineHeight: '1.6' }}>
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: '0.75rem', marginTop: '0.75rem', marginBottom: '0.75rem' }}>
                  <div style={{ backgroundColor: 'rgba(0,0,0,0.3)', padding: '0.65rem 0.85rem', borderRadius: '6px' }}>
                    <div style={{ fontSize: '0.75rem', color: '#94a3b8' }}>{language === 'mr' ? 'तीव्रता श्रेणी' : 'Severity Grade'}</div>
                    <strong style={{ color: '#ffffff', fontSize: '1.05rem' }}>{scan.severity.severityGrade}</strong>
                  </div>
                  <div style={{ backgroundColor: 'rgba(0,0,0,0.3)', padding: '0.65rem 0.85rem', borderRadius: '6px' }}>
                    <div style={{ fontSize: '0.75rem', color: '#94a3b8' }}>{language === 'mr' ? 'अंदाजित बाधित क्षेत्र' : 'Estimated Affected Area'}</div>
                    <strong style={{ color: '#34d399', fontSize: '1.05rem' }}>
                      {scan.severity.affectedPercentage !== undefined && scan.severity.affectedPercentage !== null
                        ? `${scan.severity.affectedPercentage.toFixed(1)}%`
                        : 'Visual estimation'}
                    </strong>
                  </div>
                  <div style={{ backgroundColor: 'rgba(0,0,0,0.3)', padding: '0.65rem 0.85rem', borderRadius: '6px' }}>
                    <div style={{ fontSize: '0.75rem', color: '#94a3b8' }}>{language === 'mr' ? 'तपासणी तज्ज्ञ' : 'Reviewing Agronomist'}</div>
                    <strong style={{ color: '#cbd5e1', fontSize: '0.95rem' }}>{scan.severity.reviewerName || 'Agricultural Officer'}</strong>
                  </div>
                </div>
                {scan.severity.affectedRegions && (
                  <p style={{ marginTop: '0.5rem', marginBottom: '0.5rem' }}>
                    <strong>{language === 'mr' ? 'बाधित क्षेत्र नोंदी: ' : 'Visibly Affected Regions: '}</strong>
                    {scan.severity.affectedRegions}
                  </p>
                )}
                <p style={{ fontSize: '0.785rem', color: '#94a3b8', fontStyle: 'italic', marginTop: '0.5rem' }}>
                  {language === 'mr'
                    ? 'वैज्ञानिक पारदर्शकता: हे मापन प्रत्यक्ष कृषी तज्ज्ञांच्या निरीक्षणावर आधारित आहे. मॉडेलद्वारे कोणतीही बनावट पिक्सेल टक्केवारी तयार केली गेलेली नाही आणि बाधित क्षेत्रावरून रोगाचा प्रकार ठरवला जात नाही.'
                    : 'Scientific Disclosure: This estimation was visually recorded by an agricultural specialist. No synthetic pixel-level segmentation mask is fabricated, and disease identity is never inferred from lesion area.'}
                </p>
              </div>
            ) : (
              <div>
                <p style={{ fontSize: '0.875rem', color: '#cbd5e1', lineHeight: '1.6', marginBottom: '0.75rem' }}>
                  {t('severityUnavailableNotice')}
                </p>
                <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', flexWrap: 'wrap' }}>
                  <span style={{ fontSize: '0.8rem', color: '#94a3b8' }}>
                    {language === 'mr'
                      ? 'पिक्सेल-पातळीवरील प्रमाणित मास्क नसल्यामुळे अचूक मोजणी रोखली आहे.'
                      : 'Automated pixel percentage is withheld to maintain scientific integrity.'}
                  </span>
                  {scan?.reviewId && (
                    <Link
                      to={`/expert/reviews/${scan.reviewId}`}
                      className="btn btn-outline-emerald btn-sm"
                      style={{ fontSize: '0.8rem', padding: '0.3rem 0.75rem' }}
                    >
                      {language === 'mr' ? 'तज्ज्ञ पुनरावलोकन पहा' : 'View Expert Review'}
                    </Link>
                  )}
                </div>
              </div>
            )}
          </div>
        </div>
      </div>

      {/* Grounded ICAR-NRCP Advisory Knowledge Section */}
      {advisoryDetails && (
        <div className="card" style={{ marginBottom: '2rem' }}>
          <div className="card-header" style={{ marginBottom: '1.25rem', borderBottom: '1px solid var(--border-subtle)', paddingBottom: '0.75rem', display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: '0.5rem' }}>
            <h3 style={{ fontSize: '1.25rem', display: 'flex', alignItems: 'center', gap: '0.5rem', color: '#f8fafc' }}>
              <BookOpen size={20} color="#4ade80" />
              {language === 'mr'
                ? 'रोग लक्षणे आणि एकात्मिक व्यवस्थापन (भा.कृ.अनु.प. - एनआरसीपी)'
                : 'Disease Symptoms & Integrated Orchard Management (ICAR-NRCP Guidelines)'}
            </h3>
            <span className={`pill-badge ${advisoryDetails.reviewStatus === 'verified' ? 'pill-emerald' : 'pill-amber'}`}>
              {advisoryDetails.reviewStatus === 'verified' ? 'ICAR-NRCP Solapur' : 'Triage Guidance'}
            </span>
          </div>

          <div style={{ display: 'flex', flexDirection: 'column', gap: '1.25rem', fontSize: '0.925rem' }}>
            {/* Symptoms */}
            {advisoryDetails.symptoms && (
              <div>
                <h4 style={{ color: '#4ade80', marginBottom: '0.35rem', fontSize: '1rem' }}>
                  {t('symptoms')}
                </h4>
                <p style={{ color: '#cbd5e1', lineHeight: '1.6' }}>{advisoryDetails.symptoms}</p>
              </div>
            )}

            {/* Conditions Favoring */}
            {advisoryDetails.conditionsFavoring && (
              <div>
                <h4 style={{ color: '#a78bfa', marginBottom: '0.35rem', fontSize: '1rem' }}>
                  {t('conditionsFavoring')}
                </h4>
                <p style={{ color: '#cbd5e1', lineHeight: '1.6' }}>{advisoryDetails.conditionsFavoring}</p>
              </div>
            )}

            {/* Preventive Measures */}
            {advisoryDetails.preventiveMeasures && (
              <div>
                <h4 style={{ color: '#fb7185', marginBottom: '0.35rem', fontSize: '1rem' }}>
                  {t('preventiveMeasures')}
                </h4>
                <p style={{ color: '#cbd5e1', lineHeight: '1.6' }}>{advisoryDetails.preventiveMeasures}</p>
              </div>
            )}

            {/* Cultural Practices */}
            {advisoryDetails.culturalPractices && (
              <div>
                <h4 style={{ color: '#38bdf8', marginBottom: '0.35rem', fontSize: '1rem' }}>
                  {t('culturalPractices')}
                </h4>
                <p style={{ color: '#cbd5e1', lineHeight: '1.6' }}>{advisoryDetails.culturalPractices}</p>
              </div>
            )}

            {/* Monitoring Guidance */}
            {advisoryDetails.monitoringGuidance && (
              <div>
                <h4 style={{ color: '#fcd34d', marginBottom: '0.35rem', fontSize: '1rem' }}>
                  {t('monitoringGuidance')}
                </h4>
                <p style={{ color: '#cbd5e1', lineHeight: '1.6' }}>{advisoryDetails.monitoringGuidance}</p>
              </div>
            )}

            {/* When to consult expert */}
            {advisoryDetails.whenToConsultExpert && (
              <div style={{ backgroundColor: 'var(--warning-bg)', padding: '0.85rem 1rem', borderRadius: '8px', border: '1px solid var(--warning-border)' }}>
                <h4 style={{ color: '#fbbf24', marginBottom: '0.25rem', fontSize: '0.95rem' }}>
                  {t('consultExpertGuidance')}
                </h4>
                <p style={{ color: '#fcd34d', fontSize: '0.875rem', lineHeight: '1.5' }}>{advisoryDetails.whenToConsultExpert}</p>
              </div>
            )}

            {/* Source Reference Attribution */}
            {advisoryDetails.source && (
              <div style={{
                borderTop: '1px solid var(--border-medium)',
                paddingTop: '0.85rem',
                fontSize: '0.825rem',
                color: '#94a3b8',
                display: 'flex',
                justifyContent: 'space-between',
                flexWrap: 'wrap',
                gap: '0.5rem',
              }}>
                <div>
                  <strong style={{ color: '#cbd5e1' }}>{t('sourceAttribution')}:</strong> {advisoryDetails.source.title} &bull; {advisoryDetails.source.organization}
                </div>
                {advisoryDetails.source.url && (
                  <a
                    href={advisoryDetails.source.url}
                    target="_blank"
                    rel="noopener noreferrer"
                    style={{ display: 'inline-flex', alignItems: 'center', gap: '0.25rem', fontWeight: 600, color: '#4ade80' }}
                  >
                    View Official Publication <ExternalLink size={13} />
                  </a>
                )}
              </div>
            )}
          </div>
        </div>
      )}
    </PageContainer>
  );
};

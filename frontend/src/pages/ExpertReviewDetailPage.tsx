import React, { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { useLanguage } from '../context/LanguageContext';
import { reviewApi, scanApi } from '../services/api';
import { ReviewCase, ScanResponse, ApiError } from '../types';
import { StatusBadge } from '../components/common/StatusBadge';
import { PageContainer } from '../components/layout';
import {
  ArrowLeft,
  CheckCircle2,
  AlertTriangle,
  ClipboardCheck,
  Eye,
  Save,
  Clock,
  User,
  ShieldCheck,
} from 'lucide-react';

const DISEASE_OPTIONS = [
  { value: 'bacterial_blight', label: 'Bacterial Blight (Telya / तेल्या)' },
  { value: 'anthracnose', label: 'Anthracnose (काळे ठिपके)' },
  { value: 'cercospora', label: 'Cercospora (करपा)' },
  { value: 'alternaria', label: 'Alternaria Fruit Spot (अल्टरनेरिया)' },
  { value: 'healthy', label: 'Healthy Pomegranate (निरोगी)' },
];

export const ExpertReviewDetailPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const { language, t } = useLanguage();

  const [review, setReview] = useState<ReviewCase | null>(null);
  const [scan, setScan] = useState<ScanResponse | null>(null);
  const [imageBlobUrl, setImageBlobUrl] = useState<string | null>(null);

  // Form states
  const [status, setStatus] = useState<'APPROVED' | 'CORRECTED' | 'REJECTED'>('APPROVED');
  const [verifiedClass, setVerifiedClass] = useState<string>('bacterial_blight');
  const [comments, setComments] = useState<string>('');
  const [severityGrade, setSeverityGrade] = useState<string>('');
  const [affectedPct, setAffectedPct] = useState<string>('');
  const [selectedRegions, setSelectedRegions] = useState<string[]>([]);

  const [loading, setLoading] = useState<boolean>(true);
  const [submitting, setSubmitting] = useState<boolean>(false);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const fetchReviewDetails = async () => {
    if (!id) return;
    setLoading(true);
    setErrorMsg(null);
    try {
      const revData = await reviewApi.getReviewById(Number(id));
      setReview(revData);
      setStatus(revData.reviewStatus === 'PENDING' ? 'APPROVED' : (revData.reviewStatus as 'APPROVED' | 'CORRECTED' | 'REJECTED'));
      setVerifiedClass(revData.verifiedDiseaseClass || revData.originalPredictedClass || 'bacterial_blight');
      setComments(revData.expertComments || '');
      if (revData.severityGrade) {
        setSeverityGrade(revData.severityGrade);
      }
      if (revData.estimatedAffectedPercentage !== undefined && revData.estimatedAffectedPercentage !== null) {
        setAffectedPct(String(revData.estimatedAffectedPercentage));
      }
      if (revData.affectedRegions) {
        setSelectedRegions(revData.affectedRegions.split(',').map((s) => s.trim()).filter(Boolean));
      }

      // Load associated scan
      try {
        const scanData = await scanApi.getScanById(revData.scanId);
        setScan(scanData);

        // Fetch image blob
        const blobUrl = await scanApi.fetchScanImageBlob(revData.scanId);
        setImageBlobUrl(blobUrl);
      } catch {
        // Non-fatal
      }
    } catch (err: unknown) {
      const apiErr = err as ApiError;
      setErrorMsg(apiErr.message || 'Could not load review case details.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchReviewDetails();
  }, [id]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!review || submitting) return;

    setSubmitting(true);
    setErrorMsg(null);
    setSuccessMsg(null);
    try {
      const pctNumber = affectedPct ? parseFloat(affectedPct) : undefined;
      const payload: {
        reviewStatus: 'APPROVED' | 'CORRECTED' | 'REJECTED';
        verifiedDiseaseClass: string;
        expertComments?: string;
        severityGrade?: string;
        estimatedAffectedPercentage?: number;
        affectedRegions?: string;
      } = {
        reviewStatus: status,
        verifiedDiseaseClass: verifiedClass,
        expertComments: comments.trim() || undefined,
      };
      if (severityGrade) {
        payload.severityGrade = severityGrade;
      }
      if (pctNumber !== undefined && !isNaN(pctNumber)) {
        payload.estimatedAffectedPercentage = pctNumber;
      }
      if (selectedRegions.length > 0) {
        payload.affectedRegions = selectedRegions.join(', ');
      }

      const updated = await reviewApi.updateReview(review.reviewId, payload);
      setReview(updated);
      setSuccessMsg(
        language === 'mr'
          ? 'कृषी तज्ज्ञ पुनरावलोकन यशस्वीरीत्या जतन केले गेले!'
          : 'Expert review case has been successfully verified and saved!'
      );
    } catch (err: unknown) {
      const apiErr = err as ApiError;
      setErrorMsg(apiErr.message || 'Failed to update review record.');
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) {
    return (
      <PageContainer>
        <div style={{ padding: '4rem 1rem', textAlign: 'center' }}>
          <div style={{
            width: '40px',
            height: '40px',
            border: '4px solid var(--neutral-200)',
            borderTop: '4px solid var(--primary)',
            borderRadius: '50%',
            animation: 'spin 1s linear infinite',
            margin: '0 auto 1rem',
          }} />
          <span>Loading case details...</span>
        </div>
      </PageContainer>
    );
  }

  if (errorMsg && !review) {
    return (
      <PageContainer>
        <div className="alert alert-danger" style={{ marginBottom: '1.5rem' }}>{errorMsg}</div>
        <Link to="/expert/reviews" className="btn btn-secondary">
          <ArrowLeft size={16} /> Back to Review Queue
        </Link>
      </PageContainer>
    );
  }

  return (
    <PageContainer maxWidth={980}>
      <div style={{ marginBottom: '1.5rem' }}>
        <Link to="/expert/reviews" className="btn btn-secondary" style={{ padding: '0.45rem 0.85rem', fontSize: '0.85rem' }}>
          <ArrowLeft size={16} /> Back to Review Queue
        </Link>
      </div>

      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1.5rem', flexWrap: 'wrap', gap: '1rem' }}>
        <div>
          <h1 style={{ fontSize: '1.85rem', marginBottom: '0.35rem' }}>
            Expert Triage: Review #{review?.reviewId}
          </h1>
          <div style={{ fontSize: '0.9rem', color: 'var(--neutral-600)' }}>
            Associated with{' '}
            <Link to={`/scans/${review?.scanId}`} style={{ fontWeight: 600, color: 'var(--accent)' }}>
              Scan Record #{review?.scanId}
            </Link>
          </div>
        </div>
        <StatusBadge status={review?.reviewStatus || 'PENDING'} />
      </div>

      {successMsg && (
        <div className="alert alert-success" style={{ marginBottom: '1.5rem' }}>
          <CheckCircle2 size={18} />
          <span>{successMsg}</span>
        </div>
      )}

      {errorMsg && (
        <div className="alert alert-danger" style={{ marginBottom: '1.5rem' }}>
          <AlertTriangle size={18} />
          <span>{errorMsg}</span>
        </div>
      )}

      <div className="grid grid-cols-2" style={{ marginBottom: '2rem' }}>
        {/* Left: Original Scan Image & Screening Assessment */}
        <div className="card">
          <h3 style={{ fontSize: '1.1rem', marginBottom: '1rem', display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
            <Eye size={18} /> Field Sample &amp; Screening
          </h3>

          <div style={{
            backgroundColor: 'var(--neutral-100)',
            borderRadius: '8px',
            overflow: 'hidden',
            minHeight: '240px',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            marginBottom: '1rem',
          }}>
            {imageBlobUrl ? (
              <img src={imageBlobUrl} alt="Sample" style={{ width: '100%', maxHeight: '280px', objectFit: 'contain' }} />
            ) : (
              <div style={{ color: 'var(--neutral-500)', fontSize: '0.85rem' }}>
                Image securely stored on server
              </div>
            )}
          </div>

          <div style={{ backgroundColor: 'var(--neutral-50)', padding: '0.85rem', borderRadius: '8px', fontSize: '0.875rem' }}>
            <div style={{ marginBottom: '0.4rem' }}>
              Initial Assessment: <strong>{t(review?.originalPredictedClass || 'healthy')}</strong>
            </div>
            <div style={{ marginBottom: '0.4rem' }}>
              Multi-Check Status:{' '}
              <strong>{review?.modelsAgreed ? 'Consistent (Agreed)' : 'Discrepancy Flagged'}</strong>
            </div>
            <div style={{ color: 'var(--warning)', fontWeight: 600 }}>
              Flag Reason: {review?.uncertaintyReason || 'Uncertainty threshold exceeded'}
            </div>
          </div>
        </div>

        {/* Right: Expert Agronomist Verification Form */}
        <div className="card">
          <h3 style={{ fontSize: '1.1rem', marginBottom: '1.25rem', display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
            <ClipboardCheck size={18} color="var(--primary)" /> Agronomic Verification
          </h3>

          <form onSubmit={handleSubmit}>
            <div className="form-group">
              <label className="form-label">Review Status Determination *</label>
              <div style={{ display: 'flex', gap: '0.75rem', marginTop: '0.5rem' }}>
                <label style={{ display: 'flex', alignItems: 'center', gap: '0.35rem', cursor: 'pointer', fontSize: '0.9rem' }}>
                  <input
                    type="radio"
                    name="reviewStatus"
                    value="APPROVED"
                    checked={status === 'APPROVED'}
                    onChange={() => setStatus('APPROVED')}
                  />
                  <span>Approved</span>
                </label>
                <label style={{ display: 'flex', alignItems: 'center', gap: '0.35rem', cursor: 'pointer', fontSize: '0.9rem' }}>
                  <input
                    type="radio"
                    name="reviewStatus"
                    value="CORRECTED"
                    checked={status === 'CORRECTED'}
                    onChange={() => setStatus('CORRECTED')}
                  />
                  <span>Corrected</span>
                </label>
                <label style={{ display: 'flex', alignItems: 'center', gap: '0.35rem', cursor: 'pointer', fontSize: '0.9rem' }}>
                  <input
                    type="radio"
                    name="reviewStatus"
                    value="REJECTED"
                    checked={status === 'REJECTED'}
                    onChange={() => setStatus('REJECTED')}
                  />
                  <span>Rejected</span>
                </label>
              </div>
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="diseaseSelect">
                Verified Disease Class *
              </label>
              <select
                id="diseaseSelect"
                className="form-select"
                value={verifiedClass}
                onChange={(e) => setVerifiedClass(e.target.value)}
                required
              >
                {DISEASE_OPTIONS.map((opt) => (
                  <option key={opt.value} value={opt.value}>
                    {opt.label}
                  </option>
                ))}
              </select>
            </div>

            {/* Manual Severity Estimation Section */}
            <div style={{
              backgroundColor: 'rgba(16, 46, 27, 0.45)',
              border: '1px solid var(--border-medium)',
              borderRadius: '8px',
              padding: '1rem',
              marginBottom: '1.25rem',
            }}>
              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: '0.5rem', flexWrap: 'wrap', gap: '0.5rem' }}>
                <strong style={{ fontSize: '0.95rem', color: '#f8fafc' }}>
                  Manual Severity Estimation (Agronomist Protocol)
                </strong>
                <span className="pill-badge pill-amber">Expert Triage</span>
              </div>
              <p style={{ fontSize: '0.785rem', color: '#cbd5e1', marginBottom: '0.75rem', lineHeight: '1.5' }}>
                Automated pixel segmentation is unavailable. Record human visual estimation of visibly damaged tissue. (Note: Disease identity is verified by symptom morphology, never inferred from lesion area alone).
              </p>

              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '0.75rem', marginBottom: '0.75rem' }}>
                <div>
                  <label className="form-label" style={{ fontSize: '0.8rem' }}>Visual Severity Grade</label>
                  <select
                    className="form-select"
                    style={{ fontSize: '0.85rem' }}
                    value={severityGrade}
                    onChange={(e) => setSeverityGrade(e.target.value)}
                  >
                    <option value="">-- Select Grade (Optional) --</option>
                    <option value="HEALTHY">HEALTHY (0% - Clean Foliage/Rind)</option>
                    <option value="MILD">MILD (&lt; 10% localized spotting)</option>
                    <option value="MODERATE">MODERATE (10% - 25% necrosis)</option>
                    <option value="SEVERE">SEVERE (25% - 50% blighting/cracking)</option>
                    <option value="CRITICAL">CRITICAL (&gt; 50% severe aril rot/mummification)</option>
                  </select>
                </div>
                <div>
                  <label className="form-label" style={{ fontSize: '0.8rem' }}>Estimated Damaged Area (%)</label>
                  <input
                    type="number"
                    min="0"
                    max="100"
                    step="0.5"
                    className="form-input"
                    style={{ fontSize: '0.85rem' }}
                    placeholder="e.g. 15.0"
                    value={affectedPct}
                    onChange={(e) => setAffectedPct(e.target.value)}
                  />
                </div>
              </div>

              <div>
                <label className="form-label" style={{ fontSize: '0.8rem', marginBottom: '0.35rem' }}>Visibly Damaged Quadrants / Regions</label>
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: '0.4rem', fontSize: '0.8rem', color: '#cbd5e1' }}>
                  {[
                    'Upper Foliage / Canopy',
                    'Lower Leaf Underside',
                    'Fruit Calyx / Crown',
                    'Fruit Cheek / Lateral Rind',
                    'Stem-End Attachment',
                    'Twig / Branch Cankers',
                  ].map((region) => (
                    <label key={region} style={{ display: 'flex', alignItems: 'center', gap: '0.35rem', cursor: 'pointer' }}>
                      <input
                        type="checkbox"
                        checked={selectedRegions.includes(region)}
                        onChange={(e) => {
                          if (e.target.checked) {
                            setSelectedRegions([...selectedRegions, region]);
                          } else {
                            setSelectedRegions(selectedRegions.filter((r) => r !== region));
                          }
                        }}
                      />
                      <span>{region}</span>
                    </label>
                  ))}
                </div>
              </div>
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="comments">
                Agronomic Field Notes & Observations
              </label>
              <textarea
                id="comments"
                className="form-textarea"
                rows={4}
                placeholder="Record leaf/rind lesion morphology, secondary pathogen signs, or orchard management guidance..."
                value={comments}
                onChange={(e) => setComments(e.target.value)}
              />
            </div>

            <button
              type="submit"
              className="btn btn-primary"
              style={{ width: '100%', padding: '0.75rem' }}
              disabled={submitting}
            >
              <Save size={18} /> {submitting ? 'Saving Review...' : 'Commit Expert Verification'}
            </button>
          </form>

          {review?.expertName && (
            <div style={{ marginTop: '1.25rem', paddingTop: '1rem', borderTop: '1px solid var(--neutral-200)', fontSize: '0.8rem', color: 'var(--neutral-500)' }}>
              Last reviewed by <strong>{review.expertName}</strong> at {review.reviewedAt ? new Date(review.reviewedAt).toLocaleString() : 'N/A'}
            </div>
          )}
        </div>
      </div>
    </PageContainer>
  );
};

import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useLanguage } from '../context/LanguageContext';
import { reviewApi } from '../services/api';
import { ReviewCase, ApiError } from '../types';
import { StatusBadge } from '../components/common/StatusBadge';
import { PageContainer, DashboardHero } from '../components/layout';
import {
  ClipboardCheck,
  Filter,
  CheckCircle,
  AlertTriangle,
  ArrowRight,
  Clock,
  UserCheck,
  AlertCircle,
} from 'lucide-react';

export const ExpertReviewQueuePage: React.FC = () => {
  const { language, t } = useLanguage();

  const [reviews, setReviews] = useState<ReviewCase[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [statusFilter, setStatusFilter] = useState<string>('ALL');

  const fetchReviews = async () => {
    setLoading(true);
    setErrorMsg(null);
    try {
      const data = await reviewApi.getReviews(statusFilter === 'ALL' ? undefined : statusFilter);
      setReviews(data);
    } catch (err: unknown) {
      const apiErr = err as ApiError;
      setErrorMsg(apiErr.message || 'Could not load expert review queue.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchReviews();
  }, [statusFilter]);

  return (
    <PageContainer>
      <DashboardHero
        badgeLabel="Human-in-the-Loop Diagnostic Triage"
        badgeDotColor="#fbbf24"
        badgeTextColor="#fbbf24"
        title={t('expertReview')}
        subtitle={
          language === 'mr'
            ? 'अनिश्चितता किंवा मॉडेल विसंगतीमुळे चिन्हांकित झालेल्या नमुन्यांचे कृषी तज्ज्ञ पुनरावलोकन'
            : 'Agronomist verification queue for flagged predictions and model disagreements'
        }
        action={
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
            <Filter size={16} color="var(--neutral-400)" />
            <select
              className="form-select"
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              style={{ width: 'auto' }}
            >
              <option value="ALL">All Review Statuses</option>
              <option value="PENDING">Pending Triage</option>
              <option value="APPROVED">Verified Approved</option>
              <option value="CORRECTED">Expert Corrected</option>
              <option value="REJECTED">Rejected</option>
            </select>
          </div>
        }
      />

      {errorMsg && (
        <div className="alert alert-danger" style={{ marginBottom: '1.5rem' }}>
          <AlertCircle size={20} />
          <span>{errorMsg}</span>
        </div>
      )}

      {/* Review Cases Table */}
      <div className="card" style={{ padding: 0, overflow: 'hidden' }}>
        {loading ? (
          <div style={{ padding: '3.5rem', textAlign: 'center', color: 'var(--neutral-500)' }}>
            <div style={{
              width: '36px',
              height: '36px',
              border: '3px solid var(--neutral-200)',
              borderTop: '3px solid var(--primary)',
              borderRadius: '50%',
              animation: 'spin 1s linear infinite',
              margin: '0 auto 0.75rem',
            }} />
            <span>Loading review cases...</span>
          </div>
        ) : reviews.length === 0 ? (
          <div style={{ padding: '3.5rem 1rem', textAlign: 'center' }}>
            <CheckCircle size={48} color="var(--success)" style={{ margin: '0 auto 1rem' }} />
            <h3 style={{ fontSize: '1.2rem', marginBottom: '0.4rem', color: 'var(--neutral-800)' }}>
              Queue Clear
            </h3>
            <p style={{ color: 'var(--neutral-500)', fontSize: '0.9rem' }}>
              No cases matching the selected filter currently require triage.
            </p>
          </div>
        ) : (
          <div style={{ overflowX: 'auto' }}>
            <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left', fontSize: '0.9rem' }}>
              <thead>
                <tr style={{ backgroundColor: 'var(--neutral-100)', borderBottom: '2px solid var(--neutral-200)', color: 'var(--neutral-700)' }}>
                  <th style={{ padding: '1rem' }}>Review ID</th>
                  <th style={{ padding: '1rem' }}>Scan ID</th>
                  <th style={{ padding: '1rem' }}>Initial Screening Assessment</th>
                  <th style={{ padding: '1rem' }}>Verified Class</th>
                  <th style={{ padding: '1rem' }}>Flag Reason</th>
                  <th style={{ padding: '1rem' }}>Status</th>
                  <th style={{ padding: '1rem', textAlign: 'right' }}>Action</th>
                </tr>
              </thead>
              <tbody>
                {reviews.map((rev) => (
                  <tr key={rev.reviewId} style={{ borderBottom: '1px solid var(--neutral-200)' }}>
                    <td style={{ padding: '1rem', fontWeight: 700, color: 'var(--neutral-800)' }}>
                      #{rev.reviewId}
                    </td>
                    <td style={{ padding: '1rem' }}>
                      <Link to={`/scans/${rev.scanId}`} style={{ color: 'var(--accent)', fontWeight: 600 }}>
                        Scan #{rev.scanId}
                      </Link>
                    </td>
                    <td style={{ padding: '1rem', fontWeight: 600, color: 'var(--primary-dark)' }}>
                      {t(rev.originalPredictedClass || 'healthy')}
                    </td>
                    <td style={{ padding: '1rem', fontWeight: 600, color: 'var(--neutral-900)' }}>
                      {rev.verifiedDiseaseClass ? t(rev.verifiedDiseaseClass) : '—'}
                    </td>
                    <td style={{ padding: '1rem', color: 'var(--neutral-600)', maxWidth: '240px', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                      {rev.uncertaintyReason || 'Automated uncertainty flag'}
                    </td>
                    <td style={{ padding: '1rem' }}>
                      <StatusBadge status={rev.reviewStatus} />
                    </td>
                    <td style={{ padding: '1rem', textAlign: 'right' }}>
                      <Link
                        to={`/expert/reviews/${rev.reviewId}`}
                        className="btn btn-primary"
                        style={{ padding: '0.4rem 0.85rem', fontSize: '0.825rem' }}
                      >
                        Inspect & Verify <ArrowRight size={14} />
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </PageContainer>
  );
};

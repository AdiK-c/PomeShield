import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useLanguage } from '../context/LanguageContext';
import { reviewApi } from '../services/api';
import { ReviewCase, ApiError } from '../types';
import { StatusBadge } from '../components/common/StatusBadge';
import { PageContainer } from '../components/layout';
import { getActiveDemoRole } from '../utils/demoMode';
import {
  PageHeader,
  ContentCard,
  DataTable,
} from '../components/dashboard';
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

  const [reviews, setReviews] = useState<ReviewCase[]>(() => {
    if (getActiveDemoRole() === 'expert') {
      return [
        {
          reviewId: 42,
          scanId: 189,
          originalPredictedClass: 'bacterial_blight',
          reviewStatus: 'PENDING',
          uncertaintyReason: 'Discrepancy: Dual-model margin disparity between XGBoost and Ridge',
          modelsAgreed: false,
        },
        {
          reviewId: 41,
          scanId: 185,
          originalPredictedClass: 'cercospora',
          reviewStatus: 'PENDING',
          uncertaintyReason: 'Low Confidence: Primary class probability 72.4% below 80% threshold',
          modelsAgreed: true,
        },
        {
          reviewId: 39,
          scanId: 172,
          originalPredictedClass: 'anthracnose',
          verifiedDiseaseClass: 'anthracnose',
          reviewStatus: 'APPROVED',
          expertComments: 'Confirmed Colletotrichum gloeosporioides lesion pattern.',
          expertName: 'Dr. V. K. Sharma',
          modelsAgreed: true,
        },
      ];
    }
    return [];
  });

  const [loading, setLoading] = useState<boolean>(() => {
    if (getActiveDemoRole() === 'expert') return false;
    return true;
  });
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [statusFilter, setStatusFilter] = useState<string>('ALL');

  const fetchReviews = async () => {
    const isDemo = getActiveDemoRole() === 'expert';
    if (!isDemo) {
      setLoading(true);
    }
    setErrorMsg(null);
    try {
      const data = await reviewApi.getReviews(statusFilter === 'ALL' ? undefined : statusFilter);
      if (data && data.length > 0) {
        setReviews(data);
      }
    } catch (err: unknown) {
      if (!isDemo) {
        const apiErr = err as ApiError;
        setErrorMsg(apiErr.message || 'Could not load expert review queue.');
      }
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchReviews();
  }, [statusFilter]);

  return (
    <PageContainer>
      <PageHeader
        badgeLabel="Human-in-the-Loop Diagnostic Triage"
        badgeDotColor="#E7A94B"
        badgeTextColor="#E7A94B"
        icon={ClipboardCheck}
        title={t('expertReview')}
        subtitle={
          language === 'mr'
            ? 'अनिश्चितता किंवा मॉडेल विसंगतीमुळे चिन्हांकित झालेल्या नमुन्यांचे कृषी तज्ज्ञ पुनरावलोकन'
            : 'Agronomist verification queue for flagged predictions and model disagreements'
        }
        actions={
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
            <Filter size={16} color="var(--color-cream)" />
            <select
              className="form-select"
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              style={{ width: 'auto', backgroundColor: '#FFFFFF', color: 'var(--color-text)' }}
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

      {/* Review Cases Table using ContentCard & DataTable */}
      <ContentCard title="Case Triage Queue" icon={ClipboardCheck}>
        <DataTable
          loading={loading}
          data={reviews}
          keyExtractor={(rev) => rev.reviewId}
          emptyTitle="Queue Clear"
          emptyDescription="No cases matching the selected filter currently require triage."
          columns={[
            {
              header: 'Case #',
              width: '80px',
              render: (rev) => <span style={{ fontWeight: 700, color: 'var(--color-forest)' }}>#{rev.reviewId}</span>,
            },
            {
              header: 'Scan #',
              width: '90px',
              render: (rev) => (
                <Link to={`/scans/${rev.scanId}`} style={{ color: 'var(--color-forest)', fontWeight: 600 }}>
                  Scan #{rev.scanId}
                </Link>
              ),
            },
            {
              header: 'Initial Diagnosis',
              width: '150px',
              render: (rev) => (
                <span style={{ fontWeight: 600, color: 'var(--color-text)' }}>
                  {t(rev.originalPredictedClass || 'healthy')}
                </span>
              ),
            },
            {
              header: 'Verified Class',
              width: '130px',
              render: (rev) => (
                <span style={{ fontWeight: 600, color: 'var(--color-forest)' }}>
                  {rev.verifiedDiseaseClass ? t(rev.verifiedDiseaseClass) : '—'}
                </span>
              ),
            },
            {
              header: 'Triage Reason',
              render: (rev) => (
                <span style={{ color: 'var(--color-text-muted)', fontSize: '0.8rem', lineHeight: 1.35, display: 'block' }}>
                  {rev.uncertaintyReason || 'Automated uncertainty flag'}
                </span>
              ),
            },
            {
              header: 'Status',
              width: '120px',
              render: (rev) => <StatusBadge status={rev.reviewStatus} />,
            },
            {
              header: 'Action',
              align: 'right',
              width: '160px',
              render: (rev) => (
                <Link
                  to={`/expert/reviews/${rev.reviewId}`}
                  className="btn btn-sm btn-primary"
                  style={{ padding: '0.4rem 0.85rem', fontSize: '0.825rem', whiteSpace: 'nowrap' }}
                >
                  Inspect & Verify <ArrowRight size={14} />
                </Link>
              ),
            },
          ]}
        />
      </ContentCard>
    </PageContainer>
  );
};

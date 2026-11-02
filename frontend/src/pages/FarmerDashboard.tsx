import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';
import { scanApi } from '../services/api';
import { ScanResponse, ApiError } from '../types';
import { StatusBadge } from '../components/common/StatusBadge';
import { PageContainer } from '../components/layout';
import { getActiveDemoRole } from '../utils/demoMode';
import {
  PageHeader,
  StatCard,
  ContentCard,
  DataTable,
} from '../components/dashboard';
import {
  Scan,
  History,
  AlertTriangle,
  CheckCircle2,
  Calendar,
  ArrowRight,
  TrendingUp,
  FileText,
  AlertCircle,
  PlusCircle,
  Activity,
  Sparkles,
  ShoppingBag,
  BookOpen,
  Sprout,
  Sun,
  Droplets,
  ShieldCheck,
} from 'lucide-react';

export const FarmerDashboard: React.FC = () => {
  const { user } = useAuth();
  const { language, t } = useLanguage();

  const [scans, setScans] = useState<ScanResponse[]>(() => {
    if (getActiveDemoRole() === 'farmer') {
      return [
        {
          scanId: 189,
          status: 'COMPLETED',
          organType: 'LEAF',
          scannedAt: '2026-11-01T10:30:00Z',
          predictions: {
            finalDiagnosis: 'bacterial_blight',
            decisionStatus: 'PREDICTION_ACCEPTED',
            xgboostConfidence: 0.942,
            ridgeConfidence: 0.925,
            modelsAgreed: true,
          },
        },
        {
          scanId: 188,
          status: 'COMPLETED',
          organType: 'LEAF',
          scannedAt: '2026-10-30T14:15:00Z',
          predictions: {
            finalDiagnosis: 'healthy',
            decisionStatus: 'PREDICTION_ACCEPTED',
            xgboostConfidence: 0.981,
            ridgeConfidence: 0.975,
            modelsAgreed: true,
          },
        },
        {
          scanId: 185,
          status: 'COMPLETED',
          organType: 'LEAF',
          scannedAt: '2026-10-28T09:45:00Z',
          predictions: {
            finalDiagnosis: 'cercospora',
            decisionStatus: 'REVIEW_REQUIRED',
            xgboostConfidence: 0.724,
            ridgeConfidence: 0.690,
            modelsAgreed: true,
          },
        },
      ];
    }
    return [];
  });

  const [loading, setLoading] = useState<boolean>(() => {
    if (getActiveDemoRole() === 'farmer') return false;
    return true;
  });
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  useEffect(() => {
    const fetchDashboardData = async () => {
      const isDemo = getActiveDemoRole() === 'farmer';
      if (!isDemo) {
        setLoading(true);
      }
      setErrorMsg(null);
      try {
        const data = await scanApi.getScans(true);
        if (data && data.length > 0) {
          setScans(data);
        }
      } catch (err: unknown) {
        if (!isDemo) {
          const apiErr = err as ApiError;
          setErrorMsg(apiErr.message || 'Could not load scans history.');
        }
      } finally {
        setLoading(false);
      }
    };

    fetchDashboardData();
  }, []);

  // Compute metrics from actual fetched scans
  const totalScans = scans.length;
  const reviewRequiredCount = scans.filter((s) => s.predictions?.reviewRequired).length;
  const acceptedCount = scans.filter((s) => s.predictions?.decisionStatus === 'PREDICTION_ACCEPTED').length;
  const healthyCount = scans.filter((s) => s.predictions?.finalDiagnosis?.toLowerCase().includes('healthy')).length;
  const mostRecentScan = scans.length > 0 ? scans[0] : null;

  return (
    <PageContainer>
      {/* Welcome Banner using Shared PageHeader */}
      <PageHeader
        badgeLabel={language === 'mr' ? 'शेतकरी डॅशबोर्ड' : 'Farmer Dashboard'}
        badgeDotColor="#8EAD67"
        badgeTextColor="#B4CE93"
        title={`${language === 'mr' ? 'नमस्कार, ' : 'Welcome, '} ${user?.fullName || user?.username}!`}
        subtitle={
          language === 'mr'
            ? 'आपल्या डाळिंब बागेचे रोग निदान, पीक आरोग्य आणि प्रमाणित कृषी सल्ला व्यवस्थापन.'
            : 'Monitor your pomegranate orchard crop health, review AI diagnostic evaluations, and access verified agronomic advisories.'
        }
        actions={
          <div style={{ display: 'flex', gap: '0.75rem', flexWrap: 'wrap' }}>
            <Link
              to="/scan"
              className="btn btn-gold"
              style={{ padding: '0.75rem 1.4rem' }}
            >
              <Sparkles size={18} />
              <span>{t('newScan')}</span>
              <ArrowRight size={16} />
            </Link>
            <Link
              to="/marketplace"
              className="btn btn-secondary"
              style={{ padding: '0.75rem 1.25rem', backgroundColor: '#FFFFFF' }}
            >
              <ShoppingBag size={18} />
              <span>{language === 'mr' ? 'बाजारपेठ' : 'Supplies'}</span>
            </Link>
          </div>
        }
      />

      {errorMsg && (
        <div className="alert alert-danger" style={{ marginBottom: '1.5rem' }}>
          <AlertCircle size={18} />
          <span>{errorMsg}</span>
        </div>
      )}

      {/* Actual Metrics Grid using Shared StatCards (Strictly 4 summary cards per row on desktop) */}
      <div
        style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(240px, 1fr))',
          gap: '1.25rem',
          marginBottom: '2rem',
        }}
      >
        <StatCard
          label={language === 'mr' ? 'एकूण स्कॅन संख्या' : 'Total Field Scans'}
          value={totalScans}
          icon={TrendingUp}
          colorTheme="forest"
          loading={loading}
          subtext="Recorded field samples"
        />

        <StatCard
          label={language === 'mr' ? 'स्वीकृत अचूक निदान' : 'Accepted Diagnoses'}
          value={acceptedCount}
          icon={CheckCircle2}
          colorTheme="emerald"
          loading={loading}
          subtext="High-confidence predictions"
        />

        <StatCard
          label={language === 'mr' ? 'तज्ज्ञ पुनरावलोकन' : 'Review Required'}
          value={reviewRequiredCount}
          icon={AlertTriangle}
          colorTheme="amber"
          loading={loading}
          subtext="Flagged for agronomist review"
        />

        <StatCard
          label={language === 'mr' ? 'निरोगी नमुने' : 'Healthy Samples'}
          value={healthyCount}
          icon={Sprout}
          colorTheme="info"
          loading={loading}
          subtext="Disease-free crop foliage"
        />
      </div>

      {/* Orchard Context & Seasonal Recommendation using Shared ContentCard */}
      <div
        style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))',
          gap: '1.5rem',
          marginBottom: '2rem',
        }}
      >
        {/* Farm Profile Card */}
        <ContentCard
          title={language === 'mr' ? 'माझी डाळिंब बाग' : 'Orchard Overview'}
          icon={Sprout}
        >
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(2, 1fr)', gap: '1rem', fontSize: '0.875rem' }}>
            <div style={{ padding: '0.75rem', background: 'var(--color-surface)', borderRadius: '8px' }}>
              <div style={{ fontSize: '0.75rem', color: 'var(--color-text-muted)' }}>
                {language === 'mr' ? 'पीक प्रकार' : 'Crop & Variety'}
              </div>
              <div style={{ fontWeight: 700, color: 'var(--color-forest)' }}>
                Punica granatum (Bhagwa)
              </div>
            </div>
            <div style={{ padding: '0.75rem', background: 'var(--color-surface)', borderRadius: '8px' }}>
              <div style={{ fontSize: '0.75rem', color: 'var(--color-text-muted)' }}>
                {language === 'mr' ? 'सध्याचा बहार' : 'Active Bahar'}
              </div>
              <div style={{ fontWeight: 700, color: 'var(--color-forest)' }}>
                Mrig / Hasta Bahar
              </div>
            </div>
            <div style={{ padding: '0.75rem', background: 'var(--color-surface)', borderRadius: '8px' }}>
              <div style={{ fontSize: '0.75rem', color: 'var(--color-text-muted)' }}>
                {language === 'mr' ? 'सल्लागार संदर्भ' : 'Advisory Standard'}
              </div>
              <div style={{ fontWeight: 700, color: 'var(--color-forest)' }}>
                ICAR-NRCP Solapur
              </div>
            </div>
            <div style={{ padding: '0.75rem', background: 'var(--color-surface)', borderRadius: '8px' }}>
              <div style={{ fontSize: '0.75rem', color: 'var(--color-text-muted)' }}>
                {language === 'mr' ? 'खाते स्थिती' : 'Account Status'}
              </div>
              <div style={{ fontWeight: 700, color: 'var(--success-text)', display: 'flex', alignItems: 'center', gap: '0.3rem' }}>
                <ShieldCheck size={14} /> Active Grower
              </div>
            </div>
          </div>
        </ContentCard>

        {/* Seasonal Farming Tips */}
        <ContentCard
          title={language === 'mr' ? 'महत्त्वाच्या शेती सूचना' : 'Orchard Management Tips'}
          icon={Sun}
          actions={
            <Link to="/advisory" className="btn btn-sm btn-outline-emerald">
              <BookOpen size={14} />
              <span>{language === 'mr' ? 'सल्लागार ग्रंथालय' : 'Read Advisory'}</span>
            </Link>
          }
        >
          <p style={{ fontSize: '0.875rem', color: 'var(--color-text-muted)', lineHeight: 1.6, marginBottom: '1rem' }}>
            {language === 'mr'
              ? 'ढगाळ हवामानात पानांवर तेलकट डाग आढळल्यास तात्काळ १% बोर्डो मिश्रण किंवा कॉपर ऑक्सिक्लोराईड (२.५ ग्रॅम/लिटर) फवारणी करा.'
              : 'During overcast and humid conditions, inspect leaves for water-soaked lesions. Apply Bordeaux mixture (1%) or Copper Oxychloride 50 WP proactively to prevent bacterial blight.'}
          </p>
          <div style={{ display: 'flex', gap: '0.75rem', fontSize: '0.8rem', color: 'var(--color-text-subtle)' }}>
            <span>Recommended Scouting: Weekly</span>
            <span>&bull;</span>
            <span>Fungicide Class: CIB&RC Registered</span>
          </div>
        </ContentCard>
      </div>

      {/* Most Recent Scan Highlight Box using ContentCard */}
      {mostRecentScan && (
        <ContentCard
          title={language === 'mr' ? 'सर्वात अलीकडील निदान नमुना' : 'Most Recent Diagnostic Assessment'}
          icon={Activity}
          badge={<StatusBadge status={mostRecentScan.predictions?.decisionStatus || 'PENDING'} />}
          style={{ marginBottom: '2rem', borderLeft: '5px solid var(--color-forest)' }}
          actions={
            <Link to={`/scans/${mostRecentScan.scanId}`} className="btn btn-secondary">
              <span>{t('viewDetails')}</span>
              <ArrowRight size={15} />
            </Link>
          }
        >
          <div>
            <div style={{ fontSize: '0.8125rem', color: 'var(--color-text-muted)', marginBottom: '0.2rem' }}>
              {language === 'mr' ? 'रोग निदान:' : 'Diagnosis:'}
            </div>
            <div style={{ fontSize: '1.45rem', fontWeight: 800, color: 'var(--color-forest)' }}>
              {t(mostRecentScan.predictions?.finalDiagnosis || 'healthy')}
            </div>
            <div style={{ fontSize: '0.85rem', color: 'var(--color-text-muted)', marginTop: '0.35rem' }}>
              {language === 'mr' ? 'अंदाज विश्वासार्हता: ' : 'Prediction Confidence: '}
              <strong style={{ color: 'var(--success-text)' }}>
                {mostRecentScan.predictions?.xgboostConfidence
                  ? `${(mostRecentScan.predictions.xgboostConfidence * 100).toFixed(1)}%`
                  : 'N/A'}
              </strong>
            </div>
          </div>
        </ContentCard>
      )}

      {/* Recent Scans Table using ContentCard + DataTable */}
      <ContentCard
        title={t('scanHistory')}
        icon={History}
        actions={
          <Link
            to="/history"
            style={{
              fontSize: '0.875rem',
              fontWeight: 600,
              color: 'var(--color-forest)',
              display: 'flex',
              alignItems: 'center',
              gap: '0.3rem',
            }}
          >
            <span>{language === 'mr' ? 'सर्व स्कॅन पहा' : 'View Full History'}</span>
            <ArrowRight size={14} />
          </Link>
        }
      >
        <DataTable
          loading={loading}
          data={scans.slice(0, 5)}
          keyExtractor={(scan) => scan.scanId}
          emptyTitle={language === 'mr' ? 'कोणतेही मागील स्कॅन आढळले नाहीत' : 'No Scans Yet'}
          emptyDescription={
            language === 'mr'
              ? 'आपल्या डाळिंब पिकाचे छायाचित्र अपलोड करून पहिले रोग निदान करा.'
              : 'Upload your first pomegranate leaf or fruit image to receive disease guidance and health advisory.'
          }
          emptyAction={
            <Link to="/scan" className="btn btn-primary">
              <Scan size={18} />
              <span>{t('newScan')}</span>
            </Link>
          }
          columns={[
            {
              header: 'ID',
              render: (scan) => <span style={{ fontWeight: 700, color: 'var(--color-forest)' }}>#{scan.scanId}</span>,
            },
            {
              header: language === 'mr' ? 'दिनांक' : 'Date',
              render: (scan) => (
                <span style={{ color: 'var(--color-text-muted)' }}>
                  {new Date(scan.scannedAt).toLocaleDateString()}
                </span>
              ),
            },
            {
              header: language === 'mr' ? 'अंग' : 'Organ',
              render: (scan) => (
                <span className="pill-badge pill-info">
                  {scan.organType || 'FRUIT'}
                </span>
              ),
            },
            {
              header: t('predictedClass'),
              render: (scan) => (
                <span style={{ fontWeight: 600, color: 'var(--color-text)' }}>
                  {t(scan.predictions?.finalDiagnosis || 'healthy')}
                </span>
              ),
            },
            {
              header: t('concordanceStatus'),
              render: (scan) => <StatusBadge status={scan.predictions?.decisionStatus || 'PENDING'} />,
            },
            {
              header: language === 'mr' ? 'कृती' : 'Action',
              align: 'right',
              render: (scan) => (
                <Link
                  to={`/scans/${scan.scanId}`}
                  style={{
                    fontWeight: 600,
                    color: 'var(--color-forest)',
                    display: 'inline-flex',
                    alignItems: 'center',
                    gap: '0.25rem',
                  }}
                >
                  <span>{t('viewDetails')}</span>
                  <ArrowRight size={13} />
                </Link>
              ),
            },
          ]}
        />
      </ContentCard>
    </PageContainer>
  );
};

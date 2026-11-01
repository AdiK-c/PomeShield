import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';
import { scanApi } from '../services/api';
import { ScanResponse, ApiError } from '../types';
import { StatusBadge } from '../components/common/StatusBadge';
import { PageContainer, DashboardHero } from '../components/layout';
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
} from 'lucide-react';

export const FarmerDashboard: React.FC = () => {
  const { user } = useAuth();
  const { language, t } = useLanguage();

  const [scans, setScans] = useState<ScanResponse[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  useEffect(() => {
    const fetchDashboardData = async () => {
      setLoading(true);
      setErrorMsg(null);
      try {
        const data = await scanApi.getScans(true);
        setScans(data);
      } catch (err: unknown) {
        const apiErr = err as ApiError;
        setErrorMsg(apiErr.message || 'Could not load scans history.');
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
  const mostRecentScan = scans.length > 0 ? scans[0] : null;

  return (
    <PageContainer>
      {/* Welcome Banner */}
      <DashboardHero
        badgeLabel={language === 'mr' ? 'शेतकरी डॅशबोर्ड' : 'Farmer Dashboard'}
        badgeDotColor="#22c55e"
        badgeTextColor="#4ade80"
        title={`${language === 'mr' ? 'नमस्कार, ' : 'Welcome, '} ${user?.fullName || user?.username}!`}
        subtitle={
          language === 'mr'
            ? 'आपल्या डाळिंब बागेचे रोग निदान व प्रमाणित कृषी सल्ला व्यवस्थापन.'
            : 'Pomegranate orchard crop health monitoring, disease assessment, and agronomic advisory.'
        }
        action={
          <Link
            to="/scan"
            className="btn btn-primary"
            style={{ padding: '0.85rem 1.75rem', fontSize: '0.95rem' }}
          >
            <Sparkles size={18} />
            <span>{t('newScan')}</span>
            <ArrowRight size={16} />
          </Link>
        }
      />

      {errorMsg && (
        <div className="alert alert-danger">
          <AlertCircle size={18} />
          <span>{errorMsg}</span>
        </div>
      )}

      {/* Actual Metrics Grid */}
      <div
        style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))',
          gap: '1.5rem',
          marginBottom: '2.5rem',
        }}
      >
        {/* Metric 1: Total Scans */}
        <div className="glass-panel" style={{ padding: '1.5rem', display: 'flex', alignItems: 'center', gap: '1.25rem' }}>
          <div
            style={{
              background: 'rgba(34, 197, 94, 0.15)',
              border: '1px solid rgba(34, 197, 94, 0.3)',
              width: '54px',
              height: '54px',
              borderRadius: '14px',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              flexShrink: 0,
            }}
          >
            <TrendingUp size={26} color="#4ade80" />
          </div>
          <div>
            <div style={{ fontSize: '0.8125rem', color: '#94a3b8', textTransform: 'uppercase', letterSpacing: '0.05em', fontWeight: 600 }}>
              {language === 'mr' ? 'एकूण स्कॅन संख्या' : 'Total Field Scans'}
            </div>
            <div style={{ fontSize: '2rem', fontWeight: 800, color: '#f8fafc', lineHeight: 1.15 }}>
              {loading ? '...' : totalScans}
            </div>
          </div>
        </div>

        {/* Metric 2: Accepted Diagnoses */}
        <div className="glass-panel" style={{ padding: '1.5rem', display: 'flex', alignItems: 'center', gap: '1.25rem' }}>
          <div
            style={{
              background: 'rgba(34, 197, 94, 0.15)',
              border: '1px solid rgba(34, 197, 94, 0.3)',
              width: '54px',
              height: '54px',
              borderRadius: '14px',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              flexShrink: 0,
            }}
          >
            <CheckCircle2 size={26} color="#4ade80" />
          </div>
          <div>
            <div style={{ fontSize: '0.8125rem', color: '#94a3b8', textTransform: 'uppercase', letterSpacing: '0.05em', fontWeight: 600 }}>
              {language === 'mr' ? 'स्वीकृत अचूक निदान' : 'Accepted Diagnoses'}
            </div>
            <div style={{ fontSize: '2rem', fontWeight: 800, color: '#4ade80', lineHeight: 1.15 }}>
              {loading ? '...' : acceptedCount}
            </div>
          </div>
        </div>

        {/* Metric 3: Scans Requiring Expert Triage */}
        <div className="glass-panel" style={{ padding: '1.5rem', display: 'flex', alignItems: 'center', gap: '1.25rem' }}>
          <div
            style={{
              background: 'rgba(245, 158, 11, 0.15)',
              border: '1px solid rgba(245, 158, 11, 0.3)',
              width: '54px',
              height: '54px',
              borderRadius: '14px',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              flexShrink: 0,
            }}
          >
            <AlertTriangle size={26} color="#fbbf24" />
          </div>
          <div>
            <div style={{ fontSize: '0.8125rem', color: '#94a3b8', textTransform: 'uppercase', letterSpacing: '0.05em', fontWeight: 600 }}>
              {language === 'mr' ? 'तज्ज्ञ पुनरावलोकन' : 'Review Required'}
            </div>
            <div style={{ fontSize: '2rem', fontWeight: 800, color: '#fbbf24', lineHeight: 1.15 }}>
              {loading ? '...' : reviewRequiredCount}
            </div>
          </div>
        </div>
      </div>

      {/* Most Recent Scan Highlight Box */}
      {mostRecentScan && (
        <div
          className="glass-panel"
          style={{
            marginBottom: '2.5rem',
            padding: '1.75rem 2rem',
            borderLeft: '4px solid #22c55e',
          }}
        >
          <div
            style={{
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
              marginBottom: '1rem',
              flexWrap: 'wrap',
              gap: '0.5rem',
            }}
          >
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              <Activity size={18} color="#4ade80" />
              <h3 style={{ fontSize: '1.15rem', color: '#ffffff' }}>
                {language === 'mr' ? 'सर्वात अलीकडील निदान नमुना' : 'Most Recent Diagnostic Assessment'}
              </h3>
            </div>
            <StatusBadge status={mostRecentScan.predictions?.decisionStatus || 'PENDING'} />
          </div>

          <div
            style={{
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'center',
              flexWrap: 'wrap',
              gap: '1.25rem',
            }}
          >
            <div>
              <div style={{ fontSize: '0.8125rem', color: '#94a3b8', marginBottom: '0.2rem' }}>
                {language === 'mr' ? 'रोग निदान:' : 'Diagnosis:'}
              </div>
              <div style={{ fontSize: '1.45rem', fontWeight: 800, color: '#f8fafc' }}>
                {t(mostRecentScan.predictions?.finalDiagnosis || 'healthy')}
              </div>
              <div style={{ fontSize: '0.85rem', color: '#cbd5e1', marginTop: '0.35rem' }}>
                {language === 'mr' ? 'अंदाज विश्वासार्हता: ' : 'Prediction Confidence: '}
                <strong style={{ color: '#4ade80' }}>
                  {mostRecentScan.predictions?.xgboostConfidence
                    ? `${(mostRecentScan.predictions.xgboostConfidence * 100).toFixed(1)}%`
                    : 'N/A'}
                </strong>
              </div>
            </div>

            <Link to={`/scans/${mostRecentScan.scanId}`} className="btn btn-secondary">
              <span>{t('viewDetails')}</span>
              <ArrowRight size={15} />
            </Link>
          </div>
        </div>
      )}

      {/* Recent Scans Table */}
      <div className="glass-panel" style={{ padding: '1.75rem 2rem' }}>
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            marginBottom: '1.5rem',
            flexWrap: 'wrap',
            gap: '0.5rem',
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
            <History size={20} color="#4ade80" />
            <h3 style={{ fontSize: '1.2rem', color: '#ffffff' }}>
              {t('scanHistory')}
            </h3>
          </div>
          <Link
            to="/history"
            style={{
              fontSize: '0.875rem',
              fontWeight: 600,
              color: '#4ade80',
              display: 'flex',
              alignItems: 'center',
              gap: '0.3rem',
            }}
          >
            <span>{language === 'mr' ? 'सर्व स्कॅन पहा' : 'View Full History'}</span>
            <ArrowRight size={14} />
          </Link>
        </div>

        {loading ? (
          <div style={{ padding: '3rem', textAlign: 'center', color: '#94a3b8' }}>
            {language === 'mr' ? 'डेटा लोड होत आहे...' : 'Loading scan records...'}
          </div>
        ) : scans.length === 0 ? (
          <div style={{ padding: '3.5rem 1rem', textAlign: 'center' }}>
            <div
              style={{
                width: '64px',
                height: '64px',
                borderRadius: '50%',
                background: 'rgba(255, 255, 255, 0.04)',
                border: '1px solid rgba(255, 255, 255, 0.1)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                margin: '0 auto 1rem',
              }}
            >
              <Scan size={30} color="#94a3b8" />
            </div>
            <h4 style={{ marginBottom: '0.4rem', color: '#ffffff', fontSize: '1.1rem' }}>
              {language === 'mr' ? 'कोणतेही मागील स्कॅन आढळले नाहीत' : 'No Scans Yet'}
            </h4>
            <p style={{ color: '#94a3b8', fontSize: '0.9rem', marginBottom: '1.5rem', maxWidth: '440px', margin: '0 auto 1.5rem' }}>
              {language === 'mr'
                ? 'आपल्या डाळिंब पिकाचे छायाचित्र अपलोड करून पहिले रोग निदान करा.'
                : 'Upload your first pomegranate leaf or fruit image to receive disease guidance and health advisory.'}
            </p>
            <Link to="/scan" className="btn btn-primary">
              <Scan size={18} />
              <span>{t('newScan')}</span>
            </Link>
          </div>
        ) : (
          <div className="table-responsive">
            <table className="table-custom">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>{language === 'mr' ? 'दिनांक' : 'Date'}</th>
                  <th>{language === 'mr' ? 'अंग' : 'Organ'}</th>
                  <th>{t('predictedClass')}</th>
                  <th>{t('concordanceStatus')}</th>
                  <th style={{ textAlign: 'right' }}>{language === 'mr' ? 'कृती' : 'Action'}</th>
                </tr>
              </thead>
              <tbody>
                {scans.slice(0, 5).map((scan) => (
                  <tr key={scan.scanId}>
                    <td style={{ fontWeight: 700, color: '#f8fafc' }}>#{scan.scanId}</td>
                    <td style={{ color: '#94a3b8' }}>
                      {new Date(scan.scannedAt).toLocaleDateString()}
                    </td>
                    <td>
                      <span className="pill-badge pill-info">
                        {scan.organType || 'FRUIT'}
                      </span>
                    </td>
                    <td style={{ fontWeight: 600, color: '#ffffff' }}>
                      {t(scan.predictions?.finalDiagnosis || 'healthy')}
                    </td>
                    <td>
                      <StatusBadge status={scan.predictions?.decisionStatus || 'PENDING'} />
                    </td>
                    <td style={{ textAlign: 'right' }}>
                      <Link
                        to={`/scans/${scan.scanId}`}
                        style={{
                          fontWeight: 600,
                          color: '#4ade80',
                          display: 'inline-flex',
                          alignItems: 'center',
                          gap: '0.25rem',
                        }}
                      >
                        <span>{t('viewDetails')}</span>
                        <ArrowRight size={13} />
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

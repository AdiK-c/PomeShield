import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { useLanguage } from '../context/LanguageContext';
import { scanApi } from '../services/api';
import { ScanResponse, ApiError } from '../types';
import { StatusBadge } from '../components/common/StatusBadge';
import { PageContainer } from '../components/layout';
import {
  History,
  Search,
  Filter,
  FileDown,
  Trash2,
  Scan,
  AlertCircle,
  Eye,
  Calendar,
} from 'lucide-react';

export const ScanHistoryPage: React.FC = () => {
  const { language, t } = useLanguage();

  const [scans, setScans] = useState<ScanResponse[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  // Local filter states
  const [filterClass, setFilterClass] = useState<string>('ALL');
  const [filterStatus, setFilterStatus] = useState<string>('ALL');
  const [searchQuery, setSearchQuery] = useState<string>('');

  const fetchScans = async () => {
    setLoading(true);
    setErrorMsg(null);
    try {
      const data = await scanApi.getScans(true);
      setScans(data);
    } catch (err: unknown) {
      const apiErr = err as ApiError;
      setErrorMsg(apiErr.message || 'Could not load scan history.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchScans();
  }, []);

  const handleDelete = async (scanId: number) => {
    const confirmDelete = window.confirm(
      language === 'mr'
        ? `आपण नक्की स्कॅन #${scanId} हटवू इच्छिता?`
        : `Are you sure you want to delete scan #${scanId}?`
    );
    if (!confirmDelete) return;

    try {
      await scanApi.deleteScan(scanId);
      setScans((prev) => prev.filter((s) => s.scanId !== scanId));
    } catch (err: unknown) {
      const apiErr = err as ApiError;
      alert(apiErr.message || 'Failed to delete scan record.');
    }
  };

  const [downloadingScanId, setDownloadingScanId] = useState<string | null>(null);
  const [downloadError, setDownloadError] = useState<string | null>(null);

  const handleDownload = async (scanId: number, lang: 'en' | 'mr') => {
    const actionKey = `${scanId}_${lang}`;
    if (downloadingScanId) return;

    setDownloadingScanId(actionKey);
    setDownloadError(null);
    try {
      await scanApi.downloadReport(scanId, lang);
    } catch (err: unknown) {
      const apiErr = err as ApiError;
      const fallback =
        language === 'mr'
          ? 'आरोग्य पत्रिका डाउनलोड अयशस्वी. कृपया पुन्हा प्रयत्न करा.'
          : 'Failed to download PDF health bulletin. Please try again.';
      setDownloadError(apiErr?.message || fallback);
    } finally {
      setDownloadingScanId(null);
    }
  };

  // Filter scans
  const filteredScans = scans.filter((s) => {
    const diag = s.predictions?.finalDiagnosis?.toLowerCase() || '';
    const status = s.predictions?.decisionStatus || '';
    const plot = s.plotIdentifier?.toLowerCase() || '';
    const idStr = String(s.scanId);

    if (filterClass !== 'ALL' && s.predictions?.finalDiagnosis !== filterClass) {
      return false;
    }
    if (filterStatus !== 'ALL' && status !== filterStatus) {
      return false;
    }
    if (searchQuery.trim()) {
      const q = searchQuery.toLowerCase();
      return diag.includes(q) || plot.includes(q) || idStr.includes(q);
    }
    return true;
  });

  return (
    <PageContainer>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '2rem', flexWrap: 'wrap', gap: '1rem' }}>
        <div>
          <h1 style={{ fontSize: '1.85rem', marginBottom: '0.35rem' }}>{t('scanHistory')}</h1>
          <p style={{ color: 'var(--neutral-400)', fontSize: '0.95rem' }}>
            {language === 'mr'
              ? 'आपल्या सर्व मागील डाळिंब रोग तपासण्यांची सूची व आरोग्य अहवाल'
              : 'Complete repository of previous image evaluations and diagnostic bulletins'}
          </p>
        </div>

        <Link to="/scan" className="btn btn-primary">
          <Scan size={18} /> {t('newScan')}
        </Link>
      </div>

      {errorMsg && (
        <div className="alert alert-danger" style={{ marginBottom: '1.5rem' }}>
          <AlertCircle size={20} />
          <span>{errorMsg}</span>
        </div>
      )}

      {downloadError && (
        <div className="alert alert-danger" style={{ marginBottom: '1.5rem', display: 'flex', alignItems: 'center', gap: '0.6rem' }}>
          <AlertCircle size={20} style={{ flexShrink: 0 }} />
          <span>{downloadError}</span>
        </div>
      )}

      {/* Filter & Search Bar */}
      <div className="card" style={{ marginBottom: '1.75rem', padding: '1.25rem' }}>
        <div style={{ display: 'flex', gap: '1rem', flexWrap: 'wrap', alignItems: 'center' }}>
          {/* Search Box */}
          <div style={{ flex: '1 1 240px', position: 'relative' }}>
            <input
              type="text"
              className="form-input"
              placeholder={language === 'mr' ? 'स्कॅन ID किंवा रोग शोधा...' : 'Search by scan ID or disease...'}
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              style={{ paddingLeft: '2.4rem' }}
            />
            <Search size={18} color="var(--neutral-400)" style={{ position: 'absolute', left: '12px', top: '50%', transform: 'translateY(-50%)' }} />
          </div>

          {/* Disease Class Filter */}
          <div style={{ flex: '0 1 200px' }}>
            <select
              className="form-select"
              value={filterClass}
              onChange={(e) => setFilterClass(e.target.value)}
            >
              <option value="ALL">{language === 'mr' ? 'सर्व रोग वर्ग (All Classes)' : 'All Disease Classes'}</option>
              <option value="bacterial_blight">{t('bacterial_blight')}</option>
              <option value="anthracnose">{t('anthracnose')}</option>
              <option value="cercospora">{t('cercospora')}</option>
              <option value="alternaria">{t('alternaria')}</option>
              <option value="healthy">{t('healthy')}</option>
            </select>
          </div>

          {/* Status Filter */}
          <div style={{ flex: '0 1 200px' }}>
            <select
              className="form-select"
              value={filterStatus}
              onChange={(e) => setFilterStatus(e.target.value)}
            >
              <option value="ALL">{language === 'mr' ? 'सर्व निर्णय स्थिती (All Statuses)' : 'All Decision Statuses'}</option>
              <option value="PREDICTION_ACCEPTED">{t('accepted')}</option>
              <option value="REVIEW_REQUIRED">{t('reviewRequired')}</option>
            </select>
          </div>
        </div>
      </div>

      {/* Results Table */}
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
            <span>{language === 'mr' ? 'डेटा लोड होत आहे...' : 'Loading scan records...'}</span>
          </div>
        ) : filteredScans.length === 0 ? (
          <div style={{ padding: '3.5rem 1rem', textAlign: 'center' }}>
            <History size={48} color="var(--neutral-300)" style={{ margin: '0 auto 1rem' }} />
            <h3 style={{ fontSize: '1.2rem', marginBottom: '0.4rem', color: 'var(--neutral-700)' }}>
              {language === 'mr' ? 'कोणतेही स्कॅन आढळले नाहीत' : 'No Scans Found'}
            </h3>
            <p style={{ color: 'var(--neutral-500)', fontSize: '0.9rem', marginBottom: '1.5rem' }}>
              {scans.length === 0
                ? (language === 'mr' ? 'आपण अद्याप कोणतेही छायाचित्र स्कॅन केलेले नाही.' : "You haven't performed any scans yet.")
                : (language === 'mr' ? 'निवडलेल्या फिल्टरनुसार कोणताही निकाल नाही.' : 'No scans matched the selected search or filter criteria.')}
            </p>
            {scans.length === 0 && (
              <Link to="/scan" className="btn btn-primary">
                <Scan size={18} /> {t('newScan')}
              </Link>
            )}
          </div>
        ) : (
          <div style={{ overflowX: 'auto' }}>
            <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left', fontSize: '0.9rem' }}>
              <thead>
                <tr style={{ backgroundColor: 'rgba(0, 0, 0, 0.4)', borderBottom: '2px solid var(--border-medium)', color: '#94a3b8' }}>
                  <th style={{ padding: '1rem' }}>Scan ID</th>
                  <th style={{ padding: '1rem' }}>{language === 'mr' ? 'दिनांक व वेळ' : 'Date & Time'}</th>
                  <th style={{ padding: '1rem' }}>{language === 'mr' ? 'अंग / प्लॉट' : 'Organ / Plot'}</th>
                  <th style={{ padding: '1rem' }}>{t('predictedClass')}</th>
                  <th style={{ padding: '1rem' }}>{language === 'mr' ? 'अंदाज विश्वासार्हता' : 'Confidence'}</th>
                  <th style={{ padding: '1rem' }}>{t('concordanceStatus')}</th>
                  <th style={{ padding: '1rem', textAlign: 'right' }}>{language === 'mr' ? 'कृती व अहवाल' : 'Actions & Reports'}</th>
                </tr>
              </thead>
              <tbody>
                {filteredScans.map((scan) => (
                  <tr key={scan.scanId} style={{ borderBottom: '1px solid var(--border-subtle)' }}>
                    <td style={{ padding: '1rem', fontWeight: 700, color: '#f8fafc' }}>
                      #{scan.scanId}
                    </td>
                    <td style={{ padding: '1rem', color: '#cbd5e1' }}>
                      {new Date(scan.scannedAt).toLocaleDateString()} <span style={{ fontSize: '0.8rem', opacity: 0.75 }}>{new Date(scan.scannedAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}</span>
                    </td>
                    <td style={{ padding: '1rem' }}>
                      <span className="badge badge-neutral" style={{ marginRight: '0.4rem' }}>{scan.organType}</span>
                      {scan.plotIdentifier && <span style={{ fontSize: '0.8rem', color: '#cbd5e1' }}>{scan.plotIdentifier}</span>}
                    </td>
                    <td style={{ padding: '1rem', fontWeight: 600, color: '#ffffff' }}>
                      {t(scan.predictions?.finalDiagnosis || 'healthy')}
                    </td>
                    <td style={{ padding: '1rem', color: '#4ade80', fontWeight: 600 }}>
                      {scan.predictions?.xgboostConfidence ? `${(scan.predictions.xgboostConfidence * 100).toFixed(1)}%` : 'N/A'}
                    </td>
                    <td style={{ padding: '1rem' }}>
                      <StatusBadge status={scan.predictions?.decisionStatus || 'PENDING'} />
                    </td>
                    <td style={{ padding: '1rem', textAlign: 'right' }}>
                      <div style={{ display: 'inline-flex', alignItems: 'center', gap: '0.5rem' }}>
                        <Link
                          to={`/scans/${scan.scanId}`}
                          className="btn btn-secondary"
                          style={{ padding: '0.35rem 0.65rem', fontSize: '0.8rem' }}
                          title="View Details"
                        >
                          <Eye size={15} />
                        </Link>
                        <button
                          type="button"
                          onClick={() => handleDownload(scan.scanId, 'en')}
                          className="btn btn-secondary"
                          style={{ padding: '0.35rem 0.65rem', fontSize: '0.8rem' }}
                          title="Download English PDF"
                          disabled={downloadingScanId === `${scan.scanId}_en`}
                        >
                          <FileDown size={15} /> {downloadingScanId === `${scan.scanId}_en` ? '...' : 'EN'}
                        </button>
                        <button
                          type="button"
                          onClick={() => handleDownload(scan.scanId, 'mr')}
                          className="btn btn-secondary"
                          style={{ padding: '0.35rem 0.65rem', fontSize: '0.8rem' }}
                          title="मराठी आरोग्य पत्रिका (PDF)"
                          disabled={downloadingScanId === `${scan.scanId}_mr`}
                        >
                          <FileDown size={15} /> {downloadingScanId === `${scan.scanId}_mr` ? '...' : 'MR'}
                        </button>
                        <button
                          onClick={() => handleDelete(scan.scanId)}
                          style={{
                            background: 'transparent',
                            border: 'none',
                            color: 'var(--danger)',
                            padding: '0.35rem',
                            cursor: 'pointer',
                            borderRadius: '4px',
                          }}
                          title="Delete Scan"
                        >
                          <Trash2 size={16} />
                        </button>
                      </div>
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

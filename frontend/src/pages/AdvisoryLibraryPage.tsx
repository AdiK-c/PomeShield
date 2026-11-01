import React, { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useLanguage } from '../context/LanguageContext';
import { advisoryApi } from '../services/api';
import { AdvisoryDetails, ApiError } from '../types';
import { PageContainer } from '../components/layout';
import {
  BookOpen,
  Leaf,
  ShieldCheck,
  ExternalLink,
  Calendar,
  AlertCircle,
  HelpCircle,
  Sparkles,
  CheckCircle2,
} from 'lucide-react';

const DISEASE_KEYS = [
  'bacterial_blight',
  'anthracnose',
  'cercospora',
  'alternaria',
  'healthy',
];

export const AdvisoryLibraryPage: React.FC = () => {
  const { language, setLanguage, t } = useLanguage();
  const [searchParams, setSearchParams] = useSearchParams();

  const activeDisease = searchParams.get('disease') || 'bacterial_blight';

  const [advisoryData, setAdvisoryData] = useState<AdvisoryDetails | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  useEffect(() => {
    const fetchAdvisory = async () => {
      setLoading(true);
      setErrorMsg(null);
      try {
        const data = await advisoryApi.getAdvisory(activeDisease, language);
        setAdvisoryData(data);
      } catch (err: unknown) {
        const apiErr = err as ApiError;
        setErrorMsg(apiErr.message || 'Could not load disease advisory.');
      } finally {
        setLoading(false);
      }
    };

    fetchAdvisory();
  }, [activeDisease, language]);

  const selectDisease = (key: string) => {
    setSearchParams({ disease: key });
  };

  return (
    <PageContainer>
      {/* Header & Language Toggle */}
      <div style={{
        display: 'flex',
        justifyContent: 'space-between',
        alignItems: 'center',
        marginBottom: '2rem',
        flexWrap: 'wrap',
        gap: '1rem',
      }}>
        <div>
          <h1 style={{ fontSize: '1.85rem', marginBottom: '0.4rem' }}>{t('advisoryLibrary')}</h1>
          <p style={{ color: 'var(--neutral-400)', fontSize: '0.95rem' }}>
            {language === 'mr'
              ? 'भा.कृ.अनु.प. - राष्ट्रीय डाळिंब संशोधन केंद्र (सोलापूर) द्वारे प्रमाणित पीक संरक्षण मार्गदर्शक'
              : 'Official ICAR-NRCP Solapur Agricultural Extension Publications & IPM Practices'}
          </p>
        </div>

        {/* In-Page Language Selector */}
        <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', backgroundColor: 'var(--neutral-200)', padding: '4px', borderRadius: '8px' }}>
          <button
            onClick={() => setLanguage('en')}
            style={{
              padding: '0.45rem 1rem',
              borderRadius: '6px',
              border: language === 'en' ? '1px solid rgba(34, 197, 94, 0.4)' : '1px solid transparent',
              background: language === 'en' ? 'rgba(34, 197, 94, 0.2)' : 'transparent',
              color: language === 'en' ? '#4ade80' : '#94a3b8',
              fontWeight: 600,
              fontSize: '0.85rem',
              cursor: 'pointer',
              transition: 'all 0.2s ease',
            }}
          >
            English
          </button>
          <button
            onClick={() => setLanguage('mr')}
            style={{
              padding: '0.45rem 1rem',
              borderRadius: '6px',
              border: language === 'mr' ? '1px solid rgba(34, 197, 94, 0.4)' : '1px solid transparent',
              background: language === 'mr' ? 'rgba(34, 197, 94, 0.2)' : 'transparent',
              color: language === 'mr' ? '#4ade80' : '#94a3b8',
              fontWeight: 600,
              fontSize: '0.85rem',
              cursor: 'pointer',
              transition: 'all 0.2s ease',
            }}
          >
            मराठी (Marathi)
          </button>
        </div>
      </div>

      {/* Disease Tabs Navigation */}
      <div style={{
        display: 'flex',
        gap: '0.5rem',
        overflowX: 'auto',
        paddingBottom: '0.5rem',
        marginBottom: '2rem',
        borderBottom: '2px solid var(--border-medium)',
      }}>
        {DISEASE_KEYS.map((key) => {
          const isActive = activeDisease === key;
          return (
            <button
              key={key}
              onClick={() => selectDisease(key)}
              style={{
                padding: '0.75rem 1.25rem',
                borderRadius: '8px 8px 0 0',
                border: 'none',
                borderBottom: isActive ? '3px solid #22c55e' : '3px solid transparent',
                backgroundColor: isActive ? 'rgba(16, 46, 27, 0.85)' : 'transparent',
                color: isActive ? '#4ade80' : '#94a3b8',
                fontWeight: isActive ? 700 : 500,
                fontSize: '0.95rem',
                cursor: 'pointer',
                whiteSpace: 'nowrap',
                transition: 'all 0.15s ease',
              }}
            >
              {t(key)}
            </button>
          );
        })}
      </div>

      {errorMsg && (
        <div className="alert alert-danger" style={{ marginBottom: '1.5rem' }}>
          <AlertCircle size={20} />
          <span>{errorMsg}</span>
        </div>
      )}

      {/* Advisory Content Card */}
      {loading ? (
        <div style={{ padding: '4rem', textAlign: 'center', color: 'var(--neutral-500)' }}>
          <div style={{
            width: '40px',
            height: '40px',
            border: '4px solid var(--neutral-200)',
            borderTop: '4px solid var(--primary)',
            borderRadius: '50%',
            animation: 'spin 1s linear infinite',
            margin: '0 auto 1rem',
          }} />
          <span>{language === 'mr' ? 'सल्लागार माहिती लोड होत आहे...' : 'Loading verified advisory...'}</span>
        </div>
      ) : advisoryData ? (
        <div className="card" style={{ padding: '2.25rem' }}>
          {/* Card Title & Pathogen */}
          <div style={{ borderBottom: '1px solid var(--border-subtle)', paddingBottom: '1.25rem', marginBottom: '1.75rem' }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', color: '#fb7185', fontWeight: 600, fontSize: '0.85rem', marginBottom: '0.25rem' }}>
              <Leaf size={16} /> ICAR-NRCP Technical Reference
            </div>
            <h2 style={{ fontSize: '1.85rem', color: '#f8fafc', marginBottom: '0.35rem' }}>
              {advisoryData.commonName}
            </h2>
            {advisoryData.causalOrganism && (
              <div style={{ fontSize: '1rem', fontStyle: 'italic', color: '#94a3b8' }}>
                Causal Pathogen: {advisoryData.causalOrganism}
              </div>
            )}
          </div>

          <div style={{ display: 'flex', flexDirection: 'column', gap: '1.75rem' }}>
            {/* 1. Symptoms */}
            <div style={{ backgroundColor: 'rgba(239, 68, 68, 0.12)', padding: '1.25rem', borderRadius: '8px', borderLeft: '4px solid #ef4444' }}>
              <h3 style={{ fontSize: '1.15rem', color: '#f87171', marginBottom: '0.5rem', display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                <AlertCircle size={18} /> {t('symptoms')}
              </h3>
              <p style={{ color: '#cbd5e1', lineHeight: '1.7', fontSize: '0.95rem' }}>
                {advisoryData.symptoms}
              </p>
            </div>

            {/* 2. Conditions Favoring Disease */}
            {advisoryData.conditionsFavoring && (
              <div>
                <h3 style={{ fontSize: '1.15rem', color: '#f8fafc', marginBottom: '0.5rem' }}>
                  {language === 'mr' ? 'रोगास अनुकूल हवामान व परिस्थिती' : 'Conditions Favoring Disease'}
                </h3>
                <p style={{ color: '#cbd5e1', lineHeight: '1.6', fontSize: '0.95rem' }}>
                  {advisoryData.conditionsFavoring}
                </p>
              </div>
            )}

            {/* 3. Preventive Measures */}
            <div style={{ backgroundColor: 'rgba(34, 197, 94, 0.12)', padding: '1.25rem', borderRadius: '8px', borderLeft: '4px solid #22c55e' }}>
              <h3 style={{ fontSize: '1.15rem', color: '#4ade80', marginBottom: '0.5rem', display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                <ShieldCheck size={18} /> {t('preventiveMeasures')}
              </h3>
              <p style={{ color: '#cbd5e1', lineHeight: '1.7', fontSize: '0.95rem' }}>
                {advisoryData.preventiveMeasures}
              </p>
            </div>

            {/* 4. Cultural & Orchard Practices */}
            <div>
              <h3 style={{ fontSize: '1.15rem', color: '#38bdf8', marginBottom: '0.5rem' }}>
                {t('culturalPractices')}
              </h3>
              <p style={{ color: '#cbd5e1', lineHeight: '1.6', fontSize: '0.95rem' }}>
                {advisoryData.culturalPractices}
              </p>
            </div>

            {/* 5. Field Monitoring Guidance */}
            <div>
              <h3 style={{ fontSize: '1.15rem', color: '#fcd34d', marginBottom: '0.5rem' }}>
                {t('monitoringGuidance')}
              </h3>
              <p style={{ color: '#cbd5e1', lineHeight: '1.6', fontSize: '0.95rem' }}>
                {advisoryData.monitoringGuidance}
              </p>
            </div>

            {/* 6. When to Consult Expert */}
            {advisoryData.whenToConsultExpert && (
              <div style={{ backgroundColor: 'var(--warning-bg)', padding: '1.25rem', borderRadius: '8px', border: '1px solid var(--warning-border)' }}>
                <h3 style={{ fontSize: '1.1rem', color: '#fbbf24', marginBottom: '0.4rem' }}>
                  {t('consultExpertGuidance')}
                </h3>
                <p style={{ color: '#fcd34d', lineHeight: '1.6', fontSize: '0.95rem' }}>
                  {advisoryData.whenToConsultExpert}
                </p>
              </div>
            )}

            {/* Source Reference & Verification */}
            {advisoryData.source && (
              <div style={{
                marginTop: '1.5rem',
                paddingTop: '1.25rem',
                borderTop: '1px solid var(--neutral-200)',
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
                flexWrap: 'wrap',
                gap: '1rem',
                fontSize: '0.875rem',
                color: 'var(--neutral-600)',
              }}>
                <div>
                  <strong>{t('sourceAttribution')}:</strong> {advisoryData.source.title} &bull; {advisoryData.source.organization}
                </div>
                {advisoryData.source.url && (
                  <a
                    href={advisoryData.source.url}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="btn btn-secondary"
                    style={{ fontSize: '0.8rem', padding: '0.4rem 0.8rem' }}
                  >
                    Visit Source Link <ExternalLink size={14} />
                  </a>
                )}
              </div>
            )}
          </div>
        </div>
      ) : null}
    </PageContainer>
  );
};

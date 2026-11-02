import React, { useEffect, useState } from 'react';
import { useLanguage } from '../context/LanguageContext';
import { systemApi } from '../services/api';
import { Capabilities, ApiError } from '../types';
import { PageContainer } from '../components/layout';
import { PageHeader, StatCard, ContentCard, LoadingSkeleton } from '../components/dashboard';
import { getActiveDemoRole } from '../utils/demoMode';
import {
  Activity,
  Cpu,
  Layers,
  ShieldCheck,
  AlertTriangle,
  Info,
  Server,
  Database,
  Lock,
} from 'lucide-react';

export const AdminPage: React.FC = () => {
  const { language } = useLanguage();
  const [capabilities, setCapabilities] = useState<Capabilities | null>(() => {
    if (getActiveDemoRole() === 'admin') {
      return {
        serviceName: 'PomeShield Dual-Classifier Inference Service',
        version: '1.0.0',
        aiServiceHealthy: true,
        maxUploadSizeMb: 10,
        supportedClasses: ['bacterial_blight', 'anthracnose', 'cercospora', 'alternaria', 'healthy'],
        acceptedImageTypes: ['image/jpeg', 'image/png'],
        supportedLanguages: ['en', 'mr'],
        explicitLimitations: [
          'Model operates solely on pomegranate leaves (Punica granatum). Stems, flowers, and whole trees are unverified.',
          'Advisory guidelines are supplementary to statutory agricultural extension authority recommendations.',
          'Multi-check decision arbitration triggers manual expert agronomist triage whenever margin disparity exceeds threshold.',
        ],
      };
    }
    return null;
  });

  const [healthStatus, setHealthStatus] = useState<{ status: string; ai_status: string } | null>(() => {
    if (getActiveDemoRole() === 'admin') {
      return { status: 'UP', ai_status: 'HEALTHY' };
    }
    return null;
  });

  const [loading, setLoading] = useState<boolean>(() => {
    if (getActiveDemoRole() === 'admin') return false;
    return true;
  });
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  useEffect(() => {
    const fetchSystemInfo = async () => {
      const isDemo = getActiveDemoRole() === 'admin';
      if (!isDemo) {
        setLoading(true);
      }
      setErrorMsg(null);
      try {
        const [caps, health] = await Promise.all([
          systemApi.getCapabilities(),
          systemApi.getHealth(),
        ]);
        setCapabilities(caps);
        setHealthStatus(health);
      } catch (err: unknown) {
        if (!isDemo) {
          const apiErr = err as ApiError;
          setErrorMsg(apiErr.message || 'Failed to probe backend capabilities.');
        }
      } finally {
        setLoading(false);
      }
    };

    fetchSystemInfo();
  }, []);

  return (
    <PageContainer>
      <PageHeader
        badgeLabel="System Administration & Audit"
        title="Infrastructure & Capability Probe"
        subtitle="Live telemetry of Spring Boot enterprise gateway, FastAPI inference microservice, and machine learning pipelines."
        icon={Server}
      />

      {errorMsg && (
        <div className="alert alert-danger" style={{ marginBottom: '1.5rem' }}>
          <AlertTriangle size={20} />
          <span>{errorMsg}</span>
        </div>
      )}

      {loading ? (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '1.5rem' }}>
          <LoadingSkeleton type="metric" count={4} />
          <LoadingSkeleton type="card" height={220} />
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '2rem' }}>
          {/* Health Status & Telemetry Stat Cards - strictly max 4 per row */}
          <div className="dashboard-grid-4">
            <StatCard
              label="Spring Boot Gateway"
              value={healthStatus?.status || 'UP'}
              icon={Server}
              colorTheme="forest"
              subtext="Port 8080 • REST Gateway"
            />
            <StatCard
              label="AI Microservice"
              value={capabilities?.aiServiceHealthy ? 'HEALTHY' : 'OFFLINE'}
              icon={Cpu}
              colorTheme={capabilities?.aiServiceHealthy ? 'emerald' : 'ruby'}
              subtext="Port 8000 • FastAPI Inference"
            />
            <StatCard
              label="Engine Specification"
              value={capabilities ? `v${capabilities.version}` : 'v1.0.0'}
              icon={Activity}
              colorTheme="info"
              subtext={capabilities?.serviceName || 'PomeShield AI'}
            />
            <StatCard
              label="Payload Boundary"
              value={capabilities ? `${capabilities.maxUploadSizeMb} MB` : '10 MB'}
              icon={ShieldCheck}
              colorTheme="amber"
              subtext="Max upload per scan payload"
            />
          </div>

          {/* Model Capabilities & Specs */}
          {capabilities && (
            <ContentCard
              title="Active Analysis Capabilities"
              icon={Activity}
              badge={<span className="badge badge-success">Production Ready</span>}
            >
              <div
                style={{
                  display: 'grid',
                  gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))',
                  gap: '1rem',
                  marginBottom: '1.5rem',
                  fontSize: '0.9rem',
                }}
              >
                <div style={{ padding: '0.85rem', background: 'var(--color-surface)', borderRadius: '8px' }}>
                  <div style={{ color: 'var(--color-text-muted)', fontSize: '0.75rem', marginBottom: '0.2rem' }}>
                    Service Identifier
                  </div>
                  <div style={{ fontWeight: 700, color: 'var(--color-forest)' }}>
                    {capabilities.serviceName} (v{capabilities.version})
                  </div>
                </div>
                <div style={{ padding: '0.85rem', background: 'var(--color-surface)', borderRadius: '8px' }}>
                  <div style={{ color: 'var(--color-text-muted)', fontSize: '0.75rem', marginBottom: '0.2rem' }}>
                    Maximum Upload Limit
                  </div>
                  <div style={{ fontWeight: 700, color: 'var(--color-forest)' }}>
                    {capabilities.maxUploadSizeMb} MB per image scan
                  </div>
                </div>
                <div style={{ padding: '0.85rem', background: 'var(--color-surface)', borderRadius: '8px' }}>
                  <div style={{ color: 'var(--color-text-muted)', fontSize: '0.75rem', marginBottom: '0.2rem' }}>
                    Accepted MIME Types
                  </div>
                  <div style={{ fontWeight: 700, color: 'var(--color-forest)' }}>
                    {capabilities.acceptedImageTypes.join(', ')}
                  </div>
                </div>
                <div style={{ padding: '0.85rem', background: 'var(--color-surface)', borderRadius: '8px' }}>
                  <div style={{ color: 'var(--color-text-muted)', fontSize: '0.75rem', marginBottom: '0.2rem' }}>
                    Supported Languages
                  </div>
                  <div style={{ fontWeight: 700, color: 'var(--color-forest)' }}>
                    {capabilities.supportedLanguages.join(', ')} (English & Marathi)
                  </div>
                </div>
              </div>

              {/* Explicit Limitations Disclosures */}
              <div>
                <h4 style={{ fontSize: '0.95rem', color: 'var(--color-forest)', fontWeight: 700, marginBottom: '0.5rem' }}>
                  Statutory Model Limitations:
                </h4>
                <ul
                  style={{
                    listStyleType: 'disc',
                    paddingLeft: '1.5rem',
                    color: 'var(--color-text-muted)',
                    fontSize: '0.85rem',
                    lineHeight: '1.6',
                  }}
                >
                  {capabilities.explicitLimitations.map((lim, idx) => (
                    <li key={idx}>{lim}</li>
                  ))}
                </ul>
              </div>
            </ContentCard>
          )}

          {/* Non-Implemented Capabilities Card */}
          <ContentCard
            title="User Management & Enterprise Audit UI (Phase 10 Scope)"
            icon={Lock}
            style={{ borderLeft: '4px solid var(--color-amber)' }}
          >
            <p style={{ fontSize: '0.875rem', color: 'var(--color-text-muted)', lineHeight: '1.6' }}>
              Administrative user manipulation and raw database audit table browsing are intentionally unexposed in the web application to prevent fabricating unsupported backend endpoints. Authorization enforcement remains strictly maintained by Spring Security 6 RBAC filters on the backend.
            </p>
          </ContentCard>
        </div>
      )}
    </PageContainer>
  );
};

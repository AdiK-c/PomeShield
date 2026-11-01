import React, { useEffect, useState } from 'react';
import { useLanguage } from '../context/LanguageContext';
import { systemApi } from '../services/api';
import { Capabilities, ApiError } from '../types';
import { PageContainer, DashboardHero } from '../components/layout';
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
  const [capabilities, setCapabilities] = useState<Capabilities | null>(null);
  const [healthStatus, setHealthStatus] = useState<{ status: string; ai_status: string } | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  useEffect(() => {
    const fetchSystemInfo = async () => {
      setLoading(true);
      setErrorMsg(null);
      try {
        const [caps, health] = await Promise.all([
          systemApi.getCapabilities(),
          systemApi.getHealth(),
        ]);
        setCapabilities(caps);
        setHealthStatus(health);
      } catch (err: unknown) {
        const apiErr = err as ApiError;
        setErrorMsg(apiErr.message || 'Failed to probe backend capabilities.');
      } finally {
        setLoading(false);
      }
    };

    fetchSystemInfo();
  }, []);

  return (
    <PageContainer>
      <DashboardHero
        badgeLabel="System Administration & Audit"
        badgeDotColor="#38bdf8"
        badgeTextColor="#38bdf8"
        title="Infrastructure & Capability Probe"
        subtitle="Live telemetry of Spring Boot enterprise gateway, FastAPI inference microservice, and machine learning pipelines."
      />

      {errorMsg && (
        <div className="alert alert-danger" style={{ marginBottom: '1.5rem' }}>
          <AlertTriangle size={20} />
          <span>{errorMsg}</span>
        </div>
      )}

      {loading ? (
        <div className="card" style={{ padding: '3.5rem', textAlign: 'center', color: 'var(--neutral-400)' }}>
          <div
            style={{
              width: '36px',
              height: '36px',
              border: '3px solid var(--neutral-200)',
              borderTop: '3px solid #38bdf8',
              borderRadius: '50%',
              animation: 'spin 1s linear infinite',
              margin: '0 auto 0.75rem',
            }}
          />
          <span>Probing system endpoints & model capabilities...</span>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: '2rem' }}>
          {/* Health Status Cards */}
          <div className="grid grid-cols-2">
            <div className="card" style={{ display: 'flex', alignItems: 'center', gap: '1rem' }}>
              <div
                style={{
                  backgroundColor: 'var(--success-bg)',
                  border: '1px solid var(--success-border)',
                  width: '52px',
                  height: '52px',
                  borderRadius: 'var(--radius-md)',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  flexShrink: 0,
                }}
              >
                <Server size={26} color="var(--success)" />
              </div>
              <div>
                <div style={{ fontSize: '0.85rem', color: 'var(--neutral-400)', fontWeight: 600 }}>
                  Spring Boot Backend (Port 8080)
                </div>
                <div style={{ fontSize: '1.25rem', fontWeight: 700, color: 'var(--success)' }}>
                  {healthStatus?.status || 'UP'}
                </div>
              </div>
            </div>

            <div className="card" style={{ display: 'flex', alignItems: 'center', gap: '1rem' }}>
              <div
                style={{
                  backgroundColor: capabilities?.aiServiceHealthy ? 'var(--success-bg)' : 'var(--warning-bg)',
                  border: `1px solid ${capabilities?.aiServiceHealthy ? 'var(--success-border)' : 'var(--warning-border)'}`,
                  width: '52px',
                  height: '52px',
                  borderRadius: 'var(--radius-md)',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  flexShrink: 0,
                }}
              >
                <Cpu size={26} color={capabilities?.aiServiceHealthy ? 'var(--success)' : 'var(--warning)'} />
              </div>
              <div>
                <div style={{ fontSize: '0.85rem', color: 'var(--neutral-400)', fontWeight: 600 }}>
                  Analysis Microservice (Port 8000)
                </div>
                <div
                  style={{
                    fontSize: '1.25rem',
                    fontWeight: 700,
                    color: capabilities?.aiServiceHealthy ? 'var(--success)' : 'var(--warning)',
                  }}
                >
                  {capabilities?.aiServiceHealthy ? 'CONNECTED & HEALTHY' : 'OFFLINE / UNREACHABLE'}
                </div>
              </div>
            </div>
          </div>

          {/* Model Capabilities & Specs */}
          {capabilities && (
            <div className="card">
              <h3
                style={{
                  fontSize: '1.2rem',
                  marginBottom: '1.25rem',
                  display: 'flex',
                  alignItems: 'center',
                  gap: '0.5rem',
                  color: '#ffffff',
                }}
              >
                <Activity size={18} color="var(--primary)" /> Active Analysis Capabilities
              </h3>

              <div className="grid grid-cols-2" style={{ marginBottom: '1.5rem', fontSize: '0.9rem' }}>
                <div>
                  <div style={{ color: 'var(--neutral-400)', marginBottom: '0.2rem' }}>Service Identifier</div>
                  <div style={{ fontWeight: 600, color: '#f8fafc' }}>
                    {capabilities.serviceName} (v{capabilities.version})
                  </div>
                </div>
                <div>
                  <div style={{ color: 'var(--neutral-400)', marginBottom: '0.2rem' }}>Maximum Upload Limit</div>
                  <div style={{ fontWeight: 600, color: '#f8fafc' }}>
                    {capabilities.maxUploadSizeMb} MB per image scan
                  </div>
                </div>
                <div>
                  <div style={{ color: 'var(--neutral-400)', marginBottom: '0.2rem' }}>Accepted MIME Types</div>
                  <div style={{ fontWeight: 600, color: '#f8fafc' }}>
                    {capabilities.acceptedImageTypes.join(', ')}
                  </div>
                </div>
                <div>
                  <div style={{ color: 'var(--neutral-400)', marginBottom: '0.2rem' }}>Supported Languages</div>
                  <div style={{ fontWeight: 600, color: '#f8fafc' }}>
                    {capabilities.supportedLanguages.join(', ')} (English & Marathi)
                  </div>
                </div>
              </div>

              {/* Explicit Limitations Disclosures */}
              <div>
                <h4 style={{ fontSize: '0.95rem', color: 'var(--neutral-800)', marginBottom: '0.5rem' }}>
                  Statutory Model Limitations:
                </h4>
                <ul
                  style={{
                    listStyleType: 'disc',
                    paddingLeft: '1.5rem',
                    color: 'var(--neutral-700)',
                    fontSize: '0.85rem',
                    lineHeight: '1.6',
                  }}
                >
                  {capabilities.explicitLimitations.map((lim, idx) => (
                    <li key={idx}>{lim}</li>
                  ))}
                </ul>
              </div>
            </div>
          )}

          {/* Non-Implemented Capabilities Card */}
          <div
            className="card"
            style={{
              backgroundColor: 'rgba(255, 255, 255, 0.02)',
              border: '1px dashed var(--neutral-300)',
            }}
          >
            <div style={{ display: 'flex', alignItems: 'flex-start', gap: '0.75rem' }}>
              <Lock size={22} color="var(--neutral-400)" style={{ flexShrink: 0, marginTop: '2px' }} />
              <div>
                <h4 style={{ fontSize: '1rem', marginBottom: '0.3rem', color: '#f8fafc' }}>
                  User Management & Enterprise Audit UI (Phase 10 Scope)
                </h4>
                <p style={{ fontSize: '0.85rem', color: 'var(--neutral-400)', lineHeight: '1.5' }}>
                  Administrative user manipulation and raw database audit table browsing are intentionally unexposed in the Phase 9 web application to prevent fabricating unsupported backend endpoints. Authorization enforcement remains strictly maintained by Spring Security 6 RBAC filters on the backend.
                </p>
              </div>
            </div>
          </div>
        </div>
      )}
    </PageContainer>
  );
};

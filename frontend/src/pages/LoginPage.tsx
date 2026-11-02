import React, { useState } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';
import { LogIn, AlertCircle, CheckCircle, Sprout, KeyRound, User } from 'lucide-react';
import { ApiError } from '../types';

export const LoginPage: React.FC = () => {
  const { login } = useAuth();
  const { language, t } = useLanguage();
  const navigate = useNavigate();
  const location = useLocation();

  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const from = (location.state as { from?: { pathname: string } })?.from?.pathname || '/dashboard';

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!username.trim() || !password) {
      setErrorMsg(language === 'mr' ? 'कृपया वापरकर्ता नाव आणि पासवर्ड भरा' : 'Please provide username and password');
      return;
    }

    setLoading(true);
    setErrorMsg(null);
    try {
      await login(username.trim(), password);
      navigate(from, { replace: true });
    } catch (err: unknown) {
      const apiErr = err as ApiError;
      setErrorMsg(apiErr.message || (language === 'mr' ? 'लॉग इन अयशस्वी. कृपया माहिती तपासा.' : 'Login failed. Please check credentials.'));
    } finally {
      setLoading(false);
    }
  };

  const fillTestCredentials = (user: string, pass: string) => {
    setUsername(user);
    setPassword(pass);
    setErrorMsg(null);
  };

  return (
    <div
      className="container"
      style={{
        padding: '3rem 1rem',
        display: 'flex',
        justifyContent: 'center',
        alignItems: 'center',
        minHeight: 'calc(100vh - 220px)',
      }}
    >
      <div
        className="card"
        style={{
          maxWidth: '440px',
          width: '100%',
          padding: '2.5rem',
          backgroundColor: '#FFFFFF',
          boxShadow: 'var(--shadow-lg)',
          border: '1px solid rgba(37, 53, 42, 0.12)',
        }}
      >
        <div style={{ textAlign: 'center', marginBottom: '1.75rem' }}>
          <div style={{
            backgroundColor: 'var(--primary-light)',
            width: '54px',
            height: '54px',
            borderRadius: '12px',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            margin: '0 auto 0.75rem',
          }}>
            <Sprout size={30} color="var(--primary)" />
          </div>
          <h2 style={{ fontSize: '1.5rem', marginBottom: '0.25rem' }}>{t('login')}</h2>
          <p style={{ color: 'var(--neutral-600)', fontSize: '0.875rem' }}>
            {language === 'mr' ? 'तुमच्या खात्यात प्रवेश करा' : 'Sign in to access scans and advisories'}
          </p>
        </div>

        {errorMsg && (
          <div className="alert alert-danger" style={{ marginBottom: '1.25rem' }}>
            <AlertCircle size={18} style={{ flexShrink: 0, marginTop: '2px' }} />
            <span>{errorMsg}</span>
          </div>
        )}

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label className="form-label" htmlFor="username">
              {t('usernameLabel')}
            </label>
            <div style={{ position: 'relative' }}>
              <input
                id="username"
                type="text"
                className="form-input"
                placeholder={language === 'mr' ? 'उदा. farmer_ramesh' : 'e.g. farmer_ramesh'}
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                autoComplete="username"
                required
              />
            </div>
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="password">
              {t('passwordLabel')}
            </label>
            <input
              id="password"
              type="password"
              className="form-input"
              placeholder="••••••••"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              autoComplete="current-password"
              required
            />
          </div>

          <button
            type="submit"
            className="btn btn-primary"
            style={{ width: '100%', padding: '0.75rem', marginTop: '0.5rem' }}
            disabled={loading}
          >
            {loading ? (
              <span>{language === 'mr' ? 'प्रवेश करत आहे...' : 'Logging in...'}</span>
            ) : (
              <>
                <LogIn size={18} /> {t('login')}
              </>
            )}
          </button>
        </form>

        {/* Demo Test Credentials Box */}
        <div style={{
          marginTop: '1.75rem',
          padding: '1rem',
          backgroundColor: 'rgba(16, 46, 27, 0.7)',
          borderRadius: '10px',
          border: '1px solid var(--border-medium)',
          fontSize: '0.825rem',
        }}>
          <div style={{ fontWeight: 600, color: '#f8fafc', marginBottom: '0.6rem', display: 'flex', alignItems: 'center', gap: '0.4rem' }}>
            <KeyRound size={15} color="var(--primary)" /> Quick Demo Accounts:
          </div>
          <div style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap' }}>
            <button
              type="button"
              onClick={() => fillTestCredentials('farmer_ramesh', 'Pomegranate@2026')}
              style={{
                background: 'rgba(34, 197, 94, 0.15)',
                border: '1px solid rgba(34, 197, 94, 0.35)',
                padding: '0.4rem 0.75rem',
                borderRadius: '6px',
                cursor: 'pointer',
                fontSize: '0.8rem',
                color: '#4ade80',
                fontWeight: 600,
                transition: 'all 0.2s ease',
              }}
              title="Role: Farmer (Marathi/English scans)"
            >
              Farmer (ramesh)
            </button>
            <button
              type="button"
              onClick={() => fillTestCredentials('expert_sharma', 'Pomegranate@2026')}
              style={{
                background: 'rgba(245, 158, 11, 0.15)',
                border: '1px solid rgba(245, 158, 11, 0.35)',
                padding: '0.4rem 0.75rem',
                borderRadius: '6px',
                cursor: 'pointer',
                fontSize: '0.8rem',
                color: '#fbbf24',
                fontWeight: 600,
                transition: 'all 0.2s ease',
              }}
              title="Role: Agronomist Expert (Triage & review)"
            >
              Expert (dr. sharma)
            </button>
            <button
              type="button"
              onClick={() => fillTestCredentials('admin_system', 'Pomegranate@2026')}
              style={{
                background: 'rgba(56, 189, 248, 0.15)',
                border: '1px solid rgba(56, 189, 248, 0.35)',
                padding: '0.4rem 0.75rem',
                borderRadius: '6px',
                cursor: 'pointer',
                fontSize: '0.8rem',
                color: '#38bdf8',
                fontWeight: 600,
                transition: 'all 0.2s ease',
              }}
              title="Role: System Administrator (Platform & users)"
            >
              Admin (system)
            </button>
          </div>
        </div>

        <div style={{ textAlign: 'center', marginTop: '1.5rem', fontSize: '0.875rem' }}>
          <Link to="/register" style={{ fontWeight: 600 }}>
            {t('dontHaveAccount')}
          </Link>
        </div>
      </div>
    </div>
  );
};

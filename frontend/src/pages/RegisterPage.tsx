import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';
import { UserPlus, AlertCircle, Sprout } from 'lucide-react';
import { ApiError } from '../types';

export const RegisterPage: React.FC = () => {
  const { register } = useAuth();
  const { language, t } = useLanguage();
  const navigate = useNavigate();

  const [username, setUsername] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [fullName, setFullName] = useState('');
  const [phoneNumber, setPhoneNumber] = useState('');
  const [preferredLang, setPreferredLang] = useState<'en' | 'mr'>(language);

  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!username.trim() || !email.trim() || !password || !fullName.trim()) {
      setErrorMsg(language === 'mr' ? 'कृपया सर्व आवश्यक रकाने भरा' : 'Please fill all required fields');
      return;
    }

    if (password.length < 8) {
      setErrorMsg(language === 'mr' ? 'पासवर्ड किमान ८ अक्षरांचा असावा' : 'Password must be at least 8 characters');
      return;
    }

    setLoading(true);
    setErrorMsg(null);
    try {
      await register({
        username: username.trim(),
        email: email.trim(),
        password,
        fullName: fullName.trim(),
        phoneNumber: phoneNumber.trim() || undefined,
        preferredLanguage: preferredLang,
      });
      navigate('/dashboard');
    } catch (err: unknown) {
      const apiErr = err as ApiError;
      setErrorMsg(apiErr.message || (language === 'mr' ? 'नोंदणी अयशस्वी. कृपया माहिती तपासा.' : 'Registration failed.'));
    } finally {
      setLoading(false);
    }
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
          maxWidth: '480px',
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
          <h2 style={{ fontSize: '1.5rem', marginBottom: '0.25rem' }}>{t('register')}</h2>
          <p style={{ color: 'var(--neutral-600)', fontSize: '0.875rem' }}>
            {language === 'mr' ? 'शेतकरी खात्यासाठी त्वरित नोंदणी करा' : 'Create your farmer account for disease scanning'}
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
            <label className="form-label" htmlFor="fullName">
              {t('fullNameLabel')} *
            </label>
            <input
              id="fullName"
              type="text"
              className="form-input"
              placeholder={language === 'mr' ? 'उदा. रमेश पाटील' : 'e.g. Ramesh Patil'}
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              required
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="username">
              {t('usernameLabel')} *
            </label>
            <input
              id="username"
              type="text"
              className="form-input"
              placeholder={language === 'mr' ? 'उदा. farmer_ramesh' : 'e.g. farmer_ramesh'}
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              required
              minLength={3}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="email">
              {t('emailLabel')} *
            </label>
            <input
              id="email"
              type="email"
              className="form-input"
              placeholder="farmer@example.com"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="password">
              {t('passwordLabel')} (Min 8 chars) *
            </label>
            <input
              id="password"
              type="password"
              className="form-input"
              placeholder="••••••••"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
              minLength={8}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="phone">
              {t('phoneLabel')}
            </label>
            <input
              id="phone"
              type="tel"
              className="form-input"
              placeholder="+91 9876543210"
              value={phoneNumber}
              onChange={(e) => setPhoneNumber(e.target.value)}
            />
          </div>

          <div className="form-group">
            <label className="form-label" htmlFor="preferredLang">
              {language === 'mr' ? 'पसंतीची भाषा' : 'Preferred Language'}
            </label>
            <select
              id="preferredLang"
              className="form-select"
              value={preferredLang}
              onChange={(e) => setPreferredLang(e.target.value as 'en' | 'mr')}
            >
              <option value="en">English</option>
              <option value="mr">मराठी (Marathi)</option>
            </select>
          </div>

          <button
            type="submit"
            className="btn btn-primary"
            style={{ width: '100%', padding: '0.75rem', marginTop: '0.5rem' }}
            disabled={loading}
          >
            {loading ? (
              <span>{language === 'mr' ? 'नोंदणी करत आहे...' : 'Registering...'}</span>
            ) : (
              <>
                <UserPlus size={18} /> {t('register')}
              </>
            )}
          </button>
        </form>

        <div style={{ textAlign: 'center', marginTop: '1.5rem', fontSize: '0.875rem' }}>
          <Link to="/login" style={{ fontWeight: 600 }}>
            {t('alreadyHaveAccount')}
          </Link>
        </div>
      </div>
    </div>
  );
};

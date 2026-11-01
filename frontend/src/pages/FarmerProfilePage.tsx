import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useLanguage, Language } from '../context/LanguageContext';
import { authApi, scanApi } from '../services/api';
import { marketplaceService } from '../services/marketplaceService';
import { PageContainer, DashboardHero } from '../components/layout';
import {
  User,
  Shield,
  Sprout,
  Save,
  KeyRound,
  CheckCircle2,
  AlertCircle,
  Scan,
  FileText,
  ShoppingBag,
  ArrowRight,
  Phone,
  Mail,
  MapPin,
  Trees,
  Droplets,
  Calendar,
} from 'lucide-react';

interface FarmDetails {
  location: string;
  variety: string;
  orchardSize: string;
  plantationAge: string;
  irrigationType: string;
}

const DEFAULT_FARM_DETAILS: FarmDetails = {
  location: 'Solapur, Maharashtra',
  variety: 'Bhagwa (Sindhuri)',
  orchardSize: '4.5',
  plantationAge: '5',
  irrigationType: 'Drip Irrigation',
};

export const FarmerProfilePage: React.FC = () => {
  const { user, updateProfile } = useAuth();
  const { language, setLanguage, t } = useLanguage();

  // Personal info state
  const [fullName, setFullName] = useState(user?.fullName || '');
  const [phoneNumber, setPhoneNumber] = useState(user?.phoneNumber || '');
  const [preferredLang, setPreferredLang] = useState<Language>(
    (user?.preferredLanguage as Language) || language
  );
  const [savingProfile, setSavingProfile] = useState(false);
  const [profileSuccess, setProfileSuccess] = useState<string | null>(null);
  const [profileError, setProfileError] = useState<string | null>(null);

  // Farm details state (cached in localStorage keyed by user id)
  const farmStorageKey = `pomeshield_farm_${user?.id || 'default'}`;
  const [farmDetails, setFarmDetails] = useState<FarmDetails>(() => {
    try {
      const saved = localStorage.getItem(farmStorageKey);
      return saved ? JSON.parse(saved) : DEFAULT_FARM_DETAILS;
    } catch {
      return DEFAULT_FARM_DETAILS;
    }
  });
  const [savingFarm, setSavingFarm] = useState(false);
  const [farmSuccess, setFarmSuccess] = useState<string | null>(null);

  // Password change state
  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [changingPassword, setChangingPassword] = useState(false);
  const [passwordSuccess, setPasswordSuccess] = useState<string | null>(null);
  const [passwordError, setPasswordError] = useState<string | null>(null);

  // Activity stats
  const [stats, setStats] = useState({
    scanCount: 0,
    treatmentCount: 0,
    orderCount: 0,
    loading: true,
  });

  const initializedUserIdRef = React.useRef<number | undefined>(user?.id);
  useEffect(() => {
    if (user && initializedUserIdRef.current !== user.id) {
      initializedUserIdRef.current = user.id;
      setFullName(user.fullName || '');
      setPhoneNumber(user.phoneNumber || '');
      if (user.preferredLanguage) {
        setPreferredLang(user.preferredLanguage as Language);
      }
    }
  }, [user]);

  // Load farmer activity stats
  useEffect(() => {
    let isMounted = true;
    const fetchStats = async () => {
      try {
        const [scans, requests, orders] = await Promise.allSettled([
          scanApi.getScans(true),
          marketplaceService.getFarmerTreatmentRequests(),
          marketplaceService.getFarmerOrders(),
        ]);

        if (isMounted) {
          setStats({
            scanCount: scans.status === 'fulfilled' ? scans.value.length : 0,
            treatmentCount: requests.status === 'fulfilled' ? requests.value.length : 0,
            orderCount: orders.status === 'fulfilled' ? orders.value.length : 0,
            loading: false,
          });
        }
      } catch {
        if (isMounted) {
          setStats((prev) => ({ ...prev, loading: false }));
        }
      }
    };

    fetchStats();
    return () => {
      isMounted = false;
    };
  }, []);

  const handleUpdateProfile = async (e: React.FormEvent) => {
    e.preventDefault();
    setSavingProfile(true);
    setProfileSuccess(null);
    setProfileError(null);

    try {
      await updateProfile({
        fullName: fullName.trim(),
        phoneNumber: phoneNumber.trim(),
        preferredLanguage: preferredLang,
      });
      // Synchronize language context if user changed preferred language
      if (preferredLang !== language) {
        setLanguage(preferredLang);
      }
      setProfileSuccess(t('profileUpdated'));
      setTimeout(() => setProfileSuccess(null), 4000);
    } catch (err: unknown) {
      const message = err instanceof Error ? err.message : 'Failed to update profile';
      setProfileError(message);
    } finally {
      setSavingProfile(false);
    }
  };

  const handleSaveFarm = (e: React.FormEvent) => {
    e.preventDefault();
    setSavingFarm(true);
    setFarmSuccess(null);
    try {
      localStorage.setItem(farmStorageKey, JSON.stringify(farmDetails));
      setFarmSuccess(t('farmSaved'));
      setTimeout(() => setFarmSuccess(null), 4000);
    } finally {
      setSavingFarm(false);
    }
  };

  const handleChangePassword = async (e: React.FormEvent) => {
    e.preventDefault();
    setPasswordSuccess(null);
    setPasswordError(null);

    if (newPassword.length < 8) {
      setPasswordError(t('passwordTooShort'));
      return;
    }

    if (newPassword !== confirmPassword) {
      setPasswordError(t('passwordMismatch'));
      return;
    }

    setChangingPassword(true);
    try {
      await authApi.changePassword({
        currentPassword,
        newPassword,
      });
      setPasswordSuccess(t('passwordChanged'));
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
      setTimeout(() => setPasswordSuccess(null), 4000);
    } catch (err: unknown) {
      const message =
        err && typeof err === 'object' && 'message' in err
          ? String((err as { message: string }).message)
          : 'Failed to update password. Verify current password.';
      setPasswordError(message);
    } finally {
      setChangingPassword(false);
    }
  };

  const roleLabel =
    user?.role === 'ROLE_ADMIN'
      ? t('roleAdmin')
      : user?.role === 'ROLE_EXPERT'
      ? t('roleExpert')
      : t('roleFarmer');

  const formattedDate = user?.createdAt
    ? new Date(user.createdAt).toLocaleDateString(language === 'mr' ? 'mr-IN' : 'en-US', {
        year: 'numeric',
        month: 'short',
        day: 'numeric',
      })
    : '2026';

  return (
    <PageContainer>
      {/* Hero Header */}
      <DashboardHero
        badgeLabel={roleLabel}
        badgeDotColor="#22c55e"
        badgeTextColor="#4ade80"
        title={user?.fullName || user?.username || t('myProfile')}
        subtitle={t('profileSub')}
      />

      {/* Activity Stats Ribbon */}
      <div
        style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))',
          gap: '1rem',
          margin: '1.5rem 0 2rem',
        }}
      >
        <div
          style={{
            background: 'var(--bg-surface-elevated)',
            border: '1px solid var(--border-medium)',
            borderRadius: 'var(--radius-lg)',
            padding: '1.25rem',
            display: 'flex',
            alignItems: 'center',
            gap: '1rem',
          }}
        >
          <div
            style={{
              width: '44px',
              height: '44px',
              borderRadius: 'var(--radius-md)',
              background: 'rgba(34, 197, 94, 0.15)',
              color: 'var(--primary-emerald)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            <Scan size={22} />
          </div>
          <div>
            <div style={{ fontSize: '0.775rem', color: 'var(--text-muted)', textTransform: 'uppercase', letterSpacing: '0.05em' }}>
              {t('totalScans')}
            </div>
            <div style={{ fontSize: '1.5rem', fontWeight: 700, color: 'var(--text-primary)' }}>
              {stats.loading ? '...' : stats.scanCount}
            </div>
          </div>
        </div>

        <div
          style={{
            background: 'var(--bg-surface-elevated)',
            border: '1px solid var(--border-medium)',
            borderRadius: 'var(--radius-lg)',
            padding: '1.25rem',
            display: 'flex',
            alignItems: 'center',
            gap: '1rem',
          }}
        >
          <div
            style={{
              width: '44px',
              height: '44px',
              borderRadius: 'var(--radius-md)',
              background: 'rgba(245, 158, 11, 0.15)',
              color: 'var(--accent-amber)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            <FileText size={22} />
          </div>
          <div>
            <div style={{ fontSize: '0.775rem', color: 'var(--text-muted)', textTransform: 'uppercase', letterSpacing: '0.05em' }}>
              {t('activeRequests')}
            </div>
            <div style={{ fontSize: '1.5rem', fontWeight: 700, color: 'var(--text-primary)' }}>
              {stats.loading ? '...' : stats.treatmentCount}
            </div>
          </div>
        </div>

        <div
          style={{
            background: 'var(--bg-surface-elevated)',
            border: '1px solid var(--border-medium)',
            borderRadius: 'var(--radius-lg)',
            padding: '1.25rem',
            display: 'flex',
            alignItems: 'center',
            gap: '1rem',
          }}
        >
          <div
            style={{
              width: '44px',
              height: '44px',
              borderRadius: 'var(--radius-md)',
              background: 'rgba(56, 189, 248, 0.15)',
              color: 'var(--info)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            <ShoppingBag size={22} />
          </div>
          <div>
            <div style={{ fontSize: '0.775rem', color: 'var(--text-muted)', textTransform: 'uppercase', letterSpacing: '0.05em' }}>
              {t('orderCount')}
            </div>
            <div style={{ fontSize: '1.5rem', fontWeight: 700, color: 'var(--text-primary)' }}>
              {stats.loading ? '...' : stats.orderCount}
            </div>
          </div>
        </div>

        <div
          style={{
            background: 'var(--bg-surface-elevated)',
            border: '1px solid var(--border-medium)',
            borderRadius: 'var(--radius-lg)',
            padding: '1.25rem',
            display: 'flex',
            alignItems: 'center',
            gap: '1rem',
          }}
        >
          <div
            style={{
              width: '44px',
              height: '44px',
              borderRadius: 'var(--radius-md)',
              background: 'rgba(244, 63, 94, 0.15)',
              color: 'var(--accent-pomegranate)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            <Calendar size={22} />
          </div>
          <div>
            <div style={{ fontSize: '0.775rem', color: 'var(--text-muted)', textTransform: 'uppercase', letterSpacing: '0.05em' }}>
              {t('memberSince')}
            </div>
            <div style={{ fontSize: '1.05rem', fontWeight: 600, color: 'var(--text-primary)', marginTop: '0.2rem' }}>
              {formattedDate}
            </div>
          </div>
        </div>
      </div>

      {/* Main Form Cards Grid */}
      <div
        style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(360px, 1fr))',
          gap: '1.75rem',
          marginBottom: '2rem',
        }}
      >
        {/* 1. Personal Information Card */}
        <section
          style={{
            background: 'var(--bg-surface-elevated)',
            border: '1px solid var(--border-medium)',
            borderRadius: 'var(--radius-lg)',
            padding: '1.75rem',
            display: 'flex',
            flexDirection: 'column',
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', marginBottom: '1.25rem' }}>
            <div
              style={{
                width: '38px',
                height: '38px',
                borderRadius: 'var(--radius-md)',
                background: 'rgba(34, 197, 94, 0.15)',
                color: 'var(--primary-emerald)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
              }}
            >
              <User size={20} />
            </div>
            <div>
              <h2 style={{ fontSize: '1.15rem', fontWeight: 700, color: 'var(--text-primary)', margin: 0 }}>
                {t('personalInfo')}
              </h2>
              <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
                {t('roleLabel')}: <strong style={{ color: 'var(--primary-emerald)' }}>{roleLabel}</strong>
              </span>
            </div>
          </div>

          {profileSuccess && (
            <div
              style={{
                background: 'var(--success-bg)',
                border: '1px solid var(--success-border)',
                color: 'var(--success)',
                padding: '0.75rem 1rem',
                borderRadius: 'var(--radius-md)',
                fontSize: '0.875rem',
                display: 'flex',
                alignItems: 'center',
                gap: '0.5rem',
                marginBottom: '1rem',
              }}
            >
              <CheckCircle2 size={16} />
              <span>{profileSuccess}</span>
            </div>
          )}

          {profileError && (
            <div
              style={{
                background: 'var(--danger-bg)',
                border: '1px solid var(--danger-border)',
                color: 'var(--danger)',
                padding: '0.75rem 1rem',
                borderRadius: 'var(--radius-md)',
                fontSize: '0.875rem',
                display: 'flex',
                alignItems: 'center',
                gap: '0.5rem',
                marginBottom: '1rem',
              }}
            >
              <AlertCircle size={16} />
              <span>{profileError}</span>
            </div>
          )}

          <form onSubmit={handleUpdateProfile} style={{ display: 'flex', flexDirection: 'column', gap: '1rem', flex: 1 }}>
            <div>
              <label
                htmlFor="prof-fullname"
                style={{ display: 'block', fontSize: '0.85rem', fontWeight: 600, color: 'var(--text-secondary)', marginBottom: '0.35rem' }}
              >
                {t('fullName')} *
              </label>
              <input
                id="prof-fullname"
                type="text"
                required
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                style={{
                  width: '100%',
                  padding: '0.65rem 0.85rem',
                  borderRadius: 'var(--radius-md)',
                  background: 'var(--bg-canvas-subtle)',
                  border: '1px solid var(--border-medium)',
                  color: 'var(--text-primary)',
                  fontSize: '0.9rem',
                }}
              />
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '0.75rem' }}>
              <div>
                <label
                  htmlFor="prof-username"
                  style={{ display: 'block', fontSize: '0.85rem', fontWeight: 600, color: 'var(--text-muted)', marginBottom: '0.35rem' }}
                >
                  {t('username')}
                </label>
                <input
                  id="prof-username"
                  type="text"
                  disabled
                  value={user?.username || ''}
                  style={{
                    width: '100%',
                    padding: '0.65rem 0.85rem',
                    borderRadius: 'var(--radius-md)',
                    background: 'rgba(0,0,0,0.25)',
                    border: '1px solid var(--border-subtle)',
                    color: 'var(--text-muted)',
                    fontSize: '0.9rem',
                    cursor: 'not-allowed',
                  }}
                />
              </div>

              <div>
                <label
                  htmlFor="prof-email"
                  style={{ display: 'block', fontSize: '0.85rem', fontWeight: 600, color: 'var(--text-muted)', marginBottom: '0.35rem' }}
                >
                  {t('email')}
                </label>
                <div style={{ position: 'relative' }}>
                  <input
                    id="prof-email"
                    type="email"
                    disabled
                    value={user?.email || ''}
                    style={{
                      width: '100%',
                      padding: '0.65rem 0.85rem',
                      borderRadius: 'var(--radius-md)',
                      background: 'rgba(0,0,0,0.25)',
                      border: '1px solid var(--border-subtle)',
                      color: 'var(--text-muted)',
                      fontSize: '0.85rem',
                      cursor: 'not-allowed',
                    }}
                  />
                </div>
              </div>
            </div>

            <div>
              <label
                htmlFor="prof-phone"
                style={{ display: 'block', fontSize: '0.85rem', fontWeight: 600, color: 'var(--text-secondary)', marginBottom: '0.35rem' }}
              >
                {t('phoneNumber')}
              </label>
              <div style={{ position: 'relative', display: 'flex', alignItems: 'center' }}>
                <Phone size={15} style={{ position: 'absolute', left: '0.75rem', color: 'var(--text-muted)' }} />
                <input
                  id="prof-phone"
                  type="tel"
                  placeholder="+919876543210"
                  value={phoneNumber}
                  onChange={(e) => setPhoneNumber(e.target.value)}
                  style={{
                    width: '100%',
                    padding: '0.65rem 0.85rem 0.65rem 2.2rem',
                    borderRadius: 'var(--radius-md)',
                    background: 'var(--bg-canvas-subtle)',
                    border: '1px solid var(--border-medium)',
                    color: 'var(--text-primary)',
                    fontSize: '0.9rem',
                  }}
                />
              </div>
            </div>

            <div>
              <label
                htmlFor="prof-lang"
                style={{ display: 'block', fontSize: '0.85rem', fontWeight: 600, color: 'var(--text-secondary)', marginBottom: '0.35rem' }}
              >
                {t('preferredLanguage')}
              </label>
              <select
                id="prof-lang"
                value={preferredLang}
                onChange={(e) => setPreferredLang(e.target.value as Language)}
                style={{
                  width: '100%',
                  padding: '0.65rem 0.85rem',
                  borderRadius: 'var(--radius-md)',
                  background: 'var(--bg-canvas-subtle)',
                  border: '1px solid var(--border-medium)',
                  color: 'var(--text-primary)',
                  fontSize: '0.9rem',
                }}
              >
                <option value="en">English (Solapur Advisory Standard)</option>
                <option value="mr">मराठी (महाराष्ट्र कृषी विभाग)</option>
              </select>
            </div>

            <div style={{ marginTop: 'auto', paddingTop: '1rem' }}>
              <button
                type="submit"
                aria-label="save-personal-info"
                disabled={savingProfile}
                style={{
                  width: '100%',
                  display: 'inline-flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  gap: '0.5rem',
                  padding: '0.75rem 1.25rem',
                  background: 'var(--primary-emerald)',
                  color: '#04160a',
                  fontWeight: 700,
                  fontSize: '0.9rem',
                  borderRadius: 'var(--radius-md)',
                  border: 'none',
                  cursor: savingProfile ? 'not-allowed' : 'pointer',
                  transition: 'background 0.2s ease',
                  opacity: savingProfile ? 0.75 : 1,
                }}
              >
                <Save size={16} />
                <span>{savingProfile ? t('saving') : t('saveChanges')}</span>
              </button>
            </div>
          </form>
        </section>

        {/* 2. Pomegranate Orchard Specifications Card */}
        <section
          style={{
            background: 'var(--bg-surface-elevated)',
            border: '1px solid var(--border-medium)',
            borderRadius: 'var(--radius-lg)',
            padding: '1.75rem',
            display: 'flex',
            flexDirection: 'column',
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', marginBottom: '1.25rem' }}>
            <div
              style={{
                width: '38px',
                height: '38px',
                borderRadius: 'var(--radius-md)',
                background: 'rgba(244, 63, 94, 0.15)',
                color: 'var(--accent-pomegranate)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
              }}
            >
              <Sprout size={20} />
            </div>
            <div>
              <h2 style={{ fontSize: '1.15rem', fontWeight: 700, color: 'var(--text-primary)', margin: 0 }}>
                {t('farmDetails')}
              </h2>
              <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
                Field conditions for tailored ICAR-NRCP guidance
              </span>
            </div>
          </div>

          {farmSuccess && (
            <div
              style={{
                background: 'var(--success-bg)',
                border: '1px solid var(--success-border)',
                color: 'var(--success)',
                padding: '0.75rem 1rem',
                borderRadius: 'var(--radius-md)',
                fontSize: '0.875rem',
                display: 'flex',
                alignItems: 'center',
                gap: '0.5rem',
                marginBottom: '1rem',
              }}
            >
              <CheckCircle2 size={16} />
              <span>{farmSuccess}</span>
            </div>
          )}

          <form onSubmit={handleSaveFarm} style={{ display: 'flex', flexDirection: 'column', gap: '1rem', flex: 1 }}>
            <div>
              <label
                htmlFor="farm-loc"
                style={{ display: 'block', fontSize: '0.85rem', fontWeight: 600, color: 'var(--text-secondary)', marginBottom: '0.35rem' }}
              >
                {t('farmLocation')}
              </label>
              <div style={{ position: 'relative', display: 'flex', alignItems: 'center' }}>
                <MapPin size={15} style={{ position: 'absolute', left: '0.75rem', color: 'var(--text-muted)' }} />
                <input
                  id="farm-loc"
                  type="text"
                  value={farmDetails.location}
                  onChange={(e) => setFarmDetails({ ...farmDetails, location: e.target.value })}
                  placeholder="e.g. Sangola, Solapur"
                  style={{
                    width: '100%',
                    padding: '0.65rem 0.85rem 0.65rem 2.2rem',
                    borderRadius: 'var(--radius-md)',
                    background: 'var(--bg-canvas-subtle)',
                    border: '1px solid var(--border-medium)',
                    color: 'var(--text-primary)',
                    fontSize: '0.9rem',
                  }}
                />
              </div>
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: '1.2fr 0.8fr', gap: '0.75rem' }}>
              <div>
                <label
                  htmlFor="farm-var"
                  style={{ display: 'block', fontSize: '0.85rem', fontWeight: 600, color: 'var(--text-secondary)', marginBottom: '0.35rem' }}
                >
                  {t('variety')}
                </label>
                <select
                  id="farm-var"
                  value={farmDetails.variety}
                  onChange={(e) => setFarmDetails({ ...farmDetails, variety: e.target.value })}
                  style={{
                    width: '100%',
                    padding: '0.65rem 0.85rem',
                    borderRadius: 'var(--radius-md)',
                    background: 'var(--bg-canvas-subtle)',
                    border: '1px solid var(--border-medium)',
                    color: 'var(--text-primary)',
                    fontSize: '0.875rem',
                  }}
                >
                  <option value="Bhagwa (Sindhuri)">Bhagwa (Sindhuri)</option>
                  <option value="Arakta">Arakta</option>
                  <option value="Ganesh">Ganesh</option>
                  <option value="Mridula">Mridula</option>
                  <option value="Ruby">Ruby</option>
                  <option value="Phule Arakta">Phule Arakta</option>
                </select>
              </div>

              <div>
                <label
                  htmlFor="farm-size"
                  style={{ display: 'block', fontSize: '0.85rem', fontWeight: 600, color: 'var(--text-secondary)', marginBottom: '0.35rem' }}
                >
                  {t('orchardSize')}
                </label>
                <div style={{ position: 'relative', display: 'flex', alignItems: 'center' }}>
                  <Trees size={15} style={{ position: 'absolute', left: '0.75rem', color: 'var(--text-muted)' }} />
                  <input
                    id="farm-size"
                    type="number"
                    step="0.1"
                    min="0.1"
                    value={farmDetails.orchardSize}
                    onChange={(e) => setFarmDetails({ ...farmDetails, orchardSize: e.target.value })}
                    style={{
                      width: '100%',
                      padding: '0.65rem 0.85rem 0.65rem 2.2rem',
                      borderRadius: 'var(--radius-md)',
                      background: 'var(--bg-canvas-subtle)',
                      border: '1px solid var(--border-medium)',
                      color: 'var(--text-primary)',
                      fontSize: '0.9rem',
                    }}
                  />
                </div>
              </div>
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '0.75rem' }}>
              <div>
                <label
                  htmlFor="farm-age"
                  style={{ display: 'block', fontSize: '0.85rem', fontWeight: 600, color: 'var(--text-secondary)', marginBottom: '0.35rem' }}
                >
                  {t('plantationAge')}
                </label>
                <input
                  id="farm-age"
                  type="number"
                  min="0"
                  max="50"
                  value={farmDetails.plantationAge}
                  onChange={(e) => setFarmDetails({ ...farmDetails, plantationAge: e.target.value })}
                  style={{
                    width: '100%',
                    padding: '0.65rem 0.85rem',
                    borderRadius: 'var(--radius-md)',
                    background: 'var(--bg-canvas-subtle)',
                    border: '1px solid var(--border-medium)',
                    color: 'var(--text-primary)',
                    fontSize: '0.9rem',
                  }}
                />
              </div>

              <div>
                <label
                  htmlFor="farm-irrig"
                  style={{ display: 'block', fontSize: '0.85rem', fontWeight: 600, color: 'var(--text-secondary)', marginBottom: '0.35rem' }}
                >
                  {t('irrigationType')}
                </label>
                <div style={{ position: 'relative', display: 'flex', alignItems: 'center' }}>
                  <Droplets size={14} style={{ position: 'absolute', left: '0.75rem', color: 'var(--text-muted)' }} />
                  <select
                    id="farm-irrig"
                    value={farmDetails.irrigationType}
                    onChange={(e) => setFarmDetails({ ...farmDetails, irrigationType: e.target.value })}
                    style={{
                      width: '100%',
                      padding: '0.65rem 0.85rem 0.65rem 2.2rem',
                      borderRadius: 'var(--radius-md)',
                      background: 'var(--bg-canvas-subtle)',
                      border: '1px solid var(--border-medium)',
                      color: 'var(--text-primary)',
                      fontSize: '0.85rem',
                    }}
                  >
                    <option value="Drip Irrigation">Drip Irrigation</option>
                    <option value="Inline Micro-Drippers">Inline Micro-Drippers</option>
                    <option value="Basin / Flood">Basin / Flood</option>
                    <option value="Sprinkler">Sprinkler</option>
                  </select>
                </div>
              </div>
            </div>

            <div style={{ marginTop: 'auto', paddingTop: '1rem' }}>
              <button
                type="submit"
                aria-label="save-farm-details"
                disabled={savingFarm}
                style={{
                  width: '100%',
                  display: 'inline-flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  gap: '0.5rem',
                  padding: '0.75rem 1.25rem',
                  background: 'rgba(244, 63, 94, 0.2)',
                  border: '1px solid var(--border-ruby)',
                  color: '#fda4af',
                  fontWeight: 700,
                  fontSize: '0.9rem',
                  borderRadius: 'var(--radius-md)',
                  cursor: savingFarm ? 'not-allowed' : 'pointer',
                  transition: 'background 0.2s ease',
                }}
              >
                <Save size={16} />
                <span>{savingFarm ? t('saving') : t('saveChanges')}</span>
              </button>
            </div>
          </form>
        </section>

        {/* 3. Account Security & Password Card */}
        <section
          style={{
            background: 'var(--bg-surface-elevated)',
            border: '1px solid var(--border-medium)',
            borderRadius: 'var(--radius-lg)',
            padding: '1.75rem',
            display: 'flex',
            flexDirection: 'column',
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', marginBottom: '1.25rem' }}>
            <div
              style={{
                width: '38px',
                height: '38px',
                borderRadius: 'var(--radius-md)',
                background: 'rgba(56, 189, 248, 0.15)',
                color: 'var(--info)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
              }}
            >
              <Shield size={20} />
            </div>
            <div>
              <h2 style={{ fontSize: '1.15rem', fontWeight: 700, color: 'var(--text-primary)', margin: 0 }}>
                {t('security')}
              </h2>
              <span style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
                BCrypt-secured credential management
              </span>
            </div>
          </div>

          {passwordSuccess && (
            <div
              style={{
                background: 'var(--success-bg)',
                border: '1px solid var(--success-border)',
                color: 'var(--success)',
                padding: '0.75rem 1rem',
                borderRadius: 'var(--radius-md)',
                fontSize: '0.875rem',
                display: 'flex',
                alignItems: 'center',
                gap: '0.5rem',
                marginBottom: '1rem',
              }}
            >
              <CheckCircle2 size={16} />
              <span>{passwordSuccess}</span>
            </div>
          )}

          {passwordError && (
            <div
              style={{
                background: 'var(--danger-bg)',
                border: '1px solid var(--danger-border)',
                color: 'var(--danger)',
                padding: '0.75rem 1rem',
                borderRadius: 'var(--radius-md)',
                fontSize: '0.875rem',
                display: 'flex',
                alignItems: 'center',
                gap: '0.5rem',
                marginBottom: '1rem',
              }}
            >
              <AlertCircle size={16} />
              <span>{passwordError}</span>
            </div>
          )}

          <form onSubmit={handleChangePassword} style={{ display: 'flex', flexDirection: 'column', gap: '1rem', flex: 1 }}>
            <div>
              <label
                htmlFor="pwd-curr"
                style={{ display: 'block', fontSize: '0.85rem', fontWeight: 600, color: 'var(--text-secondary)', marginBottom: '0.35rem' }}
              >
                {t('currentPassword')} *
              </label>
              <input
                id="pwd-curr"
                type="password"
                required
                autoComplete="current-password"
                value={currentPassword}
                onChange={(e) => setCurrentPassword(e.target.value)}
                style={{
                  width: '100%',
                  padding: '0.65rem 0.85rem',
                  borderRadius: 'var(--radius-md)',
                  background: 'var(--bg-canvas-subtle)',
                  border: '1px solid var(--border-medium)',
                  color: 'var(--text-primary)',
                  fontSize: '0.9rem',
                }}
              />
            </div>

            <div>
              <label
                htmlFor="pwd-new"
                style={{ display: 'block', fontSize: '0.85rem', fontWeight: 600, color: 'var(--text-secondary)', marginBottom: '0.35rem' }}
              >
                {t('newPassword')} *
              </label>
              <input
                id="pwd-new"
                type="password"
                required
                autoComplete="new-password"
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                placeholder="Min 8 characters with upper, lower, number"
                style={{
                  width: '100%',
                  padding: '0.65rem 0.85rem',
                  borderRadius: 'var(--radius-md)',
                  background: 'var(--bg-canvas-subtle)',
                  border: '1px solid var(--border-medium)',
                  color: 'var(--text-primary)',
                  fontSize: '0.9rem',
                }}
              />
            </div>

            <div>
              <label
                htmlFor="pwd-confirm"
                style={{ display: 'block', fontSize: '0.85rem', fontWeight: 600, color: 'var(--text-secondary)', marginBottom: '0.35rem' }}
              >
                {t('confirmPassword')} *
              </label>
              <input
                id="pwd-confirm"
                type="password"
                required
                autoComplete="new-password"
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
                style={{
                  width: '100%',
                  padding: '0.65rem 0.85rem',
                  borderRadius: 'var(--radius-md)',
                  background: 'var(--bg-canvas-subtle)',
                  border: '1px solid var(--border-medium)',
                  color: 'var(--text-primary)',
                  fontSize: '0.9rem',
                }}
              />
            </div>

            <div style={{ marginTop: 'auto', paddingTop: '1rem' }}>
              <button
                type="submit"
                disabled={changingPassword}
                style={{
                  width: '100%',
                  display: 'inline-flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  gap: '0.5rem',
                  padding: '0.75rem 1.25rem',
                  background: 'rgba(56, 189, 248, 0.2)',
                  border: '1px solid var(--info-border)',
                  color: '#7dd3fc',
                  fontWeight: 700,
                  fontSize: '0.9rem',
                  borderRadius: 'var(--radius-md)',
                  cursor: changingPassword ? 'not-allowed' : 'pointer',
                  transition: 'background 0.2s ease',
                }}
              >
                <KeyRound size={16} />
                <span>{changingPassword ? t('saving') : t('changePasswordBtn')}</span>
              </button>
            </div>
          </form>
        </section>
      </div>

      {/* Quick Navigation Cards */}
      <div
        style={{
          background: 'var(--bg-surface-elevated)',
          border: '1px solid var(--border-medium)',
          borderRadius: 'var(--radius-lg)',
          padding: '1.5rem',
          display: 'flex',
          flexWrap: 'wrap',
          alignItems: 'center',
          justifyContent: 'space-between',
          gap: '1rem',
        }}
      >
        <div>
          <div style={{ fontSize: '1rem', fontWeight: 700, color: 'var(--text-primary)' }}>
            Need Immediate Pomegranate Orchard Support?
          </div>
          <div style={{ fontSize: '0.85rem', color: 'var(--text-muted)' }}>
            Upload high-resolution foliar or fruit samples for automated screening and expert agronomic advice.
          </div>
        </div>

        <div style={{ display: 'flex', gap: '0.75rem', flexWrap: 'wrap' }}>
          <Link
            to="/scan"
            style={{
              display: 'inline-flex',
              alignItems: 'center',
              gap: '0.5rem',
              padding: '0.65rem 1.15rem',
              borderRadius: 'var(--radius-md)',
              background: 'var(--primary-emerald)',
              color: '#04160a',
              fontWeight: 700,
              fontSize: '0.875rem',
              textDecoration: 'none',
            }}
          >
            <Scan size={16} />
            <span>{t('newScan')}</span>
          </Link>
          <Link
            to="/advisory"
            style={{
              display: 'inline-flex',
              alignItems: 'center',
              gap: '0.5rem',
              padding: '0.65rem 1.15rem',
              borderRadius: 'var(--radius-md)',
              background: 'rgba(255, 255, 255, 0.08)',
              border: '1px solid var(--border-medium)',
              color: 'var(--text-primary)',
              fontWeight: 600,
              fontSize: '0.875rem',
              textDecoration: 'none',
            }}
          >
            <span>{t('advisoryLibrary')}</span>
            <ArrowRight size={14} />
          </Link>
        </div>
      </div>
    </PageContainer>
  );
};

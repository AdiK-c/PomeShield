import React, { useState, useRef, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { useLanguage } from '../../context/LanguageContext';
import { LanguageSelector } from '../layout/LanguageSelector';
import { NotificationBell } from '../notifications/NotificationBell';
import {
  Menu,
  User,
  LogOut,
  ChevronDown,
  Shield,
  Sprout,
  Scan,
} from 'lucide-react';

interface TopNavbarProps {
  onToggleSidebar: () => void;
  className?: string;
  style?: React.CSSProperties;
}

export const TopNavbar: React.FC<TopNavbarProps> = ({
  onToggleSidebar,
  className = '',
  style,
}) => {
  const { user, logout } = useAuth();
  const { language, t } = useLanguage();
  const [profileOpen, setProfileOpen] = useState(false);
  const profileMenuRef = useRef<HTMLDivElement>(null);

  // Close profile dropdown on outside click
  useEffect(() => {
    const handleOutsideClick = (e: MouseEvent) => {
      if (profileMenuRef.current && !profileMenuRef.current.contains(e.target as Node)) {
        setProfileOpen(false);
      }
    };
    if (profileOpen) {
      document.addEventListener('mousedown', handleOutsideClick);
    }
    return () => {
      document.removeEventListener('mousedown', handleOutsideClick);
    };
  }, [profileOpen]);

  return (
    <header
      className={`dashboard-top-navbar ${className}`}
      style={{
        height: '68px',
        backgroundColor: '#FFFFFF',
        borderBottom: '1px solid rgba(37, 53, 42, 0.1)',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'space-between',
        padding: '0 1.75rem',
        position: 'sticky',
        top: 0,
        zIndex: 990,
        boxShadow: 'var(--shadow-sm)',
        ...style,
      }}
    >
      {/* Left: Mobile Toggle & Context Breadcrumb */}
      <div style={{ display: 'flex', alignItems: 'center', gap: '1rem' }}>
        <button
          type="button"
          onClick={onToggleSidebar}
          className="dashboard-menu-toggle"
          aria-label="Toggle dashboard sidebar"
          style={{
            background: 'var(--color-surface)',
            border: '1px solid rgba(37, 53, 42, 0.12)',
            borderRadius: '8px',
            padding: '7px',
            color: 'var(--color-forest)',
            cursor: 'pointer',
            display: 'none',
          }}
        >
          <Menu size={20} />
        </button>

        <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
          <span style={{ fontSize: '0.85rem', fontWeight: 600, color: 'var(--color-text-muted)' }}>
            PomeShield
          </span>
          <span style={{ color: 'var(--color-text-subtle)' }}>/</span>
          <span style={{ fontSize: '0.85rem', fontWeight: 700, color: 'var(--color-forest)' }}>
            {user?.role === 'ROLE_ADMIN'
              ? (language === 'mr' ? 'प्रशासन केंद्र' : 'Admin Operations')
              : user?.role === 'ROLE_EXPERT'
              ? (language === 'mr' ? 'कृषी तज्ज्ञ कन्सोल' : 'Agronomist Console')
              : user?.role === 'ROLE_SELLER'
              ? (language === 'mr' ? 'विक्रेता पोर्टल' : 'Seller Hub')
              : (language === 'mr' ? 'शेतकरी डॅशबोर्ड' : 'Grower Workspace')}
          </span>
        </div>
      </div>

      {/* Right: Quick Action, Language, Notifications & User Dropdown */}
      <div style={{ display: 'flex', alignItems: 'center', gap: '1rem' }}>
        {/* Quick New Scan shortcut for Farmers */}
        {user?.role === 'ROLE_FARMER' && (
          <Link
            to="/scan"
            className="btn btn-sm btn-primary dashboard-top-cta"
            style={{ padding: '0.45rem 0.95rem' }}
          >
            <Scan size={14} />
            <span>{t('newScan')}</span>
          </Link>
        )}

        <LanguageSelector variant="light" />

        <NotificationBell variant="light" />

        {/* Profile Dropdown */}
        <div style={{ position: 'relative' }} ref={profileMenuRef}>
          <button
            type="button"
            onClick={() => setProfileOpen((prev) => !prev)}
            aria-expanded={profileOpen}
            aria-haspopup="menu"
            style={{
              display: 'flex',
              alignItems: 'center',
              gap: '0.65rem',
              background: 'none',
              border: 'none',
              cursor: 'pointer',
              padding: '4px',
              borderRadius: '8px',
            }}
          >
            <div
              style={{
                width: '36px',
                height: '36px',
                borderRadius: '50%',
                backgroundColor: 'var(--success-bg)',
                border: '1.5px solid var(--success-border)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                color: 'var(--color-forest)',
                fontWeight: 700,
                fontSize: '0.85rem',
              }}
            >
              {(user?.fullName || user?.username || 'U').charAt(0).toUpperCase()}
            </div>
            <div className="topbar-user-info" style={{ textAlign: 'left' }}>
              <div
                style={{
                  fontSize: '0.825rem',
                  fontWeight: 700,
                  color: 'var(--color-forest)',
                  lineHeight: 1.2,
                }}
              >
                {user?.fullName || user?.username}
              </div>
              <div style={{ fontSize: '0.7rem', color: 'var(--color-text-subtle)' }}>
                {user?.role === 'ROLE_ADMIN'
                  ? 'Administrator'
                  : user?.role === 'ROLE_EXPERT'
                  ? 'Expert'
                  : user?.role === 'ROLE_SELLER'
                  ? 'Seller'
                  : 'Farmer'}
              </div>
            </div>
            <ChevronDown size={14} color="var(--color-text-muted)" />
          </button>

          {profileOpen && (
            <div
              style={{
                position: 'absolute',
                top: 'calc(100% + 8px)',
                right: 0,
                width: '210px',
                backgroundColor: '#FFFFFF',
                borderRadius: '12px',
                border: '1px solid rgba(37, 53, 42, 0.12)',
                boxShadow: 'var(--shadow-lg)',
                padding: '0.5rem',
                zIndex: 1000,
                display: 'flex',
                flexDirection: 'column',
                gap: '0.25rem',
              }}
            >
              <Link
                to="/profile"
                onClick={() => setProfileOpen(false)}
                style={{
                  display: 'flex',
                  alignItems: 'center',
                  gap: '0.65rem',
                  padding: '0.6rem 0.85rem',
                  borderRadius: '8px',
                  color: 'var(--color-text)',
                  fontSize: '0.85rem',
                  fontWeight: 600,
                  textDecoration: 'none',
                  transition: 'background 0.15s ease',
                }}
                onMouseEnter={(e) => (e.currentTarget.style.backgroundColor = 'var(--color-surface)')}
                onMouseLeave={(e) => (e.currentTarget.style.backgroundColor = 'transparent')}
              >
                <User size={16} color="var(--color-forest)" />
                <span>{t('myProfile') || 'My Profile'}</span>
              </Link>

              <div style={{ height: '1px', backgroundColor: 'rgba(37, 53, 42, 0.08)', margin: '0.25rem 0' }} />

              <button
                type="button"
                onClick={() => {
                  setProfileOpen(false);
                  logout();
                }}
                style={{
                  display: 'flex',
                  alignItems: 'center',
                  gap: '0.65rem',
                  padding: '0.6rem 0.85rem',
                  borderRadius: '8px',
                  color: 'var(--danger-text)',
                  fontSize: '0.85rem',
                  fontWeight: 600,
                  background: 'none',
                  border: 'none',
                  width: '100%',
                  cursor: 'pointer',
                  textAlign: 'left',
                  transition: 'background 0.15s ease',
                }}
                onMouseEnter={(e) => (e.currentTarget.style.backgroundColor = 'var(--danger-bg)')}
                onMouseLeave={(e) => (e.currentTarget.style.backgroundColor = 'transparent')}
              >
                <LogOut size={16} />
                <span>{t('logout') || 'Log Out'}</span>
              </button>
            </div>
          )}
        </div>
      </div>

      <style>{`
        @media (max-width: 991px) {
          .dashboard-menu-toggle {
            display: inline-flex !important;
          }
        }
        @media (max-width: 640px) {
          .dashboard-top-cta {
            display: none !important;
          }
          .topbar-user-info {
            display: none !important;
          }
        }
      `}</style>
    </header>
  );
};

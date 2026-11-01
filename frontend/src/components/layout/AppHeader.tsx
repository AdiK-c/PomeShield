import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { useLanguage } from '../../context/LanguageContext';
import { AppNavigation } from './AppNavigation';
import { UserProfile } from './UserProfile';
import { LanguageSelector } from './LanguageSelector';
import { NotificationBell } from '../notifications/NotificationBell';
import { Sprout, Menu, X, LogIn, UserPlus } from 'lucide-react';

interface AppHeaderProps {
  className?: string;
}

export const AppHeader: React.FC<AppHeaderProps> = ({ className = '' }) => {
  const { isAuthenticated } = useAuth();
  const { language, t } = useLanguage();
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  const closeMobileMenu = () => setMobileMenuOpen(false);

  return (
    <header
      className={`app-header ${className}`}
      style={{
        position: 'sticky',
        top: 0,
        zIndex: 1000,
        backgroundColor: 'rgba(4, 15, 8, 0.95)',
        backdropFilter: 'blur(16px)',
        WebkitBackdropFilter: 'blur(16px)',
        borderBottom: '1px solid rgba(255, 255, 255, 0.08)',
        height: '68px',
        display: 'flex',
        alignItems: 'center',
        width: '100%',
        maxWidth: '100vw',
        boxSizing: 'border-box',
        transition: 'all 0.3s ease',
      }}
    >
      <div
        className="app-header-inner"
        style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          height: '100%',
          width: '100%',
          maxWidth: '1440px',
          margin: '0 auto',
          padding: '0 clamp(0.75rem, 2vw, 1.5rem)',
          boxSizing: 'border-box',
          gap: '0.75rem',
        }}
      >
        {/* Left Section: Brand / Logo */}
        <Link
          to="/"
          onClick={closeMobileMenu}
          className="app-header-brand"
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: '0.65rem',
            textDecoration: 'none',
            flexShrink: 0,
            minWidth: 0,
          }}
        >
          <div
            style={{
              width: '36px',
              height: '36px',
              borderRadius: '10px',
              background:
                'linear-gradient(135deg, rgba(34, 197, 94, 0.22) 0%, rgba(16, 185, 129, 0.08) 100%)',
              border: '1px solid rgba(34, 197, 94, 0.4)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              boxShadow: '0 0 12px rgba(34, 197, 94, 0.2)',
              flexShrink: 0,
            }}
          >
            <Sprout size={20} color="#4ade80" />
          </div>
          <div style={{ display: 'flex', flexDirection: 'column', minWidth: 0 }}>
            <span
              style={{
                fontFamily: 'var(--font-display)',
                fontWeight: 800,
                fontSize: '1.1rem',
                letterSpacing: '-0.02em',
                lineHeight: 1.15,
                color: '#ffffff',
                whiteSpace: 'nowrap',
              }}
            >
              {language === 'mr' ? 'डाळिंब रक्षक' : 'PomeShield'}
            </span>
            <span
              className="app-header-tagline"
              style={{
                fontSize: '0.6875rem',
                color: '#94a3b8',
                fontWeight: 500,
                letterSpacing: '0.02em',
                whiteSpace: 'nowrap',
              }}
            >
              {language === 'mr' ? 'डाळिंब पीक आरोग्य' : 'Pomegranate Crop Health'}
            </span>
          </div>
        </Link>

        {/* Middle Section: Desktop Nav */}
        <div
          className="app-header-nav-desktop"
          style={{
            flex: '1 1 auto',
            justifyContent: 'center',
            minWidth: 0,
            overflow: 'hidden',
          }}
        >
          <AppNavigation orientation="horizontal" />
        </div>

        {/* Right Section: Language, User Profile / Auth, Mobile Toggle */}
        <div
          className="app-header-actions"
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: '0.65rem',
            flexShrink: 0,
            minWidth: 0,
          }}
        >
          <LanguageSelector />

          {isAuthenticated ? (
            <>
              <NotificationBell />
              <UserProfile onLogout={closeMobileMenu} />
            </>
          ) : (
            <div
              className="app-header-guest-auth"
              style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}
            >
              <Link
                to="/login"
                className="btn btn-secondary btn-sm"
                style={{ fontSize: '0.8125rem', padding: '0.4rem 0.8rem' }}
              >
                <LogIn size={14} />
                <span>{t('login') || 'Log In'}</span>
              </Link>
              <Link
                to="/register"
                className="btn btn-outline-emerald btn-sm"
                style={{ fontSize: '0.8125rem', padding: '0.4rem 0.8rem' }}
              >
                <UserPlus size={14} />
                <span>{t('register') || 'Register'}</span>
              </Link>
            </div>
          )}

          {/* Mobile/Tablet Menu Toggle */}
          <button
            type="button"
            onClick={() => setMobileMenuOpen(!mobileMenuOpen)}
            className="app-header-mobile-toggle"
            aria-label="Toggle navigation"
            aria-expanded={mobileMenuOpen}
            style={{
              background: 'rgba(255, 255, 255, 0.05)',
              border: '1px solid rgba(255, 255, 255, 0.12)',
              color: '#ffffff',
              cursor: 'pointer',
              display: 'none',
              padding: '7px',
              borderRadius: '8px',
              lineHeight: 0,
              flexShrink: 0,
            }}
          >
            {mobileMenuOpen ? <X size={20} /> : <Menu size={20} />}
          </button>
        </div>
      </div>

      {/* Responsive Drawer for Collapsed Navigation */}
      {mobileMenuOpen && (
        <div
          className="app-header-mobile-drawer"
          style={{
            position: 'absolute',
            top: '68px',
            left: 0,
            right: 0,
            width: '100%',
            maxWidth: '100vw',
            boxSizing: 'border-box',
            backgroundColor: 'rgba(4, 15, 8, 0.98)',
            backdropFilter: 'blur(20px)',
            WebkitBackdropFilter: 'blur(20px)',
            padding: '1.25rem 1.5rem',
            borderTop: '1px solid rgba(255, 255, 255, 0.08)',
            borderBottom: '1px solid rgba(255, 255, 255, 0.14)',
            boxShadow: '0 20px 40px rgba(0, 0, 0, 0.75)',
            display: 'flex',
            flexDirection: 'column',
            gap: '1rem',
          }}
        >
          <AppNavigation orientation="vertical" onItemClick={closeMobileMenu} />

          {!isAuthenticated && (
            <div
              style={{
                display: 'flex',
                gap: '0.75rem',
                marginTop: '0.5rem',
                paddingTop: '0.75rem',
                borderTop: '1px solid rgba(255, 255, 255, 0.08)',
              }}
            >
              <Link
                to="/login"
                onClick={closeMobileMenu}
                className="btn btn-secondary btn-sm"
                style={{ flex: 1 }}
              >
                <LogIn size={14} /> {t('login') || 'Log In'}
              </Link>
              <Link
                to="/register"
                onClick={closeMobileMenu}
                className="btn btn-outline-emerald btn-sm"
                style={{ flex: 1 }}
              >
                <UserPlus size={14} /> {t('register') || 'Register'}
              </Link>
            </div>
          )}
        </div>
      )}

      <style>{`
        /* Desktop Navigation Container */
        .app-header-nav-desktop {
          display: none;
        }

        /* 1180px and above: Full horizontal desktop nav */
        @media (min-width: 1180px) {
          .app-header-nav-desktop {
            display: flex !important;
          }
          .app-header-mobile-toggle {
            display: none !important;
          }
          .app-user-meta {
            display: flex !important;
          }
        }

        /* Below 1180px: Collapse center navigation into hamburger menu */
        @media (max-width: 1179px) {
          .app-header-nav-desktop {
            display: none !important;
          }
          .app-header-mobile-toggle {
            display: inline-flex !important;
          }
          /* Keep user role / name visible down to 600px */
          .app-user-meta {
            display: flex !important;
          }
        }

        /* Below 700px: Compact brand tagline and user meta */
        @media (max-width: 699px) {
          .app-header-tagline {
            display: none !important;
          }
          .app-user-meta {
            max-width: 90px !important;
          }
        }

        /* Below 480px: Focus right section on language and Log Out */
        @media (max-width: 479px) {
          .app-user-meta {
            display: none !important;
          }
        }
      `}</style>
    </header>
  );
};

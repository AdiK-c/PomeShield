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
        backgroundColor: '#102B20',
        borderBottom: '1px solid rgba(244, 241, 231, 0.12)',
        height: '70px',
        display: 'flex',
        alignItems: 'center',
        width: '100%',
        maxWidth: '100vw',
        boxSizing: 'border-box',
        boxShadow: '0 4px 16px rgba(16, 43, 32, 0.15)',
        transition: 'all 0.25s ease',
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
            gap: '0.7rem',
            textDecoration: 'none',
            flexShrink: 0,
            minWidth: 0,
          }}
        >
          <div
            style={{
              width: '38px',
              height: '38px',
              borderRadius: '10px',
              background: 'linear-gradient(135deg, #173D2B 0%, #1A4934 100%)',
              border: '1.5px solid #8EAD67',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              boxShadow: '0 2px 8px rgba(0, 0, 0, 0.2)',
              flexShrink: 0,
            }}
          >
            <Sprout size={22} color="#8EAD67" />
          </div>
          <div style={{ display: 'flex', flexDirection: 'column', minWidth: 0 }}>
            <span
              style={{
                fontFamily: 'var(--font-display)',
                fontWeight: 800,
                fontSize: '1.15rem',
                letterSpacing: '-0.02em',
                lineHeight: 1.15,
                color: '#FFFFFF',
                whiteSpace: 'nowrap',
              }}
            >
              {language === 'mr' ? 'डाळिंब रक्षक' : 'PomeShield'}
            </span>
            <span
              className="app-header-tagline"
              style={{
                fontSize: '0.7rem',
                color: '#B4CE93',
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
            gap: '0.75rem',
            flexShrink: 0,
            minWidth: 0,
          }}
        >
          <LanguageSelector variant="dark" />

          {isAuthenticated ? (
            <>
              <NotificationBell variant="dark" />
              <UserProfile onLogout={closeMobileMenu} />
            </>
          ) : (
            <div
              className="app-header-guest-auth"
              style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}
            >
              <Link
                to="/login"
                className="btn btn-sm"
                style={{
                  fontSize: '0.8125rem',
                  padding: '0.45rem 0.85rem',
                  backgroundColor: 'rgba(244, 241, 231, 0.1)',
                  color: '#FFFFFF',
                  border: '1px solid rgba(244, 241, 231, 0.2)',
                  borderRadius: 'var(--radius-sm)',
                }}
              >
                <LogIn size={14} />
                <span>{t('login') || 'Log In'}</span>
              </Link>
              <Link
                to="/register"
                className="btn btn-sm btn-gold"
                style={{
                  fontSize: '0.8125rem',
                  padding: '0.45rem 0.95rem',
                  borderRadius: 'var(--radius-sm)',
                }}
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
              background: 'rgba(255, 255, 255, 0.08)',
              border: '1px solid rgba(255, 255, 255, 0.15)',
              color: '#FFFFFF',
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
            top: '70px',
            left: 0,
            right: 0,
            width: '100%',
            maxWidth: '100vw',
            boxSizing: 'border-box',
            backgroundColor: '#102B20',
            padding: '1.25rem 1.5rem',
            borderTop: '1px solid rgba(255, 255, 255, 0.1)',
            borderBottom: '1px solid rgba(255, 255, 255, 0.15)',
            boxShadow: '0 20px 40px rgba(0, 0, 0, 0.5)',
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
                borderTop: '1px solid rgba(255, 255, 255, 0.1)',
              }}
            >
              <Link
                to="/login"
                onClick={closeMobileMenu}
                className="btn btn-sm"
                style={{
                  flex: 1,
                  backgroundColor: 'rgba(244, 241, 231, 0.12)',
                  color: '#FFFFFF',
                  border: '1px solid rgba(244, 241, 231, 0.2)',
                }}
              >
                <LogIn size={14} /> {t('login') || 'Log In'}
              </Link>
              <Link
                to="/register"
                onClick={closeMobileMenu}
                className="btn btn-sm btn-gold"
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

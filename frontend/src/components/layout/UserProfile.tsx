import React from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { useLanguage } from '../../context/LanguageContext';
import { LogOut, User } from 'lucide-react';

interface UserProfileProps {
  onLogout?: () => void;
  className?: string;
  style?: React.CSSProperties;
}

export const UserProfile: React.FC<UserProfileProps> = ({ onLogout, className, style }) => {
  const { user, logout } = useAuth();
  const { t } = useLanguage();

  if (!user) return null;

  const handleLogout = () => {
    logout();
    if (onLogout) onLogout();
  };

  const getRoleDisplay = () => {
    switch (user.role) {
      case 'ROLE_ADMIN':
        return {
          label: t('roleAdmin') || 'Administrator',
          color: '#86C5DA',
          border: 'rgba(134, 197, 218, 0.35)',
          bg: 'rgba(134, 197, 218, 0.12)',
        };
      case 'ROLE_EXPERT':
        return {
          label: t('roleExpert') || 'Agricultural Expert',
          color: '#E7A94B',
          border: 'rgba(231, 169, 75, 0.35)',
          bg: 'rgba(231, 169, 75, 0.12)',
        };
      case 'ROLE_FARMER':
      default:
        return {
          label: t('roleFarmer') || 'Farmer',
          color: '#B4CE93',
          border: 'rgba(142, 173, 103, 0.35)',
          bg: 'rgba(142, 173, 103, 0.12)',
        };
    }
  };

  const roleMeta = getRoleDisplay();
  const displayName = user.fullName || user.username || 'User';

  return (
    <div
      className={`app-user-profile ${className || ''}`}
      style={{
        display: 'inline-flex',
        alignItems: 'center',
        gap: '0.6rem',
        flexShrink: 0,
        minWidth: 0,
        ...style,
      }}
    >
      <Link
        to="/profile"
        className="app-user-meta"
        title={`${displayName} - ${t('myProfile') || 'View Profile'}`}
        style={{
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'flex-end',
          lineHeight: 1.2,
          maxWidth: '140px',
          minWidth: 0,
          textDecoration: 'none',
          cursor: 'pointer',
        }}
      >
        <span
          style={{
            fontSize: '0.825rem',
            fontWeight: 600,
            color: '#f8fafc',
            whiteSpace: 'nowrap',
            overflow: 'hidden',
            textOverflow: 'ellipsis',
            maxWidth: '100%',
          }}
        >
          {displayName}
        </span>
        <span
          style={{
            fontSize: '0.675rem',
            color: roleMeta.color,
            fontWeight: 600,
            letterSpacing: '0.02em',
            whiteSpace: 'nowrap',
            overflow: 'hidden',
            textOverflow: 'ellipsis',
            maxWidth: '100%',
          }}
        >
          {roleMeta.label}
        </span>
      </Link>

      <button
        type="button"
        onClick={handleLogout}
        title={t('logout') || 'Log Out'}
        aria-label={t('logout') || 'Log Out'}
        style={{
          background: 'rgba(239, 68, 68, 0.16)',
          border: '1px solid rgba(239, 68, 68, 0.35)',
          color: '#fca5a5',
          padding: '0.4rem 0.75rem',
          borderRadius: 'var(--radius-full)',
          display: 'inline-flex',
          alignItems: 'center',
          gap: '0.35rem',
          cursor: 'pointer',
          fontSize: '0.8rem',
          fontWeight: 600,
          transition: 'all 0.2s ease',
          lineHeight: 1,
          whiteSpace: 'nowrap',
          flexShrink: 0,
        }}
      >
        <LogOut size={14} style={{ flexShrink: 0 }} />
        <span>{t('logout') || 'Log Out'}</span>
      </button>
    </div>
  );
};

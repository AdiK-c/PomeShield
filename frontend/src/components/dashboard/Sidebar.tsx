import React from 'react';
import { NavLink, Link } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { useLanguage } from '../../context/LanguageContext';
import {
  Sprout,
  LayoutDashboard,
  Scan,
  History,
  BookOpen,
  ShoppingBag,
  FileText,
  Package,
  Store,
  ClipboardCheck,
  ShieldAlert,
  ShieldCheck,
  User,
  LogOut,
  X,
  LucideIcon,
} from 'lucide-react';

interface SidebarItem {
  key: string;
  to: string;
  labelKey: string;
  defaultLabel: string;
  icon: LucideIcon;
  exact?: boolean;
}

interface SidebarProps {
  isOpen: boolean;
  onClose: () => void;
  className?: string;
  style?: React.CSSProperties;
}

export const Sidebar: React.FC<SidebarProps> = ({
  isOpen,
  onClose,
  className = '',
  style,
}) => {
  const { user, logout } = useAuth();
  const { language, t } = useLanguage();

  const getRoleNavItems = (): SidebarItem[] => {
    switch (user?.role) {
      case 'ROLE_ADMIN':
        return [
          { key: 'admin-marketplace', to: '/admin/marketplace', labelKey: 'adminMarketplace', defaultLabel: 'Marketplace Admin', icon: ShieldCheck },
          { key: 'admin-capabilities', to: '/admin/capabilities', labelKey: 'systemHealth', defaultLabel: 'System Status', icon: ShieldAlert },
          { key: 'expert-reviews', to: '/expert/reviews', labelKey: 'expertReview', defaultLabel: 'Expert Review', icon: ClipboardCheck },
          { key: 'dashboard', to: '/dashboard', labelKey: 'dashboard', defaultLabel: 'Farmer View', icon: LayoutDashboard },
          { key: 'marketplace', to: '/marketplace', labelKey: 'marketplace', defaultLabel: 'Marketplace', icon: ShoppingBag },
          { key: 'profile', to: '/profile', labelKey: 'myProfile', defaultLabel: 'My Profile', icon: User },
        ];
      case 'ROLE_EXPERT':
        return [
          { key: 'expert-reviews', to: '/expert/reviews', labelKey: 'expertReview', defaultLabel: 'Expert Review', icon: ClipboardCheck },
          { key: 'advisory', to: '/advisory', labelKey: 'advisoryLibrary', defaultLabel: 'Advisory', icon: BookOpen },
          { key: 'scan', to: '/scan', labelKey: 'newScan', defaultLabel: 'New Scan', icon: Scan },
          { key: 'history', to: '/history', labelKey: 'scanHistory', defaultLabel: 'Scan History', icon: History },
          { key: 'profile', to: '/profile', labelKey: 'myProfile', defaultLabel: 'My Profile', icon: User },
        ];
      case 'ROLE_SELLER':
        return [
          { key: 'seller-portal', to: '/seller/portal', labelKey: 'sellerPortal', defaultLabel: 'Seller Portal', icon: Store },
          { key: 'marketplace', to: '/marketplace', labelKey: 'marketplace', defaultLabel: 'Marketplace', icon: ShoppingBag },
          { key: 'orders', to: '/orders', labelKey: 'myOrders', defaultLabel: 'My Orders', icon: Package },
          { key: 'profile', to: '/profile', labelKey: 'myProfile', defaultLabel: 'My Profile', icon: User },
        ];
      case 'ROLE_FARMER':
      default:
        return [
          { key: 'dashboard', to: '/dashboard', labelKey: 'dashboard', defaultLabel: 'Dashboard', icon: LayoutDashboard, exact: true },
          { key: 'scan', to: '/scan', labelKey: 'newScan', defaultLabel: 'New Scan', icon: Scan },
          { key: 'history', to: '/history', labelKey: 'scanHistory', defaultLabel: 'Scan History', icon: History },
          { key: 'advisory', to: '/advisory', labelKey: 'advisoryLibrary', defaultLabel: 'Advisory', icon: BookOpen },
          { key: 'marketplace', to: '/marketplace', labelKey: 'marketplace', defaultLabel: 'Marketplace', icon: ShoppingBag },
          { key: 'treatment-requests', to: '/treatment-requests', labelKey: 'treatmentRequests', defaultLabel: 'Treatment Requests', icon: FileText },
          { key: 'orders', to: '/orders', labelKey: 'myOrders', defaultLabel: 'My Orders', icon: Package },
          { key: 'seller-portal', to: '/seller/portal', labelKey: 'sellerPortal', defaultLabel: 'Seller Portal', icon: Store },
          { key: 'profile', to: '/profile', labelKey: 'myProfile', defaultLabel: 'My Profile', icon: User },
        ];
    }
  };

  const navItems = getRoleNavItems();

  const getRoleBadge = () => {
    switch (user?.role) {
      case 'ROLE_ADMIN':
        return { label: 'Admin', color: '#86C5DA', bg: 'rgba(134, 197, 218, 0.15)' };
      case 'ROLE_EXPERT':
        return { label: 'Agronomist', color: '#E7A94B', bg: 'rgba(231, 169, 75, 0.15)' };
      case 'ROLE_SELLER':
        return { label: 'Pesticide Seller', color: '#8EAD67', bg: 'rgba(142, 173, 103, 0.15)' };
      case 'ROLE_FARMER':
      default:
        return { label: 'Farmer', color: '#B4CE93', bg: 'rgba(180, 206, 147, 0.15)' };
    }
  };

  const roleBadge = getRoleBadge();

  return (
    <>
      {/* Mobile Backdrop */}
      {isOpen && (
        <div
          onClick={onClose}
          className="dashboard-sidebar-backdrop"
          style={{
            position: 'fixed',
            inset: 0,
            backgroundColor: 'rgba(16, 43, 32, 0.65)',
            backdropFilter: 'blur(4px)',
            zIndex: 998,
          }}
        />
      )}

      {/* Sidebar Container */}
      <aside
        className={`dashboard-sidebar ${isOpen ? 'open' : ''} ${className}`}
        style={{
          width: '260px',
          backgroundColor: '#102B20',
          borderRight: '1px solid rgba(244, 241, 231, 0.12)',
          display: 'flex',
          flexDirection: 'column',
          height: '100vh',
          position: 'sticky',
          top: 0,
          zIndex: 999,
          transition: 'transform 0.25s ease',
          boxSizing: 'border-box',
          ...style,
        }}
      >
        {/* Brand Header */}
        <div
          style={{
            padding: '1.25rem 1.5rem',
            borderBottom: '1px solid rgba(244, 241, 231, 0.1)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
          }}
        >
          <Link
            to="/"
            onClick={onClose}
            style={{
              display: 'flex',
              alignItems: 'center',
              gap: '0.65rem',
              textDecoration: 'none',
            }}
          >
            <div
              style={{
                width: '36px',
                height: '36px',
                borderRadius: '10px',
                background: 'linear-gradient(135deg, #173D2B 0%, #1A4934 100%)',
                border: '1.5px solid #8EAD67',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
              }}
            >
              <Sprout size={20} color="#8EAD67" />
            </div>
            <div>
              <div style={{ fontFamily: 'var(--font-display)', fontWeight: 800, fontSize: '1.1rem', color: '#FFFFFF' }}>
                {language === 'mr' ? 'डाळिंब रक्षक' : 'PomeShield'}
              </div>
              <div style={{ fontSize: '0.68rem', color: '#B4CE93', fontWeight: 500 }}>
                {language === 'mr' ? 'पीक आरोग्य प्रणाली' : 'Crop Health Platform'}
              </div>
            </div>
          </Link>

          {/* Close button for mobile */}
          <button
            type="button"
            onClick={onClose}
            className="sidebar-close-btn"
            aria-label="Close sidebar"
            style={{
              background: 'none',
              border: 'none',
              color: '#D0DDD4',
              cursor: 'pointer',
              display: 'none',
              padding: '4px',
            }}
          >
            <X size={20} />
          </button>
        </div>

        {/* User Identity Banner */}
        <div
          style={{
            padding: '1rem 1.5rem',
            borderBottom: '1px solid rgba(244, 241, 231, 0.08)',
            display: 'flex',
            alignItems: 'center',
            gap: '0.75rem',
          }}
        >
          <div
            style={{
              width: '38px',
              height: '38px',
              borderRadius: '50%',
              backgroundColor: 'rgba(244, 241, 231, 0.1)',
              border: '1px solid rgba(142, 173, 103, 0.3)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              color: '#FFFFFF',
              fontWeight: 700,
              fontSize: '0.9rem',
              flexShrink: 0,
            }}
          >
            {(user?.fullName || user?.username || 'U').charAt(0).toUpperCase()}
          </div>
          <div style={{ minWidth: 0, flex: 1 }}>
            <div
              style={{
                fontSize: '0.85rem',
                fontWeight: 700,
                color: '#FFFFFF',
                whiteSpace: 'nowrap',
                overflow: 'hidden',
                textOverflow: 'ellipsis',
              }}
            >
              {user?.fullName || user?.username}
            </div>
            <span
              style={{
                fontSize: '0.7rem',
                fontWeight: 600,
                color: roleBadge.color,
                backgroundColor: roleBadge.bg,
                padding: '0.15rem 0.5rem',
                borderRadius: '999px',
                display: 'inline-block',
                marginTop: '0.2rem',
              }}
            >
              {roleBadge.label}
            </span>
          </div>
        </div>

        {/* Navigation Items */}
        <nav
          style={{
            flex: 1,
            padding: '1rem 0.85rem',
            display: 'flex',
            flexDirection: 'column',
            gap: '0.35rem',
            overflowY: 'auto',
          }}
        >
          {navItems.map((item) => {
            const Icon = item.icon;
            const label = t(item.labelKey) || item.defaultLabel;

            return (
              <NavLink
                key={item.key}
                to={item.to}
                end={item.exact}
                onClick={onClose}
                className={({ isActive }) => `sidebar-link ${isActive ? 'active' : ''}`}
                style={({ isActive }) => ({
                  display: 'flex',
                  alignItems: 'center',
                  gap: '0.75rem',
                  padding: '0.7rem 0.95rem',
                  borderRadius: '10px',
                  fontSize: '0.875rem',
                  fontWeight: isActive ? 700 : 500,
                  color: isActive ? '#FFFFFF' : '#D0DDD4',
                  backgroundColor: isActive ? 'rgba(142, 173, 103, 0.22)' : 'transparent',
                  border: isActive ? '1px solid rgba(142, 173, 103, 0.4)' : '1px solid transparent',
                  textDecoration: 'none',
                  transition: 'all 0.18s ease',
                })}
              >
                <Icon size={18} />
                <span>{label}</span>
              </NavLink>
            );
          })}
        </nav>

        {/* Footer Logout Action */}
        <div
          style={{
            padding: '1rem 1.25rem',
            borderTop: '1px solid rgba(244, 241, 231, 0.1)',
          }}
        >
          <button
            type="button"
            onClick={logout}
            style={{
              width: '100%',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              gap: '0.5rem',
              padding: '0.65rem',
              borderRadius: '8px',
              backgroundColor: 'rgba(189, 50, 40, 0.15)',
              border: '1px solid rgba(189, 50, 40, 0.35)',
              color: '#F4A6A0',
              cursor: 'pointer',
              fontSize: '0.85rem',
              fontWeight: 600,
              transition: 'all 0.2s ease',
            }}
          >
            <LogOut size={16} />
            <span>{t('logout') || 'Log Out'}</span>
          </button>
        </div>
      </aside>

      <style>{`
        @media (max-width: 991px) {
          .dashboard-sidebar {
            position: fixed !important;
            top: 0;
            left: 0;
            bottom: 0;
            transform: translateX(-100%);
            box-shadow: 0 0 30px rgba(0, 0, 0, 0.7);
          }
          .dashboard-sidebar.open {
            transform: translateX(0);
          }
          .sidebar-close-btn {
            display: block !important;
          }
        }
      `}</style>
    </>
  );
};

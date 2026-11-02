import React from 'react';
import { NavLink } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { useLanguage } from '../../context/LanguageContext';
import { UserRole } from '../../types';
import {
  Home,
  LayoutDashboard,
  Scan,
  History,
  BookOpen,
  ClipboardCheck,
  ShieldAlert,
  ShoppingBag,
  FileText,
  Package,
  Store,
  ShieldCheck,
  User,
} from 'lucide-react';

export interface NavItemConfig {
  key: string;
  to: string;
  labelKey: string;
  icon: React.ComponentType<{ size?: number; className?: string; style?: React.CSSProperties }>;
  exact?: boolean;
  requiredRoles?: UserRole[];
  authRequired?: boolean;
}

export const APP_NAVIGATION_ITEMS: NavItemConfig[] = [
  {
    key: 'home',
    to: '/',
    labelKey: 'home',
    icon: Home,
    exact: true,
  },
  {
    key: 'dashboard',
    to: '/dashboard',
    labelKey: 'dashboard',
    icon: LayoutDashboard,
    authRequired: true,
  },
  {
    key: 'scan',
    to: '/scan',
    labelKey: 'newScan',
    icon: Scan,
    authRequired: true,
  },
  {
    key: 'history',
    to: '/history',
    labelKey: 'scanHistory',
    icon: History,
    authRequired: true,
  },
  {
    key: 'advisory',
    to: '/advisory',
    labelKey: 'advisoryLibrary',
    icon: BookOpen,
  },
  {
    key: 'marketplace',
    to: '/marketplace',
    labelKey: 'marketplace',
    icon: ShoppingBag,
  },
  {
    key: 'treatment-requests',
    to: '/treatment-requests',
    labelKey: 'treatmentRequests',
    icon: FileText,
    authRequired: true,
  },
  {
    key: 'orders',
    to: '/orders',
    labelKey: 'myOrders',
    icon: Package,
    authRequired: true,
  },
  {
    key: 'profile',
    to: '/profile',
    labelKey: 'myProfile',
    icon: User,
    authRequired: true,
  },
  {
    key: 'seller-portal',
    to: '/seller/portal',
    labelKey: 'sellerPortal',
    icon: Store,
    authRequired: true,
  },
  {
    key: 'admin-marketplace',
    to: '/admin/marketplace',
    labelKey: 'adminMarketplace',
    icon: ShieldCheck,
    authRequired: true,
    requiredRoles: ['ROLE_ADMIN'],
  },
  {
    key: 'expert-review',
    to: '/expert/reviews',
    labelKey: 'expertReview',
    icon: ClipboardCheck,
    authRequired: true,
    requiredRoles: ['ROLE_EXPERT', 'ROLE_ADMIN'],
  },
  {
    key: 'admin-capabilities',
    to: '/admin/capabilities',
    labelKey: 'systemHealth',
    icon: ShieldAlert,
    authRequired: true,
    requiredRoles: ['ROLE_ADMIN'],
  },
];

interface AppNavigationProps {
  onItemClick?: () => void;
  orientation?: 'horizontal' | 'vertical';
  className?: string;
}

export const AppNavigation: React.FC<AppNavigationProps> = ({
  onItemClick,
  orientation = 'horizontal',
  className = '',
}) => {
  const { user, isAuthenticated } = useAuth();
  const { t } = useLanguage();

  const isVertical = orientation === 'vertical';

  const visibleItems = APP_NAVIGATION_ITEMS.filter((item) => {
    if (item.authRequired && !isAuthenticated) {
      return false;
    }
    if (item.requiredRoles && item.requiredRoles.length > 0) {
      if (!user?.role || !item.requiredRoles.includes(user.role)) {
        return false;
      }
    }
    return true;
  });

  return (
    <nav
      className={`app-navigation app-navigation-${orientation} ${className}`}
      aria-label="Primary Navigation"
      style={{
        display: 'flex',
        flexDirection: isVertical ? 'column' : 'row',
        alignItems: isVertical ? 'stretch' : 'center',
        gap: isVertical ? '0.35rem' : '0.25rem',
        flexWrap: 'nowrap',
        minWidth: 0,
      }}
    >
      {visibleItems.map((item) => {
        const Icon = item.icon;
        const translatedLabel = t(item.labelKey);

        return (
          <NavLink
            key={item.key}
            to={item.to}
            end={item.exact}
            onClick={onItemClick}
            className={({ isActive }) =>
              `app-nav-link ${isActive ? 'active' : ''}`
            }
            style={({ isActive }) => ({
              display: 'inline-flex',
              alignItems: 'center',
              gap: '0.4rem',
              padding: isVertical ? '0.7rem 1rem' : '0.4rem 0.65rem',
              borderRadius: 'var(--radius-sm)',
              fontSize: '0.84rem',
              fontWeight: isActive ? 600 : 500,
              textDecoration: 'none',
              transition: 'all 0.2s ease',
              color: isActive ? '#FFFFFF' : '#D0DDD4',
              backgroundColor: isActive
                ? 'rgba(142, 173, 103, 0.24)'
                : 'transparent',
              border: isActive
                ? '1px solid rgba(142, 173, 103, 0.45)'
                : '1px solid transparent',
              whiteSpace: 'nowrap',
              flexShrink: 0,
            })}
          >
            <Icon size={15} />
            <span>{translatedLabel}</span>
          </NavLink>
        );
      })}
    </nav>
  );
};

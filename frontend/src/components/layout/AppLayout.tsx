import React from 'react';
import { useLocation } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';
import { AppHeader } from './AppHeader';
import { AppFooter } from './AppFooter';
import { DashboardLayout } from '../dashboard/DashboardLayout';

interface AppLayoutProps {
  children?: React.ReactNode;
  showHeader?: boolean;
  showFooter?: boolean;
}

const DASHBOARD_ROUTES = [
  '/dashboard',
  '/seller/portal',
  '/expert/reviews',
  '/admin/capabilities',
  '/admin/marketplace',
  '/scan',
  '/scans',
  '/history',
  '/treatment-requests',
  '/orders',
  '/profile',
  '/notifications',
];

export const AppLayout: React.FC<AppLayoutProps> = ({
  children,
  showHeader = true,
  showFooter = true,
}) => {
  const { isAuthenticated } = useAuth();
  const location = useLocation();

  const isDashboardRoute = DASHBOARD_ROUTES.some(
    (route) => location.pathname === route || location.pathname.startsWith(`${route}/`)
  );

  if (isAuthenticated && isDashboardRoute) {
    return <DashboardLayout>{children}</DashboardLayout>;
  }

  return (
    <div className="app-shell" style={{ display: 'flex', flexDirection: 'column', minHeight: '100vh' }}>
      {showHeader && <AppHeader />}
      <main className="main-content" style={{ flex: 1 }}>
        {children}
      </main>
      {showFooter && <AppFooter />}
    </div>
  );
};

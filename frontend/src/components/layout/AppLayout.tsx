import React from 'react';
import { AppHeader } from './AppHeader';
import { AppFooter } from './AppFooter';

interface AppLayoutProps {
  children?: React.ReactNode;
  showHeader?: boolean;
  showFooter?: boolean;
}

export const AppLayout: React.FC<AppLayoutProps> = ({
  children,
  showHeader = true,
  showFooter = true,
}) => {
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

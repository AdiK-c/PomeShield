import React, { useState } from 'react';
import { Sidebar } from './Sidebar';
import { TopNavbar } from './TopNavbar';

export interface DashboardLayoutProps {
  children: React.ReactNode;
  className?: string;
  style?: React.CSSProperties;
}

export const DashboardLayout: React.FC<DashboardLayoutProps> = ({
  children,
  className = '',
  style,
}) => {
  const [sidebarOpen, setSidebarOpen] = useState(false);

  return (
    <div
      className={`app-dashboard-layout ${className}`}
      style={{
        display: 'flex',
        minHeight: '100vh',
        backgroundColor: 'var(--color-cream)',
        ...style,
      }}
    >
      {/* Role-Aware Left Sidebar */}
      <Sidebar isOpen={sidebarOpen} onClose={() => setSidebarOpen(false)} />

      {/* Main Content Area */}
      <div
        className="dashboard-main-area"
        style={{
          flex: 1,
          display: 'flex',
          flexDirection: 'column',
          minWidth: 0,
          minHeight: '100vh',
        }}
      >
        {/* Sticky Top Navbar */}
        <TopNavbar onToggleSidebar={() => setSidebarOpen(!sidebarOpen)} />

        {/* Scrollable Dashboard Viewport */}
        <main
          className="dashboard-content-viewport"
          style={{
            flex: 1,
            padding: '2rem clamp(1rem, 3vw, 2.5rem) 3.5rem',
            width: '100%',
            maxWidth: '1440px',
            margin: '0 auto',
            boxSizing: 'border-box',
          }}
        >
          {children}
        </main>
      </div>
    </div>
  );
};

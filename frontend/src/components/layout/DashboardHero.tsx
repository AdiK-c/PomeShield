import React from 'react';

interface DashboardHeroProps {
  badgeLabel: string;
  badgeDotColor?: string;
  badgeTextColor?: string;
  title: string | React.ReactNode;
  subtitle: string | React.ReactNode;
  action?: React.ReactNode;
  className?: string;
  style?: React.CSSProperties;
}

export const DashboardHero: React.FC<DashboardHeroProps> = ({
  badgeLabel,
  badgeDotColor = '#22c55e',
  badgeTextColor = '#4ade80',
  title,
  subtitle,
  action,
  className = '',
  style,
}) => {
  return (
    <div
      className={`app-dashboard-hero ${className}`}
      style={{
        background:
          'linear-gradient(135deg, rgba(34, 197, 94, 0.15) 0%, rgba(10, 31, 18, 0.8) 100%)',
        border: '1px solid rgba(34, 197, 94, 0.25)',
        borderRadius: 'var(--radius-lg)',
        padding: '2rem 2.5rem',
        marginBottom: '2rem',
        display: 'flex',
        justifyContent: 'space-between',
        alignItems: 'center',
        flexWrap: 'wrap',
        gap: '1.5rem',
        boxShadow: 'var(--shadow-glow)',
        ...style,
      }}
    >
      <div>
        <div
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: '0.5rem',
            marginBottom: '0.4rem',
          }}
        >
          <span
            style={{
              width: '8px',
              height: '8px',
              borderRadius: '50%',
              background: badgeDotColor,
              boxShadow: `0 0 10px ${badgeDotColor}`,
            }}
          />
          <span
            style={{
              fontSize: '0.75rem',
              fontWeight: 700,
              textTransform: 'uppercase',
              color: badgeTextColor,
              letterSpacing: '0.05em',
            }}
          >
            {badgeLabel}
          </span>
        </div>
        <h1
          style={{
            color: '#ffffff',
            fontSize: 'clamp(1.5rem, 3vw, 2rem)',
            marginBottom: '0.35rem',
          }}
        >
          {title}
        </h1>
        <p style={{ color: '#cbd5e1', fontSize: '0.95rem', maxWidth: '640px' }}>
          {subtitle}
        </p>
      </div>

      {action && <div className="app-dashboard-hero-action">{action}</div>}
    </div>
  );
};

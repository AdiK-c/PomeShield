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
  badgeDotColor = '#8EAD67',
  badgeTextColor = '#B4CE93',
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
        background: 'linear-gradient(135deg, #102B20 0%, #173D2B 100%)',
        border: '1px solid rgba(244, 241, 231, 0.15)',
        borderRadius: 'var(--radius-lg)',
        padding: '2.25rem 2.5rem',
        marginBottom: '2rem',
        display: 'flex',
        justifyContent: 'space-between',
        alignItems: 'center',
        flexWrap: 'wrap',
        gap: '1.5rem',
        color: '#FFFFFF',
        boxShadow: 'var(--shadow-md)',
        ...style,
      }}
    >
      <div>
        <div
          style={{
            display: 'inline-flex',
            alignItems: 'center',
            gap: '0.45rem',
            padding: '0.25rem 0.75rem',
            borderRadius: '999px',
            backgroundColor: 'rgba(244, 241, 231, 0.12)',
            marginBottom: '0.65rem',
          }}
        >
          <span
            style={{
              width: '7px',
              height: '7px',
              borderRadius: '50%',
              background: badgeDotColor,
              boxShadow: `0 0 6px ${badgeDotColor}`,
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
            color: '#FFFFFF',
            fontSize: 'clamp(1.5rem, 3vw, 2.25rem)',
            marginBottom: '0.35rem',
            fontWeight: 800,
          }}
        >
          {title}
        </h1>
        <p style={{ color: '#D0DDD4', fontSize: '0.975rem', maxWidth: '640px', lineHeight: 1.55 }}>
          {subtitle}
        </p>
      </div>

      {action && <div className="app-dashboard-hero-action">{action}</div>}
    </div>
  );
};

import React from 'react';
import { LucideIcon } from 'lucide-react';

export interface PageHeaderProps {
  title: string | React.ReactNode;
  subtitle?: string | React.ReactNode;
  badgeLabel?: string;
  badgeDotColor?: string;
  badgeTextColor?: string;
  icon?: LucideIcon;
  actions?: React.ReactNode;
  className?: string;
  style?: React.CSSProperties;
}

export const PageHeader: React.FC<PageHeaderProps> = ({
  title,
  subtitle,
  badgeLabel,
  badgeDotColor = '#8EAD67',
  badgeTextColor = '#B4CE93',
  icon: Icon,
  actions,
  className = '',
  style,
}) => {
  return (
    <div
      className={`app-dashboard-page-header ${className}`}
      style={{
        background: 'linear-gradient(135deg, #102B20 0%, #173D2B 100%)',
        border: '1px solid rgba(244, 241, 231, 0.15)',
        borderRadius: 'var(--radius-lg)',
        padding: '2rem 2.25rem',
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
        {badgeLabel && (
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
        )}

        <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem' }}>
          {Icon && (
            <div
              style={{
                width: '40px',
                height: '40px',
                borderRadius: '10px',
                backgroundColor: 'rgba(244, 241, 231, 0.15)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                color: '#8EAD67',
                flexShrink: 0,
              }}
            >
              <Icon size={22} />
            </div>
          )}
          <h1
            style={{
              color: '#FFFFFF',
              fontSize: 'clamp(1.5rem, 3vw, 2.15rem)',
              fontWeight: 800,
              lineHeight: 1.2,
            }}
          >
            {title}
          </h1>
        </div>

        {subtitle && (
          <p
            style={{
              color: '#D0DDD4',
              fontSize: '0.95rem',
              maxWidth: '680px',
              marginTop: '0.35rem',
              lineHeight: 1.55,
            }}
          >
            {subtitle}
          </p>
        )}
      </div>

      {actions && (
        <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', flexWrap: 'wrap' }}>
          {actions}
        </div>
      )}
    </div>
  );
};

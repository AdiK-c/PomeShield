import React from 'react';
import { LucideIcon } from 'lucide-react';

export interface StatCardProps {
  label: string;
  value: string | number;
  icon: LucideIcon;
  subtext?: string;
  colorTheme?: 'forest' | 'emerald' | 'amber' | 'ruby' | 'info';
  loading?: boolean;
  onClick?: () => void;
  className?: string;
  style?: React.CSSProperties;
}

export const StatCard: React.FC<StatCardProps> = ({
  label,
  value,
  icon: Icon,
  subtext,
  colorTheme = 'forest',
  loading = false,
  onClick,
  className = '',
  style,
}) => {
  const getThemeStyles = () => {
    switch (colorTheme) {
      case 'emerald':
        return {
          bg: 'var(--success-bg)',
          border: 'var(--success-border)',
          iconColor: 'var(--success-text)',
          valueColor: 'var(--success-text)',
        };
      case 'amber':
        return {
          bg: 'var(--warning-bg)',
          border: 'var(--warning-border)',
          iconColor: '#C97A16',
          valueColor: '#C97A16',
        };
      case 'ruby':
        return {
          bg: 'var(--danger-bg)',
          border: 'var(--danger-border)',
          iconColor: '#BD3228',
          valueColor: '#BD3228',
        };
      case 'info':
        return {
          bg: 'var(--info-bg)',
          border: 'var(--info-border)',
          iconColor: 'var(--info-text)',
          valueColor: 'var(--info-text)',
        };
      case 'forest':
      default:
        return {
          bg: 'var(--success-bg)',
          border: 'rgba(37, 53, 42, 0.15)',
          iconColor: 'var(--color-forest)',
          valueColor: 'var(--color-forest)',
        };
    }
  };

  const theme = getThemeStyles();

  return (
    <div
      className={`card ${className}`}
      onClick={onClick}
      style={{
        display: 'flex',
        alignItems: 'center',
        gap: '1.25rem',
        padding: '1.35rem 1.5rem',
        backgroundColor: '#FFFFFF',
        cursor: onClick ? 'pointer' : 'default',
        boxShadow: 'var(--shadow-card)',
        transition: 'all 0.2s ease',
        ...style,
      }}
    >
      <div
        style={{
          width: '52px',
          height: '52px',
          borderRadius: '12px',
          backgroundColor: theme.bg,
          border: `1px solid ${theme.border}`,
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          flexShrink: 0,
        }}
      >
        <Icon size={24} color={theme.iconColor} />
      </div>
      <div style={{ flex: 1, minWidth: 0 }}>
        <div
          style={{
            fontSize: '0.78rem',
            color: 'var(--color-text-muted)',
            textTransform: 'uppercase',
            letterSpacing: '0.05em',
            fontWeight: 600,
            whiteSpace: 'nowrap',
            overflow: 'hidden',
            textOverflow: 'ellipsis',
          }}
        >
          {label}
        </div>
        <div
          style={{
            fontSize: '1.85rem',
            fontWeight: 800,
            color: theme.valueColor,
            lineHeight: 1.2,
          }}
        >
          {loading ? '...' : value}
        </div>
        {subtext && (
          <div
            style={{
              fontSize: '0.75rem',
              color: 'var(--color-text-subtle)',
              marginTop: '0.2rem',
              whiteSpace: 'nowrap',
              overflow: 'hidden',
              textOverflow: 'ellipsis',
            }}
          >
            {subtext}
          </div>
        )}
      </div>
    </div>
  );
};

import React from 'react';
import { LucideIcon } from 'lucide-react';

export interface ContentCardProps {
  title?: string | React.ReactNode;
  subtitle?: string | React.ReactNode;
  icon?: LucideIcon;
  badge?: React.ReactNode;
  actions?: React.ReactNode;
  children: React.ReactNode;
  className?: string;
  style?: React.CSSProperties;
  bodyStyle?: React.CSSProperties;
}

export const ContentCard: React.FC<ContentCardProps> = ({
  title,
  subtitle,
  icon: Icon,
  badge,
  actions,
  children,
  className = '',
  style,
  bodyStyle,
}) => {
  const hasHeader = Boolean(title || subtitle || Icon || badge || actions);

  return (
    <div
      className={`card ${className}`}
      style={{
        padding: '1.75rem',
        backgroundColor: '#FFFFFF',
        boxShadow: 'var(--shadow-card)',
        border: '1px solid var(--border-subtle)',
        display: 'flex',
        flexDirection: 'column',
        ...style,
      }}
    >
      {hasHeader && (
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'flex-start',
            marginBottom: '1.25rem',
            paddingBottom: '1rem',
            borderBottom: '1px solid rgba(37, 53, 42, 0.08)',
            flexWrap: 'wrap',
            gap: '0.75rem',
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.65rem' }}>
            {Icon && (
              <div
                style={{
                  width: '36px',
                  height: '36px',
                  borderRadius: '10px',
                  backgroundColor: 'var(--success-bg)',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  color: 'var(--color-forest)',
                  flexShrink: 0,
                }}
              >
                <Icon size={18} />
              </div>
            )}
            <div>
              {title && (
                <h3
                  style={{
                    fontSize: '1.15rem',
                    fontWeight: 700,
                    color: 'var(--color-forest)',
                    lineHeight: 1.25,
                  }}
                >
                  {title}
                </h3>
              )}
              {subtitle && (
                <div
                  style={{
                    fontSize: '0.825rem',
                    color: 'var(--color-text-muted)',
                    marginTop: '0.2rem',
                  }}
                >
                  {subtitle}
                </div>
              )}
            </div>
            {badge && <div>{badge}</div>}
          </div>

          {actions && (
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              {actions}
            </div>
          )}
        </div>
      )}

      <div style={{ flex: 1, ...bodyStyle }}>{children}</div>
    </div>
  );
};

import React from 'react';
import { LucideIcon } from 'lucide-react';

interface EmptyStateProps {
  icon: LucideIcon;
  title: string;
  description: string;
  action?: React.ReactNode;
  className?: string;
  style?: React.CSSProperties;
}

export const EmptyState: React.FC<EmptyStateProps> = ({
  icon: Icon,
  title,
  description,
  action,
  className = '',
  style,
}) => {
  return (
    <div
      className={`card ${className}`}
      style={{
        padding: '3.5rem 1.5rem',
        textAlign: 'center',
        backgroundColor: '#FFFFFF',
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        ...style,
      }}
    >
      <div
        style={{
          width: '64px',
          height: '64px',
          borderRadius: '50%',
          background: 'var(--color-surface)',
          border: '1px solid rgba(37, 53, 42, 0.1)',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          marginBottom: '1.25rem',
          color: 'var(--color-forest)',
        }}
      >
        <Icon size={30} />
      </div>
      <h3
        style={{
          fontSize: '1.2rem',
          fontWeight: 700,
          color: 'var(--color-forest)',
          marginBottom: '0.4rem',
        }}
      >
        {title}
      </h3>
      <p
        style={{
          fontSize: '0.9rem',
          color: 'var(--color-text-muted)',
          maxWidth: '440px',
          margin: '0 auto 1.5rem',
          lineHeight: 1.6,
        }}
      >
        {description}
      </p>
      {action && <div>{action}</div>}
    </div>
  );
};

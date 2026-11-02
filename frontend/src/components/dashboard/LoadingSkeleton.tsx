import React from 'react';

interface LoadingSkeletonProps {
  lines?: number;
  height?: string | number;
  type?: 'card' | 'table' | 'metric' | 'text';
  count?: number;
}

export const LoadingSkeleton: React.FC<LoadingSkeletonProps> = ({
  lines = 3,
  height,
  type = 'text',
  count = 1,
}) => {
  const items = Array.from({ length: count });

  if (type === 'metric') {
    return (
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: '1.25rem' }}>
        {items.map((_, i) => (
          <div
            key={i}
            className="card animate-pulse"
            style={{
              padding: '1.5rem',
              display: 'flex',
              alignItems: 'center',
              gap: '1rem',
              backgroundColor: '#FFFFFF',
            }}
          >
            <div style={{ width: '48px', height: '48px', borderRadius: '12px', backgroundColor: 'var(--color-surface)' }} />
            <div style={{ flex: 1 }}>
              <div style={{ height: '12px', width: '50%', backgroundColor: 'var(--color-surface)', borderRadius: '4px', marginBottom: '8px' }} />
              <div style={{ height: '24px', width: '35%', backgroundColor: 'var(--color-surface)', borderRadius: '6px' }} />
            </div>
          </div>
        ))}
      </div>
    );
  }

  if (type === 'card') {
    return (
      <div className="card animate-pulse" style={{ padding: '2rem', backgroundColor: '#FFFFFF', minHeight: height || '220px' }}>
        <div style={{ height: '18px', width: '40%', backgroundColor: 'var(--color-surface)', borderRadius: '6px', marginBottom: '1.25rem' }} />
        <div style={{ height: '12px', width: '80%', backgroundColor: 'var(--color-surface)', borderRadius: '4px', marginBottom: '1rem' }} />
        <div style={{ height: '12px', width: '65%', backgroundColor: 'var(--color-surface)', borderRadius: '4px', marginBottom: '1rem' }} />
        <div style={{ height: '12px', width: '50%', backgroundColor: 'var(--color-surface)', borderRadius: '4px' }} />
      </div>
    );
  }

  if (type === 'table') {
    return (
      <div className="card animate-pulse" style={{ padding: '1.5rem', backgroundColor: '#FFFFFF' }}>
        <div style={{ height: '16px', width: '30%', backgroundColor: 'var(--color-surface)', borderRadius: '4px', marginBottom: '1.5rem' }} />
        <div style={{ display: 'flex', flexDirection: 'column', gap: '1rem' }}>
          {Array.from({ length: lines }).map((_, i) => (
            <div key={i} style={{ height: '36px', width: '100%', backgroundColor: 'var(--color-surface)', borderRadius: '6px' }} />
          ))}
        </div>
      </div>
    );
  }

  return (
    <div className="animate-pulse" style={{ display: 'flex', flexDirection: 'column', gap: '0.65rem' }}>
      {Array.from({ length: lines }).map((_, i) => (
        <div
          key={i}
          style={{
            height: height || '14px',
            width: i === lines - 1 ? '60%' : '100%',
            backgroundColor: 'var(--color-surface)',
            borderRadius: '4px',
          }}
        />
      ))}
    </div>
  );
};

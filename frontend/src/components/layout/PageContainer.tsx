import React from 'react';

interface PageContainerProps {
  children: React.ReactNode;
  maxWidth?: number | string;
  padding?: string;
  className?: string;
  style?: React.CSSProperties;
}

export const PageContainer: React.FC<PageContainerProps> = ({
  children,
  maxWidth = 1240,
  padding = '2rem 1.25rem 3rem',
  className = '',
  style,
}) => {
  return (
    <div
      className={`container app-page-container ${className}`}
      style={{
        maxWidth: typeof maxWidth === 'number' ? `${maxWidth}px` : maxWidth,
        padding,
        width: '100%',
        margin: '0 auto',
        ...style,
      }}
    >
      {children}
    </div>
  );
};

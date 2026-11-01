import React from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, ArrowLeft } from 'lucide-react';

export const NotFoundPage: React.FC = () => {
  return (
    <div className="container" style={{ padding: '5rem 1rem', textAlign: 'center' }}>
      <div className="card" style={{ maxWidth: '480px', margin: '0 auto', padding: '3rem 2rem' }}>
        <AlertCircle size={54} color="var(--warning)" style={{ margin: '0 auto 1rem' }} />
        <h1 style={{ fontSize: '2rem', marginBottom: '0.5rem' }}>404</h1>
        <h2 style={{ fontSize: '1.25rem', marginBottom: '0.75rem', color: 'var(--neutral-800)' }}>
          Page Not Found
        </h2>
        <p style={{ color: 'var(--neutral-600)', marginBottom: '1.75rem', fontSize: '0.9rem' }}>
          The requested diagnostic resource or page does not exist or has been relocated.
        </p>
        <Link to="/" className="btn btn-primary">
          <ArrowLeft size={16} /> Return to Home
        </Link>
      </div>
    </div>
  );
};

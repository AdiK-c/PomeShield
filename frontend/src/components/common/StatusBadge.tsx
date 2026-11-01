import React from 'react';
import { useLanguage } from '../../context/LanguageContext';
import { CheckCircle2, AlertTriangle, HelpCircle, Check, Edit3, XCircle } from 'lucide-react';

interface StatusBadgeProps {
  status: string;
}

export const StatusBadge: React.FC<StatusBadgeProps> = ({ status }) => {
  const { t } = useLanguage();

  switch (status?.toUpperCase()) {
    case 'PREDICTION_ACCEPTED':
    case 'ACCEPTED':
      return (
        <span className="badge badge-accepted">
          <CheckCircle2 size={13} /> {t('accepted')}
        </span>
      );

    case 'REVIEW_REQUIRED':
      return (
        <span className="badge badge-review">
          <AlertTriangle size={13} /> {t('reviewRequired')}
        </span>
      );

    case 'SEVERITY_UNAVAILABLE':
      return (
        <span className="badge badge-neutral" style={{ background: '#f1f5f9', color: '#475569' }}>
          <HelpCircle size={13} /> {t('severityUnavailable')}
        </span>
      );

    case 'APPROVED':
      return (
        <span className="badge badge-accepted">
          <Check size={13} /> Verified Approved
        </span>
      );

    case 'CORRECTED':
      return (
        <span className="badge" style={{ backgroundColor: '#f3e8ff', color: '#7e22ce', border: '1px solid #d8b4fe' }}>
          <Edit3 size={13} /> Expert Corrected
        </span>
      );

    case 'REJECTED':
      return (
        <span className="badge badge-danger">
          <XCircle size={13} /> Rejected / Invalid
        </span>
      );

    case 'PENDING':
      return (
        <span className="badge badge-review">
          <AlertTriangle size={13} /> Pending Review
        </span>
      );

    default:
      return <span className="badge badge-neutral">{status || 'UNKNOWN'}</span>;
  }
};

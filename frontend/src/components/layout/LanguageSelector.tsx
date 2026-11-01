import React from 'react';
import { useLanguage } from '../../context/LanguageContext';
import { Globe } from 'lucide-react';

interface LanguageSelectorProps {
  className?: string;
  style?: React.CSSProperties;
}

export const LanguageSelector: React.FC<LanguageSelectorProps> = ({ className, style }) => {
  const { language, setLanguage } = useLanguage();

  const toggleLanguage = () => {
    setLanguage(language === 'en' ? 'mr' : 'en');
  };

  return (
    <button
      type="button"
      onClick={toggleLanguage}
      className={`app-language-selector ${className || ''}`}
      title={language === 'en' ? 'मराठीमध्ये भाषा बदला' : 'Switch to English'}
      style={{
        background: 'rgba(255, 255, 255, 0.06)',
        border: '1px solid rgba(255, 255, 255, 0.14)',
        color: '#f8fafc',
        padding: '0.42rem 0.85rem',
        borderRadius: 'var(--radius-full)',
        display: 'inline-flex',
        alignItems: 'center',
        gap: '0.45rem',
        cursor: 'pointer',
        fontSize: '0.8125rem',
        fontWeight: 600,
        transition: 'all 0.2s ease',
        whiteSpace: 'nowrap',
        lineHeight: 1,
        ...style,
      }}
    >
      <Globe size={14} color="#4ade80" />
      <span>{language === 'en' ? 'मराठी' : 'English'}</span>
    </button>
  );
};

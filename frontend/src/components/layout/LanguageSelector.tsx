import React from 'react';
import { useLanguage } from '../../context/LanguageContext';
import { Globe } from 'lucide-react';

interface LanguageSelectorProps {
  className?: string;
  style?: React.CSSProperties;
  variant?: 'light' | 'dark';
}

export const LanguageSelector: React.FC<LanguageSelectorProps> = ({
  className,
  style,
  variant = 'light',
}) => {
  const { language, setLanguage } = useLanguage();

  const toggleLanguage = () => {
    setLanguage(language === 'en' ? 'mr' : 'en');
  };

  const isDark = variant === 'dark';

  return (
    <button
      type="button"
      onClick={toggleLanguage}
      className={`app-language-selector ${className || ''}`}
      title={language === 'en' ? 'मराठीमध्ये भाषा बदला' : 'Switch to English'}
      style={{
        background: isDark ? 'rgba(244, 241, 231, 0.12)' : 'var(--color-surface, #F4F1E7)',
        border: isDark ? '1px solid rgba(244, 241, 231, 0.22)' : '1px solid rgba(37, 53, 42, 0.18)',
        color: isDark ? '#FFFFFF' : '#1A3323',
        padding: '0.45rem 0.85rem',
        borderRadius: 'var(--radius-full)',
        display: 'inline-flex',
        alignItems: 'center',
        gap: '0.45rem',
        cursor: 'pointer',
        fontSize: '0.8125rem',
        fontWeight: 700,
        transition: 'all 0.2s ease',
        whiteSpace: 'nowrap',
        lineHeight: 1,
        ...style,
      }}
    >
      <Globe size={14} color={isDark ? '#8EAD67' : '#2A6B37'} />
      <span>{language === 'en' ? 'मराठी' : 'English'}</span>
    </button>
  );
};

import React from 'react';
import { Link } from 'react-router-dom';
import { useLanguage } from '../../context/LanguageContext';
import { AlertCircle, ExternalLink, ShieldCheck, Sprout } from 'lucide-react';

export const Footer: React.FC = () => {
  const { language, t } = useLanguage();

  return (
    <footer
      style={{
        backgroundColor: '#030a05',
        color: '#94a3b8',
        padding: '3rem 0 2rem',
        marginTop: 'auto',
        borderTop: '1px solid rgba(255, 255, 255, 0.08)',
      }}
    >
      <div className="container" style={{ padding: '0 1.25rem' }}>
        {/* Concise Agricultural Safety Notice */}
        <div
          style={{
            backgroundColor: 'rgba(245, 158, 11, 0.06)',
            border: '1px solid rgba(245, 158, 11, 0.2)',
            borderRadius: '10px',
            padding: '1rem 1.25rem',
            marginBottom: '2.5rem',
            display: 'flex',
            alignItems: 'flex-start',
            gap: '0.85rem',
            color: '#fef3c7',
          }}
        >
          <AlertCircle size={20} style={{ flexShrink: 0, marginTop: '2px', color: '#fbbf24' }} />
          <div style={{ fontSize: '0.85rem', lineHeight: '1.55', color: '#cbd5e1' }}>
            <strong style={{ color: '#fbbf24', marginRight: '0.35rem' }}>
              {language === 'mr' ? 'महत्त्वाची कृषी सूचना:' : 'Agricultural Notice:'}
            </strong>
            {t('statutoryDisclaimer')}
          </div>
        </div>

        {/* 4-Column Useful Information Grid */}
        <div
          style={{
            display: 'grid',
            gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))',
            gap: '2.5rem',
            marginBottom: '2.5rem',
          }}
        >
          {/* Column 1: Product Identity & Purpose */}
          <div>
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.6rem', marginBottom: '0.85rem' }}>
              <div
                style={{
                  width: '32px',
                  height: '32px',
                  borderRadius: '8px',
                  background: 'rgba(34, 197, 94, 0.2)',
                  border: '1px solid rgba(34, 197, 94, 0.35)',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                }}
              >
                <Sprout size={18} color="#4ade80" />
              </div>
              <span
                style={{
                  fontFamily: 'var(--font-display)',
                  fontWeight: 800,
                  fontSize: '1.15rem',
                  color: '#ffffff',
                }}
              >
                {language === 'mr' ? 'डाळिंब रक्षक' : 'PomeShield'}
              </span>
            </div>
            <p style={{ fontSize: '0.85rem', lineHeight: '1.6', color: '#94a3b8' }}>
              {language === 'mr'
                ? 'डाळिंब बागांच्या संरक्षणासाठी शेतकरी आणि कृषी तज्ज्ञांसाठी पीक आरोग्य मार्गदर्शन व सराव सल्ला प्रणाली.'
                : 'A dedicated crop health guidance and advisory system for pomegranate growers and agricultural experts.'}
            </p>
          </div>

          {/* Column 2: Supported Diseases */}
          <div>
            <h4
              style={{
                color: '#ffffff',
                marginBottom: '0.85rem',
                fontSize: '0.9rem',
                fontWeight: 700,
                textTransform: 'uppercase',
                letterSpacing: '0.05em',
              }}
            >
              {language === 'mr' ? 'समर्थित रोग प्रकार' : 'Supported Diseases'}
            </h4>
            <ul style={{ listStyle: 'none', fontSize: '0.85rem', lineHeight: '2', padding: 0, margin: 0 }}>
              <li>
                <Link to="/advisory?disease=bacterial_blight" style={{ color: '#cbd5e1', textDecoration: 'none' }}>
                  {language === 'mr' ? 'बॅक्टेरियल ब्लाइट (तेल्या)' : 'Bacterial Blight (Telya)'}
                </Link>
              </li>
              <li>
                <Link to="/advisory?disease=anthracnose" style={{ color: '#cbd5e1', textDecoration: 'none' }}>
                  {language === 'mr' ? 'अँथ्रॅकनोज (काळे ठिपके)' : 'Anthracnose (Fruit & Twig)'}
                </Link>
              </li>
              <li>
                <Link to="/advisory?disease=cercospora" style={{ color: '#cbd5e1', textDecoration: 'none' }}>
                  {language === 'mr' ? 'सर्कोस्पोरा करपा' : 'Cercospora Leaf & Fruit Spot'}
                </Link>
              </li>
              <li>
                <Link to="/advisory?disease=alternaria" style={{ color: '#cbd5e1', textDecoration: 'none' }}>
                  {language === 'mr' ? 'अल्टरनेरिया फळ ठिपके' : 'Alternaria Fruit Rot'}
                </Link>
              </li>
              <li>
                <Link to="/advisory?disease=healthy" style={{ color: '#cbd5e1', textDecoration: 'none' }}>
                  {language === 'mr' ? 'निरोगी डाळिंब' : 'Healthy Foliage & Fruit'}
                </Link>
              </li>
            </ul>
          </div>

          {/* Column 3: Agricultural Extension & Research */}
          <div>
            <h4
              style={{
                color: '#ffffff',
                marginBottom: '0.85rem',
                fontSize: '0.9rem',
                fontWeight: 700,
                textTransform: 'uppercase',
                letterSpacing: '0.05em',
              }}
            >
              {language === 'mr' ? 'कृषी संशोधन संदर्भ' : 'Agricultural Reference'}
            </h4>
            <p style={{ fontSize: '0.85rem', lineHeight: '1.6', color: '#94a3b8', marginBottom: '0.75rem' }}>
              ICAR - National Research Centre on Pomegranate (NRCP), Solapur, Maharashtra 413255.
            </p>
            <a
              href="https://nrcpomegranate.icar.gov.in"
              target="_blank"
              rel="noopener noreferrer"
              style={{
                display: 'inline-flex',
                alignItems: 'center',
                gap: '0.35rem',
                color: '#4ade80',
                fontSize: '0.85rem',
                fontWeight: 600,
                textDecoration: 'none',
              }}
            >
              nrcpomegranate.icar.gov.in <ExternalLink size={13} />
            </a>
          </div>

          {/* Column 4: Standards & Ethics */}
          <div>
            <h4
              style={{
                color: '#ffffff',
                marginBottom: '0.85rem',
                fontSize: '0.9rem',
                fontWeight: 700,
                textTransform: 'uppercase',
                letterSpacing: '0.05em',
              }}
            >
              {language === 'mr' ? 'सुरक्षा व मानके' : 'Safety & Data Privacy'}
            </h4>
            <ul style={{ listStyle: 'none', fontSize: '0.85rem', lineHeight: '2', padding: 0, margin: 0 }}>
              <li style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', color: '#cbd5e1' }}>
                <ShieldCheck size={16} color="#4ade80" />
                {language === 'mr' ? 'शेतकरी डेटा गोपनीयता' : 'Farmer Data Isolation'}
              </li>
              <li style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', color: '#cbd5e1' }}>
                <ShieldCheck size={16} color="#4ade80" />
                {language === 'mr' ? 'कृषी तज्ज्ञ पुनरावलोकन' : 'Expert Agronomist Triage'}
              </li>
              <li style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', color: '#cbd5e1' }}>
                <ShieldCheck size={16} color="#4ade80" />
                {language === 'mr' ? 'लक्षण स्पष्टीकरण' : 'Visual Symptom Highlighting'}
              </li>
            </ul>
          </div>
        </div>

        {/* Bottom Bar: Copyright & Attribution */}
        <div
          style={{
            borderTop: '1px solid rgba(255, 255, 255, 0.08)',
            paddingTop: '1.5rem',
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            flexWrap: 'wrap',
            gap: '1rem',
            fontSize: '0.8125rem',
            color: '#64748b',
          }}
        >
          <div>
            © {new Date().getFullYear()} PomeShield. Pomegranate Crop Health &amp; Advisory.
          </div>
          <div>
            {language === 'mr'
              ? 'डाळिंब उत्पादक शेतकऱ्यांसाठी समर्पित'
              : 'Designed for Pomegranate Crop Protection'}
          </div>
        </div>
      </div>
    </footer>
  );
};

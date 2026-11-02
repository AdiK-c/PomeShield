import React from 'react';
import { Link } from 'react-router-dom';
import { useLanguage } from '../../context/LanguageContext';
import { AlertCircle, ExternalLink, ShieldCheck, Sprout } from 'lucide-react';

export const Footer: React.FC = () => {
  const { language, t } = useLanguage();

  return (
    <footer
      style={{
        backgroundColor: '#102B20',
        color: '#D0DDD4',
        padding: '3.5rem 0 2rem',
        marginTop: 'auto',
        borderTop: '1px solid rgba(244, 241, 231, 0.12)',
      }}
    >
      <div className="container" style={{ padding: '0 1.25rem' }}>
        {/* Concise Agricultural Safety Notice */}
        <div
          style={{
            backgroundColor: 'rgba(231, 169, 75, 0.1)',
            border: '1px solid rgba(231, 169, 75, 0.28)',
            borderRadius: '12px',
            padding: '1.15rem 1.35rem',
            marginBottom: '2.5rem',
            display: 'flex',
            alignItems: 'flex-start',
            gap: '0.95rem',
            color: '#FAF8F2',
          }}
        >
          <AlertCircle size={22} style={{ flexShrink: 0, marginTop: '2px', color: '#E7A94B' }} />
          <div style={{ fontSize: '0.875rem', lineHeight: '1.6', color: '#FAF8F2' }}>
            <strong style={{ color: '#E7A94B', marginRight: '0.4rem', fontWeight: 700 }}>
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
            <div style={{ display: 'flex', alignItems: 'center', gap: '0.65rem', marginBottom: '0.95rem' }}>
              <div
                style={{
                  width: '34px',
                  height: '34px',
                  borderRadius: '10px',
                  background: 'linear-gradient(135deg, #173D2B 0%, #1A4934 100%)',
                  border: '1.5px solid #8EAD67',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                }}
              >
                <Sprout size={20} color="#8EAD67" />
              </div>
              <span
                style={{
                  fontFamily: 'var(--font-display)',
                  fontWeight: 800,
                  fontSize: '1.2rem',
                  color: '#FFFFFF',
                }}
              >
                {language === 'mr' ? 'डाळिंब रक्षक' : 'PomeShield'}
              </span>
            </div>
            <p style={{ fontSize: '0.875rem', lineHeight: '1.65', color: '#B4CE93' }}>
              {language === 'mr'
                ? 'डाळिंब बागांच्या संरक्षणासाठी शेतकरी आणि कृषी तज्ज्ञांसाठी पीक आरोग्य मार्गदर्शन व सराव सल्ला प्रणाली.'
                : 'A dedicated crop health guidance and advisory system for pomegranate growers and agricultural experts.'}
            </p>
          </div>

          {/* Column 2: Supported Diseases */}
          <div>
            <h4
              style={{
                color: '#FFFFFF',
                marginBottom: '0.95rem',
                fontSize: '0.9rem',
                fontWeight: 700,
                textTransform: 'uppercase',
                letterSpacing: '0.06em',
              }}
            >
              {language === 'mr' ? 'समर्थित रोग प्रकार' : 'Supported Diseases'}
            </h4>
            <ul style={{ listStyle: 'none', fontSize: '0.85rem', lineHeight: '2.1', padding: 0, margin: 0 }}>
              <li>
                <Link to="/advisory?disease=bacterial_blight" style={{ color: '#FAF8F2', textDecoration: 'none' }}>
                  {language === 'mr' ? 'बॅक्टेरियल ब्लाइट (तेल्या)' : 'Bacterial Blight (Telya)'}
                </Link>
              </li>
              <li>
                <Link to="/advisory?disease=anthracnose" style={{ color: '#FAF8F2', textDecoration: 'none' }}>
                  {language === 'mr' ? 'अँथ्रॅकनोज (काळे ठिपके)' : 'Anthracnose (Fruit & Twig)'}
                </Link>
              </li>
              <li>
                <Link to="/advisory?disease=cercospora" style={{ color: '#FAF8F2', textDecoration: 'none' }}>
                  {language === 'mr' ? 'सर्कोस्पोरा करपा' : 'Cercospora Leaf & Fruit Spot'}
                </Link>
              </li>
              <li>
                <Link to="/advisory?disease=alternaria" style={{ color: '#FAF8F2', textDecoration: 'none' }}>
                  {language === 'mr' ? 'अल्टरनेरिया फळ ठिपके' : 'Alternaria Fruit Rot'}
                </Link>
              </li>
              <li>
                <Link to="/advisory?disease=healthy" style={{ color: '#FAF8F2', textDecoration: 'none' }}>
                  {language === 'mr' ? 'निरोगी डाळिंब' : 'Healthy Foliage & Fruit'}
                </Link>
              </li>
            </ul>
          </div>

          {/* Column 3: Agricultural Extension & Research */}
          <div>
            <h4
              style={{
                color: '#FFFFFF',
                marginBottom: '0.95rem',
                fontSize: '0.9rem',
                fontWeight: 700,
                textTransform: 'uppercase',
                letterSpacing: '0.06em',
              }}
            >
              {language === 'mr' ? 'कृषी संशोधन संदर्भ' : 'Agricultural Reference'}
            </h4>
            <p style={{ fontSize: '0.875rem', lineHeight: '1.65', color: '#D0DDD4', marginBottom: '0.85rem' }}>
              ICAR - National Research Centre on Pomegranate (NRCP), Solapur, Maharashtra 413255.
            </p>
            <a
              href="https://nrcpomegranate.icar.gov.in"
              target="_blank"
              rel="noopener noreferrer"
              style={{
                display: 'inline-flex',
                alignItems: 'center',
                gap: '0.4rem',
                color: '#E7A94B',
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
                color: '#FFFFFF',
                marginBottom: '0.95rem',
                fontSize: '0.9rem',
                fontWeight: 700,
                textTransform: 'uppercase',
                letterSpacing: '0.06em',
              }}
            >
              {language === 'mr' ? 'सुरक्षा व मानके' : 'Safety & Data Privacy'}
            </h4>
            <ul style={{ listStyle: 'none', fontSize: '0.85rem', lineHeight: '2.1', padding: 0, margin: 0 }}>
              <li style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', color: '#D0DDD4' }}>
                <ShieldCheck size={16} color="#8EAD67" />
                {language === 'mr' ? 'शेतकरी डेटा गोपनीयता' : 'Farmer Data Isolation'}
              </li>
              <li style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', color: '#D0DDD4' }}>
                <ShieldCheck size={16} color="#8EAD67" />
                {language === 'mr' ? 'कृषी तज्ज्ञ पुनरावलोकन' : 'Expert Agronomist Triage'}
              </li>
              <li style={{ display: 'flex', alignItems: 'center', gap: '0.5rem', color: '#D0DDD4' }}>
                <ShieldCheck size={16} color="#8EAD67" />
                {language === 'mr' ? 'लक्षण स्पष्टीकरण' : 'Visual Symptom Highlighting'}
              </li>
            </ul>
          </div>
        </div>

        {/* Bottom Bar: Copyright & Attribution */}
        <div
          style={{
            borderTop: '1px solid rgba(244, 241, 231, 0.1)',
            paddingTop: '1.5rem',
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            flexWrap: 'wrap',
            gap: '1rem',
            fontSize: '0.8125rem',
            color: '#8EAD67',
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

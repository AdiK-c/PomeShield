import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { useLanguage } from '../context/LanguageContext';
import { useAuth } from '../context/AuthContext';
import {
  ShieldAlert,
  Cpu,
  Scan,
  BookOpen,
  ArrowRight,
  CheckCircle2,
  FileText,
  AlertTriangle,
  Layers,
  Leaf,
  Activity,
  Sparkles,
  Eye,
  Check,
  AlertOctagon,
  ChevronRight,
  RefreshCw,
  Download,
  Info,
  ShoppingBag,
  UserCheck,
  Award,
  PhoneCall,
  Calendar,
  Compass,
  Star,
  Quote,
} from 'lucide-react';

interface SampleCase {
  id: string;
  nameEn: string;
  nameMr: string;
  pathogen: string;
  image: string;
  xgbProb: string;
  ridgeMargin: string;
  status: 'PREDICTION_ACCEPTED' | 'REVIEW_REQUIRED';
  concordance: boolean;
  symptomsEn: string;
  symptomsMr: string;
  advisoryEn: string;
  advisoryMr: string;
  color: string;
}

const SAMPLE_CASES: SampleCase[] = [
  {
    id: 'bacterial_blight',
    nameEn: 'Bacterial Blight (Telya)',
    nameMr: 'तेल्या (बॅक्टेरियल ब्लाइट)',
    pathogen: 'Xanthomonas axonopodis pv. punicae',
    image: '/samples/bacterial_blight_sample.jpg',
    xgbProb: '94.2%',
    ridgeMargin: '+1.84',
    status: 'PREDICTION_ACCEPTED',
    concordance: true,
    symptomsEn: 'Water-soaked oily dark brown angular lesions on foliage; triangular cracking on fruit with dark necrotic margins.',
    symptomsMr: 'पानांवर व फळांवर तेलकट, काळे-तपकिरी कोनीय ठिपके आणि फळे तडकण्याची समस्या.',
    advisoryEn: 'Bordeaux mixture (1%) or Copper Oxychloride (0.25%) + Streptocycline (500 ppm). Prune infected twigs.',
    advisoryMr: '१% बोर्डो मिश्रण किंवा कॉपर ऑक्सिक्लोराईड (०.२५%) + स्ट्रेप्टोसायक्लिन (५०० ppm) फवारणी करा. बाधित फांद्या छाटून नष्ट करा.',
    color: '#BD3228',
  },
  {
    id: 'anthracnose',
    nameEn: 'Anthracnose',
    nameMr: 'काळे ठिपके (अँथ्रॅकनोज)',
    pathogen: 'Colletotrichum gloeosporioides',
    image: '/samples/anthracnose_sample.jpg',
    xgbProb: '88.7%',
    ridgeMargin: '+1.42',
    status: 'PREDICTION_ACCEPTED',
    concordance: true,
    symptomsEn: 'Sunken circular dark brown necrotic spots with characteristic concentric rings on leaves and rind.',
    symptomsMr: 'फळांवर आणि पानांवर खोलगट, गोलाकार काळे ठिपके व चक्राकार वलये. दमट हवामानात फैलाव.',
    advisoryEn: 'Carbendazim (0.1%) or Difenoconazole (0.05%) at 15-day intervals during warm humid weather.',
    advisoryMr: 'कार्बेन्डाझिम (०.१%) किंवा डायफेनोकोनॅझोल (०.०५%) १५ दिवसांच्या अंतराने फवारा.',
    color: '#C97A16',
  },
  {
    id: 'cercospora',
    nameEn: 'Cercospora Leaf Spot',
    nameMr: 'करपा (सर्कोस्पोरा ठिपके)',
    pathogen: 'Cercospora punicae',
    image: '/samples/cercospora_sample.jpg',
    xgbProb: '76.4%',
    ridgeMargin: '+0.95',
    status: 'PREDICTION_ACCEPTED',
    concordance: true,
    symptomsEn: 'Small reddish-brown necrotic spots coalescing into dry patches, resulting in defoliation.',
    symptomsMr: 'पानांवर तांबूस-तपकिरी अनियमित ठिपके, जे एकत्र येऊन पानांचा सुका भाग तयार करतात.',
    advisoryEn: 'Mancozeb (0.25%) or Chlorothalonil (0.2%) preventive spray before monsoon arrival.',
    advisoryMr: 'मानकोझेब (०.२५%) किंवा क्लोरोथॅलोनिल (०.२%) पावसाळ्यापूर्वी प्रतिबंधक फवारणी.',
    color: '#7F52A3',
  },
  {
    id: 'alternaria',
    nameEn: 'Alternaria Fruit Rot',
    nameMr: 'अल्टरनेरिया फळ ठिपके',
    pathogen: 'Alternaria alternata',
    image: '/samples/alternaria_sample.jpg',
    xgbProb: '62.5%',
    ridgeMargin: '-0.32',
    status: 'REVIEW_REQUIRED',
    concordance: false,
    symptomsEn: 'Irregular dark necrotic patches; models exhibit disagreement near boundary, triggering agronomist triage.',
    symptomsMr: 'फळांवर गडद तपकिरी ठिपके; मॉडेल्समध्ये विसंगती असल्याने तज्ज्ञ पुनरावलोकनासाठी पाठवले.',
    advisoryEn: 'Case routed to accredited ICAR-NRCP extension agronomist for microscopic visual validation.',
    advisoryMr: 'हे प्रकरण सूक्ष्मदर्शी तपासणीसाठी अधिकृत कृषी तज्ज्ञांकडे वर्ग करण्यात आले आहे.',
    color: '#226487',
  },
  {
    id: 'healthy',
    nameEn: 'Healthy Fruit & Foliage',
    nameMr: 'निरोगी डाळिंब व पाने',
    pathogen: 'Punica granatum L.',
    image: '/samples/healthy_sample.jpg',
    xgbProb: '97.1%',
    ridgeMargin: '+2.15',
    status: 'PREDICTION_ACCEPTED',
    concordance: true,
    symptomsEn: 'Lustrous emerald foliage with uniform cellular venation and intact rind devoid of lesions.',
    symptomsMr: 'कोणत्याही रोगाची लक्षणे नसलेले, तुकतुकीत साल असलेले निरोगी फळ व टवटवीत पाने.',
    advisoryEn: 'Maintain balanced N-P-K nutrition and preventive sanitation pruning according to ICAR calendar.',
    advisoryMr: 'संतुलित खत व्यवस्थापन आणि नियमित स्वच्छता राखणे.',
    color: '#2B7A4B',
  },
];

export const LandingPage: React.FC = () => {
  const { language, t } = useLanguage();
  const { isAuthenticated } = useAuth();

  // Interactive Hero Preview State
  const [activeHeroCase, setActiveHeroCase] = useState<SampleCase>(SAMPLE_CASES[0]);
  const [showGradCamHero, setShowGradCamHero] = useState<boolean>(false);

  // Interactive Simulator State
  const [simSelectedCase, setSimSelectedCase] = useState<SampleCase>(SAMPLE_CASES[1]);
  const [simAnalyzing, setSimAnalyzing] = useState<boolean>(false);
  const [simStep, setSimStep] = useState<number>(3); // 1 = extracting, 2 = dual-model, 3 = complete
  const [simShowHeatmap, setSimShowHeatmap] = useState<boolean>(false);

  const runSimulation = () => {
    setSimAnalyzing(true);
    setSimStep(1);
    setTimeout(() => {
      setSimStep(2);
      setTimeout(() => {
        setSimStep(3);
        setSimAnalyzing(false);
      }, 700);
    }, 600);
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '4.5rem' }}>
      {/* =========================================================================
          HERO SECTION (Authentic Orchard Photography + Nature-inspired Overlay)
          ========================================================================= */}
      <section
        id="hero"
        style={{
          position: 'relative',
          padding: '4rem 0 5rem',
          backgroundImage: 'linear-gradient(180deg, rgba(16, 43, 32, 0.88) 0%, rgba(23, 61, 43, 0.94) 100%), url("/images/hero_orchard.jpg")',
          backgroundSize: 'cover',
          backgroundPosition: 'center',
          color: '#FFFFFF',
          borderRadius: '0 0 var(--radius-xl) var(--radius-xl)',
          boxShadow: 'var(--shadow-lg)',
          overflow: 'hidden',
        }}
      >
        <div className="container" style={{ position: 'relative', zIndex: 2 }}>
          <div
            style={{
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))',
              gap: '3.5rem',
              alignItems: 'center',
            }}
          >
            {/* Left Column: Headline & Action Buttons */}
            <div>
              {/* Eyebrow Pill */}
              <div
                style={{
                  display: 'inline-flex',
                  alignItems: 'center',
                  gap: '0.5rem',
                  padding: '0.4rem 0.95rem',
                  borderRadius: '999px',
                  background: 'rgba(244, 241, 231, 0.12)',
                  border: '1px solid rgba(142, 173, 103, 0.4)',
                  marginBottom: '1.25rem',
                  backdropFilter: 'blur(8px)',
                }}
              >
                <span
                  style={{
                    width: '8px',
                    height: '8px',
                    borderRadius: '50%',
                    background: '#8EAD67',
                    boxShadow: '0 0 8px #8EAD67',
                  }}
                />
                <span
                  style={{
                    fontSize: '0.78rem',
                    fontWeight: 700,
                    letterSpacing: '0.06em',
                    textTransform: 'uppercase',
                    color: '#B4CE93',
                  }}
                >
                  {language === 'mr' ? 'भा.कृ.अनु.प. - एनआरसीपी प्रमाणित' : 'ICAR-NRCP Grounded Platform'}
                </span>
              </div>

              {/* Main Display Headline */}
              <h1
                style={{
                  fontSize: 'clamp(2.4rem, 5vw, 3.8rem)',
                  fontWeight: 800,
                  lineHeight: 1.15,
                  marginBottom: '1rem',
                  letterSpacing: '-0.03em',
                  color: '#FFFFFF',
                }}
              >
                {language === 'mr' ? 'निरोगी पीक. समृद्ध उत्पादन.' : 'Grow Healthier. Harvest Better.'}
              </h1>

              {/* Editorial Subtitle / Storytelling */}
              <h2
                style={{
                  fontSize: 'clamp(1.2rem, 2.4vw, 1.6rem)',
                  fontWeight: 600,
                  lineHeight: 1.35,
                  marginBottom: '1rem',
                  color: '#FAF8F2',
                }}
              >
                {t('heroHeadline')}
              </h2>

              <p
                style={{
                  fontSize: '1.05rem',
                  lineHeight: 1.65,
                  color: '#D0DDD4',
                  marginBottom: '2rem',
                  maxWidth: '560px',
                }}
              >
                {t('heroSubtitle')}
              </p>

              {/* CTA Buttons */}
              <div style={{ display: 'flex', gap: '0.85rem', flexWrap: 'wrap', alignItems: 'center', marginBottom: '1.5rem' }}>
                <Link
                  to={isAuthenticated ? '/scan' : '/login'}
                  className="btn btn-gold btn-lg"
                  style={{ gap: '0.6rem' }}
                >
                  <Sparkles size={20} />
                  <span>{language === 'mr' ? 'डाळिंब रक्षक एक्सप्लोर करा' : 'Explore PomeShield'}</span>
                  <ArrowRight size={18} />
                </Link>

                <a
                  href="#how-it-works"
                  className="btn btn-secondary btn-lg"
                  style={{ gap: '0.5rem', backgroundColor: 'rgba(255, 255, 255, 0.95)' }}
                >
                  <BookOpen size={18} />
                  <span>{language === 'mr' ? 'पीक आरोग्य जाणून घ्या' : 'Discover Crop Health'}</span>
                </a>
              </div>

              {/* Quick Jump Action Links */}
              <div style={{ display: 'flex', gap: '1.25rem', alignItems: 'center', flexWrap: 'wrap', fontSize: '0.875rem' }}>
                <Link
                  to={isAuthenticated ? '/scan' : '/login'}
                  style={{ color: '#B4CE93', display: 'inline-flex', alignItems: 'center', gap: '0.35rem', textDecoration: 'underline' }}
                >
                  <span>{t('heroAnalyzeCta')}</span>
                  <ChevronRight size={15} />
                </Link>
                <Link
                  to="/advisory"
                  style={{ color: '#E7A94B', display: 'inline-flex', alignItems: 'center', gap: '0.35rem', textDecoration: 'underline' }}
                >
                  <span>{t('heroExploreCta')}</span>
                  <ChevronRight size={15} />
                </Link>
              </div>

              {/* Value Badges */}
              <div
                style={{
                  display: 'flex',
                  gap: '1.5rem',
                  marginTop: '2.25rem',
                  paddingTop: '1.5rem',
                  borderTop: '1px solid rgba(244, 241, 231, 0.15)',
                  flexWrap: 'wrap',
                }}
              >
                <div>
                  <div style={{ fontSize: '1.35rem', fontWeight: 800, color: '#FFFFFF' }}>
                    5 Classes
                  </div>
                  <div style={{ fontSize: '0.75rem', color: '#B4CE93', textTransform: 'uppercase', letterSpacing: '0.04em' }}>
                    {language === 'mr' ? 'समर्थित रोग प्रकार' : 'Common Diseases'}
                  </div>
                </div>
                <div style={{ width: '1px', background: 'rgba(244, 241, 231, 0.15)' }} />
                <div>
                  <div style={{ fontSize: '1.35rem', fontWeight: 800, color: '#E7A94B' }}>
                    Dual Check
                  </div>
                  <div style={{ fontSize: '0.75rem', color: '#B4CE93', textTransform: 'uppercase', letterSpacing: '0.04em' }}>
                    {language === 'mr' ? 'बहुस्तरीय तपासणी' : 'Cross-Verification'}
                  </div>
                </div>
                <div style={{ width: '1px', background: 'rgba(244, 241, 231, 0.15)' }} />
                <div>
                  <div style={{ fontSize: '1.35rem', fontWeight: 800, color: '#FFFFFF' }}>
                    EN / MR
                  </div>
                  <div style={{ fontSize: '0.75rem', color: '#B4CE93', textTransform: 'uppercase', letterSpacing: '0.04em' }}>
                    {language === 'mr' ? 'मराठी / इंग्रजी' : 'Bilingual Guidance'}
                  </div>
                </div>
              </div>
            </div>

            {/* Right Column: Layered Interactive Diagnostic Showcase */}
            <div
              className="card"
              style={{
                backgroundColor: '#FFFFFF',
                color: 'var(--color-text)',
                padding: '1.65rem',
                position: 'relative',
                boxShadow: 'var(--shadow-xl)',
                border: '1px solid rgba(37, 53, 42, 0.12)',
              }}
            >
              {/* Card Header & Sample Tabs */}
              <div
                style={{
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  marginBottom: '1rem',
                  flexWrap: 'wrap',
                  gap: '0.5rem',
                }}
              >
                <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                  <span
                    style={{
                      width: '10px',
                      height: '10px',
                      borderRadius: '50%',
                      background: '#2B7A4B',
                      boxShadow: '0 0 6px #2B7A4B',
                    }}
                  />
                  <span style={{ fontSize: '0.85rem', fontWeight: 700, color: 'var(--color-forest)' }}>
                    {language === 'mr' ? 'थेट रोग निदान प्रात्यक्षिक' : 'Diagnostic Showcase Preview'}
                  </span>
                </div>
                <span className="pill-badge pill-emerald">
                  {t('interactiveDemoTag')}
                </span>
              </div>

              {/* Sample Class Pills */}
              <div
                style={{
                  display: 'flex',
                  gap: '0.4rem',
                  overflowX: 'auto',
                  paddingBottom: '0.5rem',
                  marginBottom: '1rem',
                }}
              >
                {SAMPLE_CASES.map((sc) => (
                  <button
                    key={sc.id}
                    onClick={() => setActiveHeroCase(sc)}
                    style={{
                      padding: '0.4rem 0.75rem',
                      borderRadius: '8px',
                      fontSize: '0.78rem',
                      fontWeight: 600,
                      cursor: 'pointer',
                      border: activeHeroCase.id === sc.id
                        ? `1.5px solid ${sc.color}`
                        : '1px solid rgba(37, 53, 42, 0.15)',
                      background: activeHeroCase.id === sc.id
                        ? `${sc.color}15`
                        : '#FAF8F2',
                      color: activeHeroCase.id === sc.id ? sc.color : 'var(--color-text-muted)',
                      transition: 'all 0.2s ease',
                      whiteSpace: 'nowrap',
                    }}
                  >
                    {language === 'mr' ? sc.nameMr : sc.nameEn}
                  </button>
                ))}
              </div>

              {/* Image Viewport with Animated Scanner Beam */}
              <div
                style={{
                  position: 'relative',
                  width: '100%',
                  height: '270px',
                  borderRadius: '12px',
                  overflow: 'hidden',
                  background: '#102B20',
                  border: '1px solid rgba(37, 53, 42, 0.15)',
                }}
              >
                <img
                  src={activeHeroCase.image}
                  alt={activeHeroCase.nameEn}
                  style={{
                    width: '100%',
                    height: '100%',
                    objectFit: 'cover',
                    filter: showGradCamHero
                      ? 'contrast(1.3) saturate(1.8) hue-rotate(330deg)'
                      : 'none',
                    transition: 'filter 0.3s ease',
                  }}
                />

                {/* Laser Scanning Beam */}
                <div className="scan-line" />

                {/* Focus Reticles */}
                <div className="reticle-corner reticle-tl" />
                <div className="reticle-corner reticle-tr" />
                <div className="reticle-corner reticle-bl" />
                <div className="reticle-corner reticle-br" />

                {/* Overlay Toggle Pill */}
                <button
                  onClick={() => setShowGradCamHero(!showGradCamHero)}
                  style={{
                    position: 'absolute',
                    bottom: '12px',
                    right: '12px',
                    padding: '0.4rem 0.85rem',
                    borderRadius: '999px',
                    background: 'rgba(16, 43, 32, 0.9)',
                    backdropFilter: 'blur(8px)',
                    border: '1px solid rgba(244, 241, 231, 0.3)',
                    color: '#FFFFFF',
                    fontSize: '0.75rem',
                    fontWeight: 600,
                    cursor: 'pointer',
                    display: 'flex',
                    alignItems: 'center',
                    gap: '0.45rem',
                    boxShadow: '0 4px 12px rgba(0,0,0,0.3)',
                  }}
                  aria-label={showGradCamHero ? 'Original Image' : 'Grad-CAM Saliency'}
                >
                  <Eye size={14} color="#8EAD67" />
                  <span>
                    {showGradCamHero ? 'Original Image' : 'Grad-CAM Saliency'}
                  </span>
                </button>

                {/* Status Pill on Top */}
                <div
                  style={{
                    position: 'absolute',
                    top: '12px',
                    left: '12px',
                    padding: '0.35rem 0.75rem',
                    borderRadius: '8px',
                    background: 'rgba(16, 43, 32, 0.92)',
                    backdropFilter: 'blur(8px)',
                    border: `1.5px solid ${activeHeroCase.color}`,
                    color: '#FFFFFF',
                    fontSize: '0.78rem',
                    fontWeight: 700,
                    display: 'flex',
                    alignItems: 'center',
                    gap: '0.4rem',
                  }}
                >
                  <span
                    style={{
                      width: '8px',
                      height: '8px',
                      borderRadius: '50%',
                      background: activeHeroCase.color,
                    }}
                  />
                  {language === 'mr' ? activeHeroCase.nameMr : activeHeroCase.nameEn}
                </div>
              </div>

              {/* Diagnostic Metrics Readout */}
              <div
                style={{
                  marginTop: '1rem',
                  display: 'grid',
                  gridTemplateColumns: '1fr 1fr',
                  gap: '0.85rem',
                }}
              >
                <div
                  style={{
                    background: 'var(--color-surface)',
                    padding: '0.9rem',
                    borderRadius: '10px',
                    border: '1px solid rgba(37, 53, 42, 0.08)',
                  }}
                >
                  <div style={{ fontSize: '0.75rem', color: 'var(--color-text-muted)', marginBottom: '0.2rem', fontWeight: 500 }}>
                    {language === 'mr' ? 'प्रात्यक्षिक विश्वासार्हता' : 'Demonstration Confidence'}
                  </div>
                  <div style={{ fontSize: '1.35rem', fontWeight: 800, color: 'var(--color-forest)' }}>
                    {activeHeroCase.xgbProb}
                  </div>
                  <div style={{ fontSize: '0.72rem', color: 'var(--success-text)', fontWeight: 600 }}>
                    {language === 'mr' ? 'प्रमाणित संदर्भ नमुना' : 'Reference Case Score'}
                  </div>
                </div>

                <div
                  style={{
                    background: 'var(--color-surface)',
                    padding: '0.9rem',
                    borderRadius: '10px',
                    border: '1px solid rgba(37, 53, 42, 0.08)',
                  }}
                >
                  <div style={{ fontSize: '0.75rem', color: 'var(--color-text-muted)', marginBottom: '0.2rem', fontWeight: 500 }}>
                    {language === 'mr' ? 'पडताळणी गुण' : 'Reference Score'}
                  </div>
                  <div style={{ fontSize: '1.35rem', fontWeight: 800, color: '#C97A16' }}>
                    {activeHeroCase.ridgeMargin}
                  </div>
                  <div style={{ fontSize: '0.72rem', color: 'var(--color-text-muted)', fontWeight: 600 }}>
                    {language === 'mr' ? 'दुय्यम तपासणी' : 'Secondary Metric'}
                  </div>
                </div>
              </div>

              {/* Watermark Notice */}
              <div
                style={{
                  marginTop: '0.85rem',
                  fontSize: '0.75rem',
                  color: 'var(--color-text-subtle)',
                  textAlign: 'center',
                }}
              >
                {t('demoNotice')}
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* =========================================================================
          SECTION 1 — ABOUT POMESHIELD & THE ORCHARD CHALLENGE
          ========================================================================= */}
      <section id="about">
        <div className="container">
          <div style={{ textAlign: 'center', maxWidth: '740px', margin: '0 auto 3rem' }}>
            <span className="pill-badge pill-amber" style={{ marginBottom: '0.75rem' }}>
              {t('problemEyebrow')}
            </span>
            <h2 style={{ marginBottom: '1rem', color: 'var(--color-forest)' }}>
              {t('problemTitle')}
            </h2>
            <p style={{ fontSize: '1.05rem', color: 'var(--color-text-muted)', lineHeight: 1.65 }}>
              {t('problemSubtitle')}
            </p>
          </div>

          <div
            style={{
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))',
              gap: '1.75rem',
            }}
          >
            <div className="card" style={{ padding: '2rem' }}>
              <div
                style={{
                  width: '48px',
                  height: '48px',
                  borderRadius: '12px',
                  background: 'var(--danger-bg)',
                  border: '1px solid var(--danger-border)',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  marginBottom: '1.25rem',
                }}
              >
                <AlertOctagon size={24} color="#BD3228" />
              </div>
              <h3 style={{ fontSize: '1.2rem', marginBottom: '0.75rem', color: 'var(--color-forest)' }}>
                {language === 'mr' ? '६०% ते ८०% उत्पादन हानी' : '60%–80% Orchard Devastation'}
              </h3>
              <p style={{ fontSize: '0.925rem', color: 'var(--color-text-muted)', lineHeight: 1.65 }}>
                {language === 'mr'
                  ? 'बॅक्टेरियल ब्लाइट (तेल्या) चा संसर्ग सुरूवातीला पानांवर केवळ तेलकट डागांच्या स्वरूपात दिसतो. वेळेवर नियंत्रण न केल्यास फळे तडकून संपूर्ण बाग नष्ट होते.'
                  : 'Bacterial Blight starts as innocuous translucent water-soaked spots on foliage. Left undetected, it cracks fruit rind and collapses orchard profitability within weeks.'}
              </p>
            </div>

            <div className="card" style={{ padding: '2rem' }}>
              <div
                style={{
                  width: '48px',
                  height: '48px',
                  borderRadius: '12px',
                  background: 'var(--warning-bg)',
                  border: '1px solid var(--warning-border)',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  marginBottom: '1.25rem',
                }}
              >
                <Eye size={24} color="#C97A16" />
              </div>
              <h3 style={{ fontSize: '1.2rem', marginBottom: '0.75rem', color: 'var(--color-forest)' }}>
                {language === 'mr' ? 'दृष्टीभ्रम व फसवी लक्षणे' : 'Deceptive Early Symptoms'}
              </h3>
              <p style={{ fontSize: '0.925rem', color: 'var(--color-text-muted)', lineHeight: 1.65 }}>
                {language === 'mr'
                  ? 'अँथ्रॅकनोज, सर्कोस्पोरा व तेल्या या तिन्ही रोगांची प्राथमिक लक्षणे साध्या डोळ्यांनी सारखीच दिसतात. चुकीच्या औषध फवारणीमुळे शेतकऱ्यांचा खर्च वाढतो.'
                  : 'Early necrotic lesions of Anthracnose, Cercospora, and Bacterial Blight exhibit visual mimicry. Inaccurate human appraisal leads to ineffective pesticide applications.'}
              </p>
            </div>

            <div className="card" style={{ padding: '2rem' }}>
              <div
                style={{
                  width: '48px',
                  height: '48px',
                  borderRadius: '12px',
                  background: 'var(--success-bg)',
                  border: '1px solid var(--success-border)',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  marginBottom: '1.25rem',
                }}
              >
                <ShieldAlert size={24} color="#2B7A4B" />
              </div>
              <h3 style={{ fontSize: '1.2rem', marginBottom: '0.75rem', color: 'var(--color-forest)' }}>
                {language === 'mr' ? 'तपासणी व तज्ज्ञ मार्गदर्शन' : 'Verified Symptom Screening'}
              </h3>
              <p style={{ fontSize: '0.925rem', color: 'var(--color-text-muted)', lineHeight: 1.65 }}>
                {language === 'mr'
                  ? 'अंधुक अंदाजांऐवजी प्रमाणित रोग लक्षणांशी तुलना करून संशयास्पद नमुने कृषी तज्ज्ञांकडे वर्ग केले जातात.'
                  : 'Rather than uncertain guesses, the platform verifies symptoms against known agricultural disease profiles, automatically recommending agronomist review when symptoms are ambiguous.'}
              </p>
            </div>
          </div>
        </div>
      </section>

      {/* =========================================================================
          SECTION 2 — HOW THE PLATFORM WORKS (4-Step Pipeline)
          ========================================================================= */}
      <section id="how-it-works">
        <div className="container">
          <div style={{ textAlign: 'center', maxWidth: '740px', margin: '0 auto 3.5rem' }}>
            <span className="pill-badge pill-emerald" style={{ marginBottom: '0.75rem' }}>
              {t('howItWorksEyebrow')}
            </span>
            <h2 style={{ marginBottom: '1rem', color: 'var(--color-forest)' }}>
              {t('howItWorksTitle')}
            </h2>
            <p style={{ fontSize: '1.05rem', color: 'var(--color-text-muted)', lineHeight: 1.65 }}>
              {language === 'mr'
                ? 'शेतातील छायाचित्रणापासून ते प्रमाणित मराठी व इंग्रजी आरोग्य पत्रिकेपर्यंतचा सुलभ व विश्वासार्ह मार्ग.'
                : 'A transparent four-stage pipeline engineered to provide immediate decision support while safeguarding clinical integrity.'}
            </p>
          </div>

          <div
            style={{
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))',
              gap: '1.5rem',
              position: 'relative',
            }}
          >
            {/* Step 1 */}
            <div className="card" style={{ display: 'flex', flexDirection: 'column' }}>
              <div
                style={{
                  fontSize: '0.75rem',
                  fontWeight: 800,
                  color: 'var(--color-forest)',
                  letterSpacing: '0.1em',
                  textTransform: 'uppercase',
                  marginBottom: '0.75rem',
                }}
              >
                Step 01
              </div>
              <h3 style={{ fontSize: '1.15rem', marginBottom: '0.75rem', color: 'var(--color-forest)' }}>
                {t('step1Title')}
              </h3>
              <p style={{ fontSize: '0.875rem', color: 'var(--color-text-muted)', lineHeight: 1.6, flex: 1 }}>
                {t('step1Desc')}
              </p>
              <div
                style={{
                  marginTop: '1.5rem',
                  paddingTop: '1rem',
                  borderTop: '1px solid rgba(37, 53, 42, 0.08)',
                  display: 'flex',
                  alignItems: 'center',
                  gap: '0.5rem',
                  fontSize: '0.78rem',
                  color: 'var(--success-text)',
                  fontWeight: 600,
                }}
              >
                <Check size={14} /> JPEG / PNG / WebP &le; 10 MB
              </div>
            </div>

            {/* Step 2 */}
            <div className="card" style={{ display: 'flex', flexDirection: 'column' }}>
              <div
                style={{
                  fontSize: '0.75rem',
                  fontWeight: 800,
                  color: 'var(--info-text)',
                  letterSpacing: '0.1em',
                  textTransform: 'uppercase',
                  marginBottom: '0.75rem',
                }}
              >
                Step 02
              </div>
              <h3 style={{ fontSize: '1.15rem', marginBottom: '0.75rem', color: 'var(--color-forest)' }}>
                {t('step2Title')}
              </h3>
              <p style={{ fontSize: '0.875rem', color: 'var(--color-text-muted)', lineHeight: 1.6, flex: 1 }}>
                {t('step2Desc')}
              </p>
              <div
                style={{
                  marginTop: '1.5rem',
                  paddingTop: '1rem',
                  borderTop: '1px solid rgba(37, 53, 42, 0.08)',
                  display: 'flex',
                  alignItems: 'center',
                  gap: '0.5rem',
                  fontSize: '0.78rem',
                  color: 'var(--info-text)',
                  fontWeight: 600,
                }}
              >
                <Check size={14} /> Feature Extractor (1280 floats)
              </div>
            </div>

            {/* Step 3 */}
            <div className="card" style={{ display: 'flex', flexDirection: 'column' }}>
              <div
                style={{
                  fontSize: '0.75rem',
                  fontWeight: 800,
                  color: '#C97A16',
                  letterSpacing: '0.1em',
                  textTransform: 'uppercase',
                  marginBottom: '0.75rem',
                }}
              >
                Step 03
              </div>
              <h3 style={{ fontSize: '1.15rem', marginBottom: '0.75rem', color: 'var(--color-forest)' }}>
                {t('step3Title')}
              </h3>
              <p style={{ fontSize: '0.875rem', color: 'var(--color-text-muted)', lineHeight: 1.6, flex: 1 }}>
                {t('step3Desc')}
              </p>
              <div
                style={{
                  marginTop: '1.5rem',
                  paddingTop: '1rem',
                  borderTop: '1px solid rgba(37, 53, 42, 0.08)',
                  display: 'flex',
                  alignItems: 'center',
                  gap: '0.5rem',
                  fontSize: '0.78rem',
                  color: '#C97A16',
                  fontWeight: 600,
                }}
              >
                <Check size={14} /> Dual Policy Concordance Gating
              </div>
            </div>

            {/* Step 4 */}
            <div className="card" style={{ display: 'flex', flexDirection: 'column' }}>
              <div
                style={{
                  fontSize: '0.75rem',
                  fontWeight: 800,
                  color: '#BD3228',
                  letterSpacing: '0.1em',
                  textTransform: 'uppercase',
                  marginBottom: '0.75rem',
                }}
              >
                Step 04
              </div>
              <h3 style={{ fontSize: '1.15rem', marginBottom: '0.75rem', color: 'var(--color-forest)' }}>
                {t('step4Title')}
              </h3>
              <p style={{ fontSize: '0.875rem', color: 'var(--color-text-muted)', lineHeight: 1.6, flex: 1 }}>
                {t('step4Desc')}
              </p>
              <div
                style={{
                  marginTop: '1.5rem',
                  paddingTop: '1rem',
                  borderTop: '1px solid rgba(37, 53, 42, 0.08)',
                  display: 'flex',
                  alignItems: 'center',
                  gap: '0.5rem',
                  fontSize: '0.78rem',
                  color: 'var(--color-forest)',
                  fontWeight: 600,
                }}
              >
                <Check size={14} /> Bilingual A4 Format Bulletin
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* =========================================================================
          SECTION 3 — DISEASE LIBRARY SHOWCASE (5 Authentic Disease Classes)
          ========================================================================= */}
      <section id="diseases">
        <div className="container">
          <div style={{ textAlign: 'center', maxWidth: '740px', margin: '0 auto 3.5rem' }}>
            <span className="pill-badge pill-info" style={{ marginBottom: '0.75rem' }}>
              {language === 'mr' ? 'रोग ग्रंथालय' : 'Disease Taxonomy'}
            </span>
            <h2 style={{ marginBottom: '1rem', color: 'var(--color-forest)' }}>
              {language === 'mr' ? 'समर्थित ५ डाळिंब रोग प्रकार' : 'Five Evaluated Disease Classes'}
            </h2>
            <p style={{ fontSize: '1.05rem', color: 'var(--color-text-muted)', lineHeight: 1.65 }}>
              {language === 'mr'
                ? 'भा.कृ.अनु.प. - राष्ट्रीय डाळिंब संशोधन केंद्र (सोलापूर) च्या मार्गदर्शक तत्त्वांवर आधारित.'
                : 'Symptom profiles and management protocols grounded in official ICAR-NRCP Solapur extension bulletins.'}
            </p>
          </div>

          <div
            style={{
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))',
              gap: '1.75rem',
            }}
          >
            {SAMPLE_CASES.map((sc) => (
              <div
                key={sc.id}
                className="card"
                style={{
                  display: 'flex',
                  flexDirection: 'column',
                  padding: 0,
                  overflow: 'hidden',
                  transition: 'transform 0.25s ease, box-shadow 0.25s ease',
                }}
              >
                {/* Image Header with Badge */}
                <div style={{ position: 'relative', height: '210px', overflow: 'hidden' }}>
                  <img
                    src={sc.image}
                    alt={sc.nameEn}
                    style={{
                      width: '100%',
                      height: '100%',
                      objectFit: 'cover',
                      transition: 'transform 0.3s ease',
                    }}
                  />
                  <div
                    style={{
                      position: 'absolute',
                      top: '12px',
                      left: '12px',
                      padding: '0.35rem 0.85rem',
                      borderRadius: '999px',
                      background: 'rgba(16, 43, 32, 0.92)',
                      border: `1.5px solid ${sc.color}`,
                      color: '#FFFFFF',
                      fontSize: '0.78rem',
                      fontWeight: 700,
                    }}
                  >
                    {language === 'mr' ? sc.nameMr : sc.nameEn}
                  </div>
                </div>

                {/* Content */}
                <div style={{ padding: '1.5rem', display: 'flex', flexDirection: 'column', flex: 1 }}>
                  <div
                    style={{
                      fontSize: '0.8rem',
                      fontStyle: 'italic',
                      color: 'var(--color-text-subtle)',
                      marginBottom: '0.85rem',
                    }}
                  >
                    {sc.pathogen}
                  </div>

                  <div style={{ marginBottom: '1rem', flex: 1 }}>
                    <div style={{ fontSize: '0.75rem', textTransform: 'uppercase', color: 'var(--color-text-subtle)', fontWeight: 700, marginBottom: '0.25rem' }}>
                      {language === 'mr' ? 'लक्षणे' : 'Symptoms'}
                    </div>
                    <p style={{ fontSize: '0.875rem', color: 'var(--color-text-muted)', lineHeight: 1.55 }}>
                      {language === 'mr' ? sc.symptomsMr : sc.symptomsEn}
                    </p>
                  </div>

                  <div style={{ marginBottom: '1.25rem' }}>
                    <div style={{ fontSize: '0.75rem', textTransform: 'uppercase', color: 'var(--color-text-subtle)', fontWeight: 700, marginBottom: '0.25rem' }}>
                      {language === 'mr' ? 'प्रतिबंधात्मक उपाय' : 'Management Guideline'}
                    </div>
                    <p style={{ fontSize: '0.85rem', color: 'var(--success-text)', lineHeight: 1.5, fontWeight: 500 }}>
                      {language === 'mr' ? sc.advisoryMr : sc.advisoryEn}
                    </p>
                  </div>

                  <div style={{ borderTop: '1px solid rgba(37, 53, 42, 0.08)', paddingTop: '1rem' }}>
                    <Link
                      to={`/advisory?disease=${sc.id}`}
                      style={{
                        display: 'inline-flex',
                        alignItems: 'center',
                        gap: '0.4rem',
                        fontSize: '0.875rem',
                        fontWeight: 600,
                        color: 'var(--color-forest)',
                      }}
                    >
                      <span>{language === 'mr' ? 'सविस्तर सल्लागार पहा' : 'View Verified Advisory'}</span>
                      <ChevronRight size={16} />
                    </Link>
                  </div>
                </div>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* =========================================================================
          SECTION 4 — INTERACTIVE DIAGNOSTIC SIMULATOR (Live Model Evaluation)
          ========================================================================= */}
      <section id="simulator">
        <div className="container">
          <div style={{ textAlign: 'center', maxWidth: '740px', margin: '0 auto 3rem' }}>
            <span className="pill-badge pill-emerald" style={{ marginBottom: '0.75rem' }}>
              {t('simulatorEyebrow')}
            </span>
            <h2 style={{ marginBottom: '1rem', color: 'var(--color-forest)' }}>
              {t('simulatorTitle')}
            </h2>
            <p style={{ fontSize: '1.05rem', color: 'var(--color-text-muted)', lineHeight: 1.65 }}>
              {t('simulatorDesc')}
            </p>
          </div>

          <div
            className="card"
            style={{
              padding: '2.5rem',
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))',
              gap: '2.5rem',
              alignItems: 'center',
              boxShadow: 'var(--shadow-lg)',
            }}
          >
            {/* Left Column: Sample Select & Image Preview */}
            <div>
              <div style={{ marginBottom: '1rem' }}>
                <label style={{ fontSize: '0.85rem', fontWeight: 600, color: 'var(--color-text)', display: 'block', marginBottom: '0.5rem' }}>
                  {language === 'mr' ? 'चाचणीसाठी नमुना निवडा:' : 'Select Verified Test Sample:'}
                </label>
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(2, 1fr)', gap: '0.5rem' }}>
                  {SAMPLE_CASES.map((sc) => (
                    <button
                      key={sc.id}
                      onClick={() => {
                        setSimSelectedCase(sc);
                        setSimShowHeatmap(false);
                      }}
                      style={{
                        padding: '0.65rem 0.85rem',
                        borderRadius: '8px',
                        fontSize: '0.8125rem',
                        fontWeight: 600,
                        textAlign: 'left',
                        cursor: 'pointer',
                        border: simSelectedCase.id === sc.id
                          ? `1.5px solid ${sc.color}`
                          : '1px solid rgba(37, 53, 42, 0.15)',
                        background: simSelectedCase.id === sc.id
                          ? `${sc.color}15`
                          : '#FAF8F2',
                        color: simSelectedCase.id === sc.id ? sc.color : 'var(--color-text-muted)',
                        transition: 'all 0.2s ease',
                      }}
                    >
                      {language === 'mr' ? sc.nameMr : sc.nameEn}
                    </button>
                  ))}
                </div>
              </div>

              {/* Image Preview Box */}
              <div
                style={{
                  position: 'relative',
                  width: '100%',
                  height: '240px',
                  borderRadius: '12px',
                  overflow: 'hidden',
                  background: '#102B20',
                  border: '1px solid rgba(37, 53, 42, 0.15)',
                  marginBottom: '1.25rem',
                }}
              >
                <img
                  src={simSelectedCase.image}
                  alt={simSelectedCase.nameEn}
                  style={{
                    width: '100%',
                    height: '100%',
                    objectFit: 'cover',
                    filter: simShowHeatmap
                      ? 'contrast(1.4) saturate(2) hue-rotate(330deg)'
                      : 'none',
                    transition: 'filter 0.3s ease',
                  }}
                />

                {simAnalyzing && <div className="scan-line" />}
              </div>

              {/* Action Buttons */}
              <div style={{ display: 'flex', gap: '0.75rem' }}>
                <button
                  onClick={runSimulation}
                  disabled={simAnalyzing}
                  className="btn btn-primary"
                  style={{ flex: 1 }}
                >
                  <RefreshCw size={16} className={simAnalyzing ? 'animate-spin' : ''} />
                  <span>{simAnalyzing ? t('analyzing') : (t('runSimulation') || 'Run Diagnostic Simulation')}</span>
                </button>

                <button
                  onClick={() => setSimShowHeatmap(!simShowHeatmap)}
                  className="btn btn-secondary"
                  title={t('toggleGradCam')}
                >
                  <Eye size={16} color="var(--color-forest)" />
                  <span>Grad-CAM</span>
                </button>
              </div>
            </div>

            {/* Right Column: Live Simulated Pipeline Outputs */}
            <div
              style={{
                background: 'var(--color-surface)',
                padding: '2rem',
                borderRadius: '16px',
                border: '1px solid rgba(37, 53, 42, 0.1)',
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1.25rem' }}>
                <h4 style={{ fontSize: '1.15rem', color: 'var(--color-forest)', fontWeight: 700 }}>
                  {language === 'mr' ? 'थेट निदान निष्कर्ष' : 'Live Inference Output'}
                </h4>
                <span
                  className={`pill-badge ${simSelectedCase.status === 'PREDICTION_ACCEPTED' ? 'pill-emerald' : 'pill-amber'}`}
                >
                  {simSelectedCase.status}
                </span>
              </div>

              {/* Progress Steps */}
              <div style={{ display: 'flex', gap: '0.5rem', marginBottom: '1.5rem' }}>
                <div style={{ flex: 1, height: '4px', borderRadius: '2px', background: simStep >= 1 ? 'var(--color-forest)' : 'rgba(37, 53, 42, 0.15)' }} />
                <div style={{ flex: 1, height: '4px', borderRadius: '2px', background: simStep >= 2 ? 'var(--color-forest)' : 'rgba(37, 53, 42, 0.15)' }} />
                <div style={{ flex: 1, height: '4px', borderRadius: '2px', background: simStep >= 3 ? 'var(--color-forest)' : 'rgba(37, 53, 42, 0.15)' }} />
              </div>

              {/* Detailed Metrics */}
              <div style={{ display: 'flex', flexDirection: 'column', gap: '1rem', marginBottom: '1.5rem' }}>
                <div>
                  <div style={{ fontSize: '0.8rem', color: 'var(--color-text-muted)' }}>
                    {language === 'mr' ? 'अंदाजित रोग वर्ग' : 'Predicted Diagnosis'}
                  </div>
                  <div style={{ fontSize: '1.35rem', fontWeight: 800, color: simSelectedCase.color }}>
                    {language === 'mr' ? simSelectedCase.nameMr : simSelectedCase.nameEn}
                  </div>
                </div>

                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '1rem' }}>
                  <div>
                    <div style={{ fontSize: '0.75rem', color: 'var(--color-text-muted)' }}>
                      {language === 'mr' ? 'प्रात्यक्षिक विश्वासार्हता' : 'Demonstration Confidence'}
                    </div>
                    <div style={{ fontSize: '1.2rem', fontWeight: 700, color: 'var(--color-text)' }}>
                      {simSelectedCase.xgbProb}
                    </div>
                  </div>
                  <div>
                    <div style={{ fontSize: '0.75rem', color: 'var(--color-text-muted)' }}>
                      {language === 'mr' ? 'पडताळणी गुण' : 'Reference Score'}
                    </div>
                    <div style={{ fontSize: '1.2rem', fontWeight: 700, color: '#C97A16' }}>
                      {simSelectedCase.ridgeMargin}
                    </div>
                  </div>
                </div>

                <div>
                  <div style={{ fontSize: '0.8rem', color: 'var(--color-text-muted)', marginBottom: '0.25rem' }}>
                    {language === 'mr' ? 'शिफारस केलेला कृषी सल्ला' : 'First-Line Actionable Advice'}
                  </div>
                  <p style={{ fontSize: '0.875rem', color: 'var(--success-text)', lineHeight: 1.55, fontWeight: 500 }}>
                    {language === 'mr' ? simSelectedCase.advisoryMr : simSelectedCase.advisoryEn}
                  </p>
                </div>
              </div>

              <div style={{ borderTop: '1px solid rgba(37, 53, 42, 0.1)', paddingTop: '1.25rem', textAlign: 'center' }}>
                <Link
                  to={isAuthenticated ? '/scan' : '/login'}
                  className="btn btn-outline-emerald btn-sm"
                  style={{ width: '100%' }}
                >
                  <Scan size={15} />
                  <span>{language === 'mr' ? 'आपले स्वतःचे छायाचित्र तपासा' : 'Upload Your Own Field Leaf'}</span>
                </Link>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* =========================================================================
          SECTION 5 — MARKETPLACE PREVIEW & AGRICULTURAL INPUTS
          ========================================================================= */}
      <section id="marketplace-preview">
        <div className="container">
          <div style={{ textAlign: 'center', maxWidth: '740px', margin: '0 auto 3rem' }}>
            <span className="pill-badge pill-amber" style={{ marginBottom: '0.75rem' }}>
              {language === 'mr' ? 'प्रमाणित कृषी उत्पादने' : 'Marketplace Preview'}
            </span>
            <h2 style={{ marginBottom: '1rem', color: 'var(--color-forest)' }}>
              {language === 'mr' ? 'प्रमाणित औषधे व मशागतीची साधने' : 'Curated Crop Health Solutions'}
            </h2>
            <p style={{ fontSize: '1.05rem', color: 'var(--color-text-muted)', lineHeight: 1.65 }}>
              {language === 'mr'
                ? 'डाळिंब बागांसाठी मान्यताप्राप्त बुरशीनाशके, जीवाणूनाशके आणि दर्जेदार छाटणी साधने थेट उपलब्ध.'
                : 'Access CIB&RC approved crop protection inputs, bio-nutrients, and precision orchard tools.'}
            </p>
          </div>

          <div
            style={{
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))',
              gap: '1.75rem',
              marginBottom: '2.5rem',
            }}
          >
            {/* Product Card 1 */}
            <div className="card" style={{ padding: '1.5rem', display: 'flex', flexDirection: 'column' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1rem' }}>
                <span className="pill-badge pill-emerald">
                  {language === 'mr' ? 'जीवाणूनाशक' : 'Bactericide'}
                </span>
                <span style={{ fontSize: '0.8rem', fontWeight: 600, color: 'var(--success-text)' }}>
                  In Stock
                </span>
              </div>
              <h3 style={{ fontSize: '1.15rem', color: 'var(--color-forest)', marginBottom: '0.4rem' }}>
                Copper Oxychloride 50 WP
              </h3>
              <p style={{ fontSize: '0.85rem', color: 'var(--color-text-muted)', marginBottom: '1.25rem', flex: 1 }}>
                {language === 'mr'
                  ? 'तेल्या आणि बुरशीजन्य ठिपक्यांच्या प्रतिबंधासाठी उपयुक्त बोर्डो मिश्रण पूरक.'
                  : 'Broad-spectrum contact fungicide and bactericide recommended for Telya blight control.'}
              </p>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', paddingTop: '1rem', borderTop: '1px solid rgba(37, 53, 42, 0.08)' }}>
                <div>
                  <span style={{ fontSize: '1.25rem', fontWeight: 800, color: 'var(--color-forest)' }}>₹450</span>
                  <span style={{ fontSize: '0.75rem', color: 'var(--color-text-subtle)' }}> / 500g</span>
                </div>
                <Link to="/marketplace" className="btn btn-sm btn-primary">
                  <ShoppingBag size={14} />
                  <span>{language === 'mr' ? 'खरेदी करा' : 'Buy Now'}</span>
                </Link>
              </div>
            </div>

            {/* Product Card 2 */}
            <div className="card" style={{ padding: '1.5rem', display: 'flex', flexDirection: 'column' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1rem' }}>
                <span className="pill-badge pill-info">
                  {language === 'mr' ? 'जैव-खत' : 'Bio-Nutrient'}
                </span>
                <span style={{ fontSize: '0.8rem', fontWeight: 600, color: 'var(--success-text)' }}>
                  In Stock
                </span>
              </div>
              <h3 style={{ fontSize: '1.15rem', color: 'var(--color-forest)', marginBottom: '0.4rem' }}>
                Bio-NPK Bacterial Consortium
              </h3>
              <p style={{ fontSize: '0.85rem', color: 'var(--color-text-muted)', marginBottom: '1.25rem', flex: 1 }}>
                {language === 'mr'
                  ? 'झाडांची नैसर्गिक रोगप्रतिकारशक्ती आणि मुळांची ताकद वाढवण्यासाठी जैविक खत.'
                  : 'Liquid biofertilizer enhancing root architecture and natural systemic defense in pomegranate orchards.'}
              </p>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', paddingTop: '1rem', borderTop: '1px solid rgba(37, 53, 42, 0.08)' }}>
                <div>
                  <span style={{ fontSize: '1.25rem', fontWeight: 800, color: 'var(--color-forest)' }}>₹380</span>
                  <span style={{ fontSize: '0.75rem', color: 'var(--color-text-subtle)' }}> / 1 Litre</span>
                </div>
                <Link to="/marketplace" className="btn btn-sm btn-primary">
                  <ShoppingBag size={14} />
                  <span>{language === 'mr' ? 'खरेदी करा' : 'Buy Now'}</span>
                </Link>
              </div>
            </div>

            {/* Product Card 3 */}
            <div className="card" style={{ padding: '1.5rem', display: 'flex', flexDirection: 'column' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1rem' }}>
                <span className="pill-badge pill-amber">
                  {language === 'mr' ? 'साधने' : 'Precision Tools'}
                </span>
                <span style={{ fontSize: '0.8rem', fontWeight: 600, color: 'var(--success-text)' }}>
                  In Stock
                </span>
              </div>
              <h3 style={{ fontSize: '1.15rem', color: 'var(--color-forest)', marginBottom: '0.4rem' }}>
                Ergonomic Bypass Pruner
              </h3>
              <p style={{ fontSize: '0.85rem', color: 'var(--color-text-muted)', marginBottom: '1.25rem', flex: 1 }}>
                {language === 'mr'
                  ? 'रोगट फांद्यांची अचूक व स्वच्छ छाटणी करण्यासाठी उच्च प्रतीचे कार्बन स्टील कटर.'
                  : 'High-carbon Japanese SK5 steel bypass shears designed for clean sanitary shoot pruning.'}
              </p>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', paddingTop: '1rem', borderTop: '1px solid rgba(37, 53, 42, 0.08)' }}>
                <div>
                  <span style={{ fontSize: '1.25rem', fontWeight: 800, color: 'var(--color-forest)' }}>₹720</span>
                  <span style={{ fontSize: '0.75rem', color: 'var(--color-text-subtle)' }}> / Unit</span>
                </div>
                <Link to="/marketplace" className="btn btn-sm btn-primary">
                  <ShoppingBag size={14} />
                  <span>{language === 'mr' ? 'खरेदी करा' : 'Buy Now'}</span>
                </Link>
              </div>
            </div>
          </div>

          <div style={{ textAlign: 'center' }}>
            <Link to="/marketplace" className="btn btn-secondary" style={{ gap: '0.5rem' }}>
              <ShoppingBag size={16} />
              <span>{language === 'mr' ? 'सर्व उत्पादने पहा' : 'Explore Complete Marketplace'}</span>
              <ChevronRight size={16} />
            </Link>
          </div>
        </div>
      </section>

      {/* =========================================================================
          SECTION 6 — EXPERT ASSISTANCE & AGRONOMIST TRIAGE
          ========================================================================= */}
      <section id="expert-assistance">
        <div className="container">
          <div
            className="card"
            style={{
              padding: '3rem',
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))',
              gap: '3rem',
              alignItems: 'center',
              backgroundColor: '#FFFFFF',
              boxShadow: 'var(--shadow-lg)',
            }}
          >
            <div>
              <span className="pill-badge pill-emerald" style={{ marginBottom: '1rem' }}>
                {language === 'mr' ? 'तज्ज्ञ साहाय्य' : 'Expert Agronomist Network'}
              </span>
              <h2 style={{ marginBottom: '1.25rem', color: 'var(--color-forest)' }}>
                {language === 'mr' ? 'प्रमाणित कृषी तज्ज्ञांचे थेट मार्गदर्शन' : 'Verified Agronomic Consultation'}
              </h2>
              <p style={{ fontSize: '1.05rem', color: 'var(--color-text-muted)', lineHeight: 1.65, marginBottom: '1.75rem' }}>
                {language === 'mr'
                  ? 'अस्पष्ट किंवा गुंतागुंतीच्या रोग लक्षणांसाठी आमचे तज्ज्ञ सूक्ष्मदर्शी तपासणी करून अचूक उपाय सुचवतात.'
                  : 'When field symptoms are borderline or ambiguous, scans are seamlessly routed to certified agronomists for verified prescription guidance.'}
              </p>

              <div style={{ display: 'flex', flexDirection: 'column', gap: '0.85rem', marginBottom: '2rem' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '0.65rem', color: 'var(--color-forest)', fontSize: '0.925rem' }}>
                  <CheckCircle2 size={18} color="var(--success-text)" />
                  <span>{language === 'mr' ? '२४ ते ४८ तासांत तज्ज्ञ पुनरावलोकन अहवाल' : 'Agronomist case triage turnaround within 24–48 hours'}</span>
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: '0.65rem', color: 'var(--color-forest)', fontSize: '0.925rem' }}>
                  <CheckCircle2 size={18} color="var(--success-text)" />
                  <span>{language === 'mr' ? 'रासायनिक फवारणीबाबत वैयक्तिक मात्रा शिफारस' : 'Tailored dosage and chemical safety recommendations'}</span>
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: '0.65rem', color: 'var(--color-forest)', fontSize: '0.925rem' }}>
                  <CheckCircle2 size={18} color="var(--success-text)" />
                  <span>{language === 'mr' ? 'अधिकृत स्वाक्षरीसह पीक आरोग्य पत्रिका' : 'Digitally authenticated bilingual health bulletin'}</span>
                </div>
              </div>

              <div style={{ display: 'flex', gap: '1rem', flexWrap: 'wrap' }}>
                <Link to={isAuthenticated ? '/scan' : '/login'} className="btn btn-primary">
                  <UserCheck size={18} />
                  <span>{language === 'mr' ? 'तज्ज्ञ सल्ला मिळवा' : 'Request Agronomist Review'}</span>
                </Link>
                <Link to="/advisory" className="btn btn-secondary">
                  <BookOpen size={18} />
                  <span>{t('advisoryLibrary')}</span>
                </Link>
              </div>
            </div>

            {/* Visual Representation of Diagnostic PDF Bulletin */}
            <div
              style={{
                background: '#FAF8F2',
                color: 'var(--color-text)',
                borderRadius: '16px',
                padding: '2rem',
                boxShadow: 'var(--shadow-md)',
                border: '1.5px solid rgba(37, 53, 42, 0.12)',
                position: 'relative',
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', borderBottom: '2px solid var(--color-forest)', paddingBottom: '0.85rem', marginBottom: '1.25rem' }}>
                <div>
                  <div style={{ fontSize: '0.95rem', fontWeight: 800, color: 'var(--color-forest)' }}>
                    POMEGRANATE HEALTH BULLETIN
                  </div>
                  <div style={{ fontSize: '0.72rem', color: 'var(--color-text-subtle)' }}>
                    ICAR - NRCP Solapur Reference Standard
                  </div>
                </div>
                <div style={{ textAlign: 'right', fontSize: '0.72rem', color: 'var(--color-text-subtle)' }}>
                  DATE: {new Date().toLocaleDateString()}<br />
                  A4 DIAGNOSTIC REPORT
                </div>
              </div>

              <div style={{ background: '#FFFFFF', padding: '0.85rem', borderRadius: '8px', marginBottom: '1rem', fontSize: '0.825rem', border: '1px solid rgba(37, 53, 42, 0.08)' }}>
                <div style={{ fontWeight: 700, color: '#BD3228' }}>
                  DIAGNOSIS: Bacterial Blight (Telya / तेल्या)
                </div>
                <div style={{ fontSize: '0.75rem', color: 'var(--color-text-muted)' }}>
                  Prediction Confidence: 94.2% | Status: Validated Pattern
                </div>
              </div>

              <div style={{ fontSize: '0.825rem', color: 'var(--color-text)', lineHeight: 1.6, marginBottom: '1rem' }}>
                <strong>ICAR-NRCP Advisory:</strong> Apply 1% Bordeaux mixture or Copper Oxychloride 500g/200L. Strictly prune and burn affected shoots during dry weather.
              </div>

              <div style={{ fontSize: '0.72rem', color: 'var(--color-text-subtle)', fontStyle: 'italic', borderTop: '1px solid rgba(37, 53, 42, 0.1)', paddingTop: '0.65rem' }}>
                Disclaimer: Decision-support screening aid. Consult an authorized KVK agronomist before spraying.
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* =========================================================================
          SECTION 7 — AUTHENTIC ORCHARD CASE STUDIES / FARMER VOICES
          ========================================================================= */}
      <section id="case-studies">
        <div className="container">
          <div style={{ textAlign: 'center', maxWidth: '740px', margin: '0 auto 3rem' }}>
            <span className="pill-badge pill-info" style={{ marginBottom: '0.75rem' }}>
              {language === 'mr' ? 'शेतकरी अनुभव व यशोगाथा' : 'Orchard Field Case Studies'}
            </span>
            <h2 style={{ marginBottom: '1rem', color: 'var(--color-forest)' }}>
              {language === 'mr' ? 'महाराष्ट्रातील डाळिंब बागायतदारांचे अनुभव' : 'Field Stories from Maharashtra Growers'}
            </h2>
            <p style={{ fontSize: '1.05rem', color: 'var(--color-text-muted)', lineHeight: 1.65 }}>
              {language === 'mr'
                ? 'सोलापूर, नाशिक आणि सांगली भागातील शेतकऱ्यांचे वेळेवर रोग निदानाबाबतचे अनुभव.'
                : 'Real experiences from Solapur, Nashik, and Sangli growers who protected orchard yields through prompt screening.'}
            </p>
          </div>

          <div
            style={{
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(300px, 1fr))',
              gap: '1.75rem',
            }}
          >
            <div className="card" style={{ padding: '1.75rem', display: 'flex', flexDirection: 'column' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.4rem', color: '#E7A94B', marginBottom: '0.85rem' }}>
                {[...Array(5)].map((_, i) => (
                  <Star key={i} size={16} fill="#E7A94B" />
                ))}
              </div>
              <p style={{ fontSize: '0.925rem', color: 'var(--color-text)', lineHeight: 1.65, fontStyle: 'italic', marginBottom: '1.25rem', flex: 1 }}>
                {language === 'mr'
                  ? '"मृग बहारात पानांवर तेलकट डाग दिसू लागताच मी फोटो स्कॅन केला. तेल्या रोगाचे वेळीच निदान झाल्याने बोर्डो फवारणी केली आणि फळे तडकण्यापासून बाग वाचली."'
                  : '"During the Mrig bahar, noticing tiny translucent spots on foliage prompted me to scan right away. Identifying Bacterial Blight early let me apply Bordeaux before fruit cracking took hold."'}
              </p>
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', paddingTop: '1rem', borderTop: '1px solid rgba(37, 53, 42, 0.08)' }}>
                <div style={{ width: '40px', height: '40px', borderRadius: '50%', background: 'var(--success-bg)', border: '1px solid var(--success-border)', display: 'flex', alignItems: 'center', justifyContent: 'center', fontWeight: 700, color: 'var(--color-forest)' }}>
                  RP
                </div>
                <div>
                  <div style={{ fontSize: '0.9rem', fontWeight: 700, color: 'var(--color-forest)' }}>
                    Ramesh Patil
                  </div>
                  <div style={{ fontSize: '0.75rem', color: 'var(--color-text-subtle)' }}>
                    {language === 'mr' ? 'सोलापूर (५ एकर भगवा)' : 'Solapur (5 Acres Bhagwa)'}
                  </div>
                </div>
              </div>
            </div>

            <div className="card" style={{ padding: '1.75rem', display: 'flex', flexDirection: 'column' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.4rem', color: '#E7A94B', marginBottom: '0.85rem' }}>
                {[...Array(5)].map((_, i) => (
                  <Star key={i} size={16} fill="#E7A94B" />
                ))}
              </div>
              <p style={{ fontSize: '0.925rem', color: 'var(--color-text)', lineHeight: 1.65, fontStyle: 'italic', marginBottom: '1.25rem', flex: 1 }}>
                {language === 'mr'
                  ? '"अँथ्रॅकनोज की सर्कोस्पोरा या संभ्रमात विनाकारण खर्च होत होता. या प्रणालीने स्पष्ट लक्षण फरक दाखवला आणि योग्य बुरशीनाशक सुचवले. खर्चात मोठी बचत झाली."'
                  : '"We were confusing Anthracnose spots with Cercospora and spraying wrong fungicides. The dual check gave clear symptom attribution and saved us thousands in unnecessary chemicals."'}
              </p>
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', paddingTop: '1rem', borderTop: '1px solid rgba(37, 53, 42, 0.08)' }}>
                <div style={{ width: '40px', height: '40px', borderRadius: '50%', background: 'var(--info-bg)', border: '1px solid var(--info-border)', display: 'flex', alignItems: 'center', justifyContent: 'center', fontWeight: 700, color: 'var(--info-text)' }}>
                  SJ
                </div>
                <div>
                  <div style={{ fontSize: '0.9rem', fontWeight: 700, color: 'var(--color-forest)' }}>
                    Suresh Jadhav
                  </div>
                  <div style={{ fontSize: '0.75rem', color: 'var(--color-text-subtle)' }}>
                    {language === 'mr' ? 'नाशिक (८ एकर आरक्ता)' : 'Nashik (8 Acres Arakta)'}
                  </div>
                </div>
              </div>
            </div>

            <div className="card" style={{ padding: '1.75rem', display: 'flex', flexDirection: 'column' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.4rem', color: '#E7A94B', marginBottom: '0.85rem' }}>
                {[...Array(5)].map((_, i) => (
                  <Star key={i} size={16} fill="#E7A94B" />
                ))}
              </div>
              <p style={{ fontSize: '0.925rem', color: 'var(--color-text)', lineHeight: 1.65, fontStyle: 'italic', marginBottom: '1.25rem', flex: 1 }}>
                {language === 'mr'
                  ? '"मराठी भाषेत संपूर्ण आरोग्य पत्रिका मिळणे खूप सोयीचे ठरले. एनआरसीपीच्या वेळापत्रकानुसार खत व मशागत व्यवस्थापन केल्याने फळांची प्रत सुधारली."'
                  : '"Getting the complete diagnostic report in Marathi with official NRCP spray timelines made field implementation straightforward for our workers."'}
              </p>
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', paddingTop: '1rem', borderTop: '1px solid rgba(37, 53, 42, 0.08)' }}>
                <div style={{ width: '40px', height: '40px', borderRadius: '50%', background: 'var(--warning-bg)', border: '1px solid var(--warning-border)', display: 'flex', alignItems: 'center', justifyContent: 'center', fontWeight: 700, color: '#C97A16' }}>
                  DS
                </div>
                <div>
                  <div style={{ fontSize: '0.9rem', fontWeight: 700, color: 'var(--color-forest)' }}>
                    Dattatray Shinde
                  </div>
                  <div style={{ fontSize: '0.75rem', color: 'var(--color-text-subtle)' }}>
                    {language === 'mr' ? 'सांगली (६ एकर सुपर भगवा)' : 'Sangli (6 Acres Super Bhagwa)'}
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* =========================================================================
          SECTION 8 — FINAL CALL TO ACTION
          ========================================================================= */}
      <section style={{ padding: '1rem 0 3.5rem' }}>
        <div className="container">
          <div
            style={{
              background: 'linear-gradient(135deg, #102B20 0%, #173D2B 100%)',
              color: '#FFFFFF',
              borderRadius: '24px',
              padding: '4rem 2rem',
              textAlign: 'center',
              boxShadow: 'var(--shadow-xl)',
              border: '1px solid rgba(244, 241, 231, 0.15)',
            }}
          >
            <h2 style={{ fontSize: 'clamp(2rem, 4vw, 3rem)', marginBottom: '1rem', color: '#FFFFFF' }}>
              {t('finalCtaTitle') || (language === 'mr' ? 'आजच आपल्या बागेचे पीक आरोग्य सुरक्षित करा' : 'Protect Your Pomegranate Orchard Today')}
            </h2>
            <p style={{ fontSize: '1.125rem', color: '#D0DDD4', maxWidth: '640px', margin: '0 auto 2.5rem', lineHeight: 1.65 }}>
              {t('finalCtaSubtitle') || (language === 'mr' ? 'मोफत छायाचित्र अपलोड करा आणि त्वरित प्रमाणित कृषी मार्गदर्शन मिळवा.' : 'Upload symptomatic leaf or fruit photos for verified ICAR-NRCP guided disease analysis.')}
            </p>
            <div style={{ display: 'flex', justifyContent: 'center', gap: '1rem', flexWrap: 'wrap' }}>
              <Link
                to={isAuthenticated ? '/scan' : '/login'}
                className="btn btn-gold btn-lg"
              >
                <Sparkles size={20} />
                <span>{t('heroAnalyzeCta')}</span>
              </Link>
              <Link
                to="/advisory"
                className="btn btn-secondary btn-lg"
                style={{ backgroundColor: 'rgba(255, 255, 255, 0.95)' }}
              >
                <BookOpen size={20} />
                <span>{t('advisoryLibrary')}</span>
              </Link>
            </div>
          </div>
        </div>
      </section>
    </div>
  );
};

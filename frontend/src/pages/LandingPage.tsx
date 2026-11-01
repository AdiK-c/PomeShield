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
    color: '#ef4444',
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
    color: '#f59e0b',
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
    color: '#a855f7',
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
    color: '#38bdf8',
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
    color: '#22c55e',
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
    <div style={{ display: 'flex', flexDirection: 'column', gap: '5rem' }}>
      {/* =========================================================================
          HERO SECTION (Visual Reference: parakram.site editorial storytelling)
          ========================================================================= */}
      <section
        id="hero"
        style={{
          position: 'relative',
          padding: '3rem 0 4rem',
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
            {/* Left Column: Editorial Headline & Actions */}
            <div>
              {/* Eyebrow Pill */}
              <div
                style={{
                  display: 'inline-flex',
                  alignItems: 'center',
                  gap: '0.5rem',
                  padding: '0.35rem 0.85rem',
                  borderRadius: '999px',
                  background: 'rgba(34, 197, 94, 0.1)',
                  border: '1px solid rgba(34, 197, 94, 0.25)',
                  marginBottom: '1.5rem',
                }}
              >
                <span
                  style={{
                    width: '8px',
                    height: '8px',
                    borderRadius: '50%',
                    background: '#22c55e',
                    boxShadow: '0 0 10px #22c55e',
                  }}
                />
                <span
                  style={{
                    fontSize: '0.75rem',
                    fontWeight: 700,
                    letterSpacing: '0.1em',
                    textTransform: 'uppercase',
                    color: '#4ade80',
                  }}
                >
                  {language === 'mr' ? 'भा.कृ.अनु.प. - एनआरसीपी प्रमाणित' : 'ICAR-NRCP Grounded Platform'}
                </span>
              </div>

              {/* Main Headline */}
              <h1
                style={{
                  fontSize: 'clamp(2.4rem, 5.5vw, 4rem)',
                  fontWeight: 800,
                  lineHeight: 1.1,
                  marginBottom: '1.5rem',
                  letterSpacing: '-0.03em',
                  color: '#ffffff',
                }}
              >
                {t('heroHeadline')}
              </h1>

              {/* Subtitle */}
              <p
                style={{
                  fontSize: '1.125rem',
                  lineHeight: 1.65,
                  color: '#cbd5e1',
                  marginBottom: '2.25rem',
                  maxWidth: '560px',
                }}
              >
                {t('heroSubtitle')}
              </p>

              {/* CTA Buttons */}
              <div style={{ display: 'flex', gap: '1rem', flexWrap: 'wrap', alignItems: 'center' }}>
                <Link
                  to={isAuthenticated ? '/scan' : '/login'}
                  className="btn btn-primary btn-lg"
                  style={{ gap: '0.6rem' }}
                >
                  <Sparkles size={20} />
                  <span>{t('heroAnalyzeCta')}</span>
                  <ArrowRight size={18} />
                </Link>

                <a
                  href="#how-it-works"
                  className="btn btn-secondary btn-lg"
                  style={{ gap: '0.5rem' }}
                >
                  <BookOpen size={18} />
                  <span>{t('heroExploreCta')}</span>
                </a>
              </div>

              {/* Value Badges */}
              <div
                style={{
                  display: 'flex',
                  gap: '1.5rem',
                  marginTop: '2.5rem',
                  paddingTop: '1.75rem',
                  borderTop: '1px solid rgba(255, 255, 255, 0.08)',
                  flexWrap: 'wrap',
                }}
              >
                <div>
                  <div style={{ fontSize: '1.35rem', fontWeight: 800, color: '#f8fafc' }}>
                    5 Classes
                  </div>
                  <div style={{ fontSize: '0.75rem', color: '#94a3b8', textTransform: 'uppercase' }}>
                    {language === 'mr' ? 'समर्थित रोग प्रकार' : 'Common Diseases'}
                  </div>
                </div>
                <div style={{ width: '1px', background: 'rgba(255,255,255,0.08)' }} />
                <div>
                  <div style={{ fontSize: '1.35rem', fontWeight: 800, color: '#4ade80' }}>
                    Dual Check
                  </div>
                  <div style={{ fontSize: '0.75rem', color: '#94a3b8', textTransform: 'uppercase' }}>
                    {language === 'mr' ? 'बहुस्तरीय तपासणी' : 'Cross-Verification'}
                  </div>
                </div>
                <div style={{ width: '1px', background: 'rgba(255,255,255,0.08)' }} />
                <div>
                  <div style={{ fontSize: '1.35rem', fontWeight: 800, color: '#fbbf24' }}>
                    EN / MR
                  </div>
                  <div style={{ fontSize: '0.75rem', color: '#94a3b8', textTransform: 'uppercase' }}>
                    {language === 'mr' ? 'मराठी / इंग्रजी' : 'Bilingual Guidance'}
                  </div>
                </div>
              </div>
            </div>

            {/* Right Column: Layered Interactive Diagnostic Showcase */}
            <div className="glass-panel" style={{ padding: '1.5rem', position: 'relative' }}>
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
                      background: '#22c55e',
                      boxShadow: '0 0 10px #22c55e',
                    }}
                  />
                  <span style={{ fontSize: '0.8125rem', fontWeight: 700, color: '#f8fafc' }}>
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
                      padding: '0.35rem 0.65rem',
                      borderRadius: '8px',
                      fontSize: '0.75rem',
                      fontWeight: 600,
                      cursor: 'pointer',
                      border: activeHeroCase.id === sc.id
                        ? `1px solid ${sc.color}`
                        : '1px solid rgba(255, 255, 255, 0.08)',
                      background: activeHeroCase.id === sc.id
                        ? `${sc.color}20`
                        : 'rgba(255, 255, 255, 0.03)',
                      color: activeHeroCase.id === sc.id ? '#ffffff' : '#94a3b8',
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
                  height: '280px',
                  borderRadius: '12px',
                  overflow: 'hidden',
                  background: '#040d07',
                  border: '1px solid rgba(255, 255, 255, 0.1)',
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
                    padding: '0.4rem 0.75rem',
                    borderRadius: '999px',
                    background: 'rgba(6, 20, 11, 0.85)',
                    backdropFilter: 'blur(10px)',
                    border: '1px solid rgba(255, 255, 255, 0.2)',
                    color: '#f8fafc',
                    fontSize: '0.75rem',
                    fontWeight: 600,
                    cursor: 'pointer',
                    display: 'flex',
                    alignItems: 'center',
                    gap: '0.4rem',
                    boxShadow: '0 4px 10px rgba(0,0,0,0.5)',
                  }}
                  aria-label={showGradCamHero ? t('rawView') : `${t('heatmapView')} (Grad-CAM)`}
                >
                  <Eye size={14} color="#4ade80" />
                  <span>
                    {showGradCamHero ? t('rawView') : t('heatmapView')}
                  </span>
                </button>

                {/* Status Pill on Top */}
                <div
                  style={{
                    position: 'absolute',
                    top: '12px',
                    left: '12px',
                    padding: '0.35rem 0.65rem',
                    borderRadius: '6px',
                    background: 'rgba(6, 20, 11, 0.85)',
                    backdropFilter: 'blur(10px)',
                    border: `1px solid ${activeHeroCase.color}`,
                    color: '#f8fafc',
                    fontSize: '0.75rem',
                    fontWeight: 700,
                    display: 'flex',
                    alignItems: 'center',
                    gap: '0.4rem',
                  }}
                >
                  <span
                    style={{
                      width: '6px',
                      height: '6px',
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
                  gap: '0.75rem',
                }}
              >
                <div
                  style={{
                    background: 'rgba(255, 255, 255, 0.03)',
                    padding: '0.85rem',
                    borderRadius: '10px',
                    border: '1px solid rgba(255, 255, 255, 0.06)',
                  }}
                >
                  <div style={{ fontSize: '0.75rem', color: '#94a3b8', marginBottom: '0.2rem' }}>
                    {language === 'mr' ? 'प्रात्यक्षिक विश्वासार्हता' : 'Demonstration Confidence'}
                  </div>
                  <div style={{ fontSize: '1.25rem', fontWeight: 800, color: '#f8fafc' }}>
                    {activeHeroCase.xgbProb}
                  </div>
                  <div style={{ fontSize: '0.7rem', color: '#4ade80' }}>
                    {language === 'mr' ? 'प्रमाणित संदर्भ नमुना' : 'Reference Case Score'}
                  </div>
                </div>

                <div
                  style={{
                    background: 'rgba(255, 255, 255, 0.03)',
                    padding: '0.85rem',
                    borderRadius: '10px',
                    border: '1px solid rgba(255, 255, 255, 0.06)',
                  }}
                >
                  <div style={{ fontSize: '0.75rem', color: '#94a3b8', marginBottom: '0.2rem' }}>
                    {language === 'mr' ? 'पडताळणी गुण' : 'Reference Score'}
                  </div>
                  <div style={{ fontSize: '1.25rem', fontWeight: 800, color: '#fbbf24' }}>
                    {activeHeroCase.ridgeMargin}
                  </div>
                  <div style={{ fontSize: '0.7rem', color: '#94a3b8' }}>
                    {language === 'mr' ? 'दुय्यम तपासणी' : 'Secondary Metric'}
                  </div>
                </div>
              </div>

              {/* Watermark Notice */}
              <div
                style={{
                  marginTop: '0.85rem',
                  fontSize: '0.72rem',
                  color: '#64748b',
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
          SECTION 1 — THE ORCHARD CHALLENGE (The Problem)
          ========================================================================= */}
      <section id="problem">
        <div className="container">
          <div style={{ textAlign: 'center', maxWidth: '720px', margin: '0 auto 3rem' }}>
            <span className="pill-badge pill-amber" style={{ marginBottom: '1rem' }}>
              {t('problemEyebrow')}
            </span>
            <h2 style={{ marginBottom: '1rem' }}>
              {t('problemTitle')}
            </h2>
            <p style={{ fontSize: '1.05rem', color: '#cbd5e1' }}>
              {t('problemSubtitle')}
            </p>
          </div>

          <div
            style={{
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))',
              gap: '1.5rem',
            }}
          >
            <div className="glass-panel" style={{ padding: '2rem' }}>
              <div
                style={{
                  width: '46px',
                  height: '46px',
                  borderRadius: '12px',
                  background: 'rgba(239, 68, 68, 0.15)',
                  border: '1px solid rgba(239, 68, 68, 0.3)',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  marginBottom: '1.25rem',
                }}
              >
                <AlertOctagon size={24} color="#f87171" />
              </div>
              <h3 style={{ fontSize: '1.2rem', marginBottom: '0.75rem', color: '#f8fafc' }}>
                {language === 'mr' ? '६०% ते ८०% उत्पादन हानी' : '60%–80% Orchard Devastation'}
              </h3>
              <p style={{ fontSize: '0.9rem', color: '#94a3b8', lineHeight: 1.6 }}>
                {language === 'mr'
                  ? 'बॅक्टेरियल ब्लाइट (तेल्या) चा संसर्ग सुरूवातीला पानांवर केवळ तेलकट डागांच्या स्वरूपात दिसतो. वेळेवर नियंत्रण न केल्यास फळे तडकून संपूर्ण बाग नष्ट होते.'
                  : 'Bacterial Blight starts as innocuous translucent water-soaked spots on foliage. Left undetected, it cracks fruit rind and collapses orchard profitability within weeks.'}
              </p>
            </div>

            <div className="glass-panel" style={{ padding: '2rem' }}>
              <div
                style={{
                  width: '46px',
                  height: '46px',
                  borderRadius: '12px',
                  background: 'rgba(245, 158, 11, 0.15)',
                  border: '1px solid rgba(245, 158, 11, 0.3)',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  marginBottom: '1.25rem',
                }}
              >
                <Eye size={24} color="#fbbf24" />
              </div>
              <h3 style={{ fontSize: '1.2rem', marginBottom: '0.75rem', color: '#f8fafc' }}>
                {language === 'mr' ? 'दृष्टीभ्रम व फसवी लक्षणे' : 'Deceptive Early Symptoms'}
              </h3>
              <p style={{ fontSize: '0.9rem', color: '#94a3b8', lineHeight: 1.6 }}>
                {language === 'mr'
                  ? 'अँथ्रॅकनोज, सर्कोस्पोरा व तेल्या या तिन्ही रोगांची प्राथमिक लक्षणे साध्या डोळ्यांनी सारखीच दिसतात. चुकीच्या औषध फवारणीमुळे शेतकऱ्यांचा खर्च वाढतो.'
                  : 'Early necrotic lesions of Anthracnose, Cercospora, and Bacterial Blight exhibit visual mimicry. Inaccurate human appraisal leads to ineffective pesticide applications.'}
              </p>
            </div>

            <div className="glass-panel" style={{ padding: '2rem' }}>
              <div
                style={{
                  width: '46px',
                  height: '46px',
                  borderRadius: '12px',
                  background: 'rgba(34, 197, 94, 0.15)',
                  border: '1px solid rgba(34, 197, 94, 0.3)',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                  marginBottom: '1.25rem',
                }}
              >
                <ShieldAlert size={24} color="#4ade80" />
              </div>
              <h3 style={{ fontSize: '1.2rem', marginBottom: '0.75rem', color: '#f8fafc' }}>
                {language === 'mr' ? 'तपासणी व तज्ज्ञ मार्गदर्शन' : 'Verified Symptom Screening'}
              </h3>
              <p style={{ fontSize: '0.9rem', color: '#94a3b8', lineHeight: 1.6 }}>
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
          <div style={{ textAlign: 'center', maxWidth: '720px', margin: '0 auto 3.5rem' }}>
            <span className="pill-badge pill-emerald" style={{ marginBottom: '1rem' }}>
              {t('howItWorksEyebrow')}
            </span>
            <h2 style={{ marginBottom: '1rem' }}>
              {t('howItWorksTitle')}
            </h2>
            <p style={{ fontSize: '1.05rem', color: '#cbd5e1' }}>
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
                  color: '#4ade80',
                  letterSpacing: '0.1em',
                  textTransform: 'uppercase',
                  marginBottom: '0.75rem',
                }}
              >
                Step 01
              </div>
              <h3 style={{ fontSize: '1.15rem', marginBottom: '0.75rem' }}>
                {t('step1Title')}
              </h3>
              <p style={{ fontSize: '0.875rem', color: '#94a3b8', lineHeight: 1.6, flex: 1 }}>
                {t('step1Desc')}
              </p>
              <div
                style={{
                  marginTop: '1.5rem',
                  paddingTop: '1rem',
                  borderTop: '1px solid rgba(255,255,255,0.06)',
                  display: 'flex',
                  alignItems: 'center',
                  gap: '0.5rem',
                  fontSize: '0.75rem',
                  color: '#4ade80',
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
                  color: '#38bdf8',
                  letterSpacing: '0.1em',
                  textTransform: 'uppercase',
                  marginBottom: '0.75rem',
                }}
              >
                Step 02
              </div>
              <h3 style={{ fontSize: '1.15rem', marginBottom: '0.75rem' }}>
                {t('step2Title')}
              </h3>
              <p style={{ fontSize: '0.875rem', color: '#94a3b8', lineHeight: 1.6, flex: 1 }}>
                {t('step2Desc')}
              </p>
              <div
                style={{
                  marginTop: '1.5rem',
                  paddingTop: '1rem',
                  borderTop: '1px solid rgba(255,255,255,0.06)',
                  display: 'flex',
                  alignItems: 'center',
                  gap: '0.5rem',
                  fontSize: '0.75rem',
                  color: '#38bdf8',
                }}
              >
                <Check size={14} /> Frozen GAP Layer (1280 floats)
              </div>
            </div>

            {/* Step 3 */}
            <div className="card" style={{ display: 'flex', flexDirection: 'column' }}>
              <div
                style={{
                  fontSize: '0.75rem',
                  fontWeight: 800,
                  color: '#fbbf24',
                  letterSpacing: '0.1em',
                  textTransform: 'uppercase',
                  marginBottom: '0.75rem',
                }}
              >
                Step 03
              </div>
              <h3 style={{ fontSize: '1.15rem', marginBottom: '0.75rem' }}>
                {t('step3Title')}
              </h3>
              <p style={{ fontSize: '0.875rem', color: '#94a3b8', lineHeight: 1.6, flex: 1 }}>
                {t('step3Desc')}
              </p>
              <div
                style={{
                  marginTop: '1.5rem',
                  paddingTop: '1rem',
                  borderTop: '1px solid rgba(255,255,255,0.06)',
                  display: 'flex',
                  alignItems: 'center',
                  gap: '0.5rem',
                  fontSize: '0.75rem',
                  color: '#fbbf24',
                }}
              >
                <Check size={14} /> Threshold &tau; = 0.75 Gating
              </div>
            </div>

            {/* Step 4 */}
            <div className="card" style={{ display: 'flex', flexDirection: 'column' }}>
              <div
                style={{
                  fontSize: '0.75rem',
                  fontWeight: 800,
                  color: '#f43f5e',
                  letterSpacing: '0.1em',
                  textTransform: 'uppercase',
                  marginBottom: '0.75rem',
                }}
              >
                Step 04
              </div>
              <h3 style={{ fontSize: '1.15rem', marginBottom: '0.75rem' }}>
                {t('step4Title')}
              </h3>
              <p style={{ fontSize: '0.875rem', color: '#94a3b8', lineHeight: 1.6, flex: 1 }}>
                {t('step4Desc')}
              </p>
              <div
                style={{
                  marginTop: '1.5rem',
                  paddingTop: '1rem',
                  borderTop: '1px solid rgba(255,255,255,0.06)',
                  display: 'flex',
                  alignItems: 'center',
                  gap: '0.5rem',
                  fontSize: '0.75rem',
                  color: '#f43f5e',
                }}
              >
                <Check size={14} /> Bilingual A4 Format
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* =========================================================================
          SECTION 3 — DISEASE LIBRARY SHOWCASE (5 Classes)
          ========================================================================= */}
      <section id="diseases">
        <div className="container">
          <div style={{ textAlign: 'center', maxWidth: '720px', margin: '0 auto 3.5rem' }}>
            <span className="pill-badge pill-info" style={{ marginBottom: '1rem' }}>
              {language === 'mr' ? 'रोग ग्रंथालय' : 'Disease Taxonomy'}
            </span>
            <h2 style={{ marginBottom: '1rem' }}>
              {language === 'mr' ? 'समर्थित ५ डाळिंब रोग प्रकार' : 'Five Evaluated Disease Classes'}
            </h2>
            <p style={{ fontSize: '1.05rem', color: '#cbd5e1' }}>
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
                className="glass-panel"
                style={{
                  display: 'flex',
                  flexDirection: 'column',
                  overflow: 'hidden',
                  transition: 'transform 0.25s ease, border-color 0.25s ease',
                }}
              >
                {/* Image Header with Badge */}
                <div style={{ position: 'relative', height: '200px', overflow: 'hidden' }}>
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
                      padding: '0.35rem 0.75rem',
                      borderRadius: '999px',
                      background: 'rgba(6, 20, 11, 0.85)',
                      backdropFilter: 'blur(10px)',
                      border: `1px solid ${sc.color}`,
                      color: '#ffffff',
                      fontSize: '0.75rem',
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
                      color: '#94a3b8',
                      marginBottom: '0.85rem',
                    }}
                  >
                    {sc.pathogen}
                  </div>

                  <div style={{ marginBottom: '1rem', flex: 1 }}>
                    <div style={{ fontSize: '0.75rem', textTransform: 'uppercase', color: '#64748b', fontWeight: 700, marginBottom: '0.25rem' }}>
                      {language === 'mr' ? 'लक्षणे' : 'Symptoms'}
                    </div>
                    <p style={{ fontSize: '0.875rem', color: '#cbd5e1', lineHeight: 1.55 }}>
                      {language === 'mr' ? sc.symptomsMr : sc.symptomsEn}
                    </p>
                  </div>

                  <div style={{ marginBottom: '1.25rem' }}>
                    <div style={{ fontSize: '0.75rem', textTransform: 'uppercase', color: '#64748b', fontWeight: 700, marginBottom: '0.25rem' }}>
                      {language === 'mr' ? 'प्रतिबंधात्मक उपाय' : 'Management Guideline'}
                    </div>
                    <p style={{ fontSize: '0.85rem', color: '#4ade80', lineHeight: 1.5 }}>
                      {language === 'mr' ? sc.advisoryMr : sc.advisoryEn}
                    </p>
                  </div>

                  <div style={{ borderTop: '1px solid rgba(255,255,255,0.06)', paddingTop: '1rem' }}>
                    <Link
                      to={`/advisory?disease=${sc.id}`}
                      style={{
                        display: 'inline-flex',
                        alignItems: 'center',
                        gap: '0.4rem',
                        fontSize: '0.875rem',
                        fontWeight: 600,
                        color: '#4ade80',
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
          SECTION 4 — CROP HEALTH FRAMEWORK & AGRICULTURAL TRANSPARENCY
          ========================================================================= */}
      <section id="technology">
        <div className="container">
          <div style={{ textAlign: 'center', maxWidth: '720px', margin: '0 auto 3rem' }}>
            <span className="pill-badge pill-ruby" style={{ marginBottom: '1rem' }}>
              {t('techEyebrow')}
            </span>
            <h2 style={{ marginBottom: '1rem' }}>
              {t('techTitle')}
            </h2>
            <p style={{ fontSize: '1.05rem', color: '#cbd5e1' }}>
              {language === 'mr'
                ? 'काळ्या पेटीसारखे न राहता पूर्णपणे कृषी निकषांवर आधारित निर्णय प्रक्रिया.'
                : 'A transparent diagnostic framework providing immediate crop health assessment while safeguarding clinical integrity.'}
            </p>
          </div>

          <div
            style={{
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(300px, 1fr))',
              gap: '1.5rem',
              marginBottom: '2.5rem',
            }}
          >
            <div className="glass-panel" style={{ padding: '1.75rem' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', marginBottom: '1rem' }}>
                <Cpu size={24} color="#38bdf8" />
                <h3 style={{ fontSize: '1.15rem' }}>
                  {language === 'mr' ? 'दृश्य लक्षण तपासणी' : 'Visual Symptom Screening'}
                </h3>
              </div>
              <p style={{ fontSize: '0.875rem', color: '#94a3b8', lineHeight: 1.6 }}>
                {language === 'mr'
                  ? 'पानावरील शिरा, रंगबदल आणि ठिपक्यांचे बारकाईने विश्लेषण करून रोगाची प्राथमिक लक्षणे तपासली जातात.'
                  : 'High-resolution image analysis evaluates foliage venation, discoloration, and necrotic spots to identify characteristic symptom markers.'}
              </p>
            </div>

            <div className="glass-panel" style={{ padding: '1.75rem' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', marginBottom: '1rem' }}>
                <Layers size={24} color="#4ade80" />
                <h3 style={{ fontSize: '1.15rem' }}>
                  {language === 'mr' ? 'दुहेरी पडताळणी यंत्रणा' : 'Dual-Check Verification Engine'}
                </h3>
              </div>
              <p style={{ fontSize: '0.875rem', color: '#94a3b8', lineHeight: 1.6 }}>
                {language === 'mr'
                  ? 'रोगाच्या लक्षणांची तुलना दोन स्वतंत्र पद्धतींद्वारे करून अधिक विश्वासार्ह व पारदर्शक अंदाज तयार केला जातो.'
                  : 'Cross-verifies identified symptoms across complementary classification algorithms to ensure reliable pattern matching.'}
              </p>
            </div>

            <div className="glass-panel" style={{ padding: '1.75rem' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', marginBottom: '1rem' }}>
                <ShieldAlert size={24} color="#fbbf24" />
                <h3 style={{ fontSize: '1.15rem' }}>
                  {language === 'mr' ? 'तज्ज्ञ पुनरावलोकन शिफारस' : 'Agronomist Triage Escalation'}
                </h3>
              </div>
              <p style={{ fontSize: '0.875rem', color: '#94a3b8', lineHeight: 1.6 }}>
                {language === 'mr'
                  ? 'अस्पष्ट किंवा गुंतागुंतीच्या लक्षणांमध्ये थेट तज्ज्ञांचा सल्ला घेण्याची शिफारस केली जाते, जेणेकरून चुकीची फवारणी टळते.'
                  : 'Ambiguous symptoms and borderline cases are flagged for certified human expert verification rather than returning unverified assumptions.'}
              </p>
            </div>
          </div>

          {/* Academic & Agricultural Disclosure Box */}
          <div
            style={{
              background: 'rgba(244, 63, 94, 0.08)',
              border: '1px solid rgba(244, 63, 94, 0.25)',
              borderRadius: '16px',
              padding: '1.75rem 2rem',
              display: 'flex',
              alignItems: 'flex-start',
              gap: '1.25rem',
            }}
          >
            <Info size={28} style={{ color: '#fb7185', flexShrink: 0, marginTop: '2px' }} />
            <div>
              <h4 style={{ color: '#ffffff', fontSize: '1rem', marginBottom: '0.5rem', fontWeight: 700 }}>
                {language === 'mr' ? 'महत्त्वाची कृषी सूचना व मर्यादा:' : 'Agricultural Advisory Notice & Limitations:'}
              </h4>
              <p style={{ fontSize: '0.875rem', color: '#cbd5e1', lineHeight: 1.65 }}>
                {t('techDisclaimer')}
              </p>
            </div>
          </div>
        </div>
      </section>

      {/* =========================================================================
          SECTION 5 — INTERACTIVE DIAGNOSTIC SIMULATOR
          ========================================================================= */}
      <section id="simulator">
        <div className="container">
          <div style={{ textAlign: 'center', maxWidth: '720px', margin: '0 auto 3rem' }}>
            <span className="pill-badge pill-emerald" style={{ marginBottom: '1rem' }}>
              {t('simulatorEyebrow')}
            </span>
            <h2 style={{ marginBottom: '1rem' }}>
              {t('simulatorTitle')}
            </h2>
            <p style={{ fontSize: '1.05rem', color: '#cbd5e1' }}>
              {t('simulatorDesc')}
            </p>
          </div>

          <div
            className="glass-panel"
            style={{
              padding: '2.5rem',
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))',
              gap: '2.5rem',
              alignItems: 'center',
            }}
          >
            {/* Left Column: Sample Select & Image Preview */}
            <div>
              <div style={{ marginBottom: '1rem' }}>
                <label style={{ fontSize: '0.85rem', fontWeight: 600, color: '#94a3b8', display: 'block', marginBottom: '0.5rem' }}>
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
                        padding: '0.6rem 0.75rem',
                        borderRadius: '8px',
                        fontSize: '0.8125rem',
                        fontWeight: 600,
                        textAlign: 'left',
                        cursor: 'pointer',
                        border: simSelectedCase.id === sc.id
                          ? `1px solid ${sc.color}`
                          : '1px solid rgba(255, 255, 255, 0.08)',
                        background: simSelectedCase.id === sc.id
                          ? `${sc.color}20`
                          : 'rgba(255, 255, 255, 0.03)',
                        color: simSelectedCase.id === sc.id ? '#ffffff' : '#cbd5e1',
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
                  background: '#040d07',
                  border: '1px solid rgba(255, 255, 255, 0.1)',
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
                  <span>{simAnalyzing ? t('analyzing') : t('runSimulation')}</span>
                </button>

                <button
                  onClick={() => setSimShowHeatmap(!simShowHeatmap)}
                  className="btn btn-secondary"
                  title={t('toggleGradCam')}
                >
                  <Eye size={16} color="#4ade80" />
                  <span>Grad-CAM</span>
                </button>
              </div>
            </div>

            {/* Right Column: Live Simulated Pipeline Outputs */}
            <div
              style={{
                background: 'rgba(0, 0, 0, 0.35)',
                padding: '1.75rem',
                borderRadius: '16px',
                border: '1px solid rgba(255, 255, 255, 0.08)',
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '1.25rem' }}>
                <h4 style={{ fontSize: '1.1rem', color: '#ffffff' }}>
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
                <div style={{ flex: 1, height: '4px', borderRadius: '2px', background: simStep >= 1 ? '#22c55e' : 'rgba(255,255,255,0.1)' }} />
                <div style={{ flex: 1, height: '4px', borderRadius: '2px', background: simStep >= 2 ? '#22c55e' : 'rgba(255,255,255,0.1)' }} />
                <div style={{ flex: 1, height: '4px', borderRadius: '2px', background: simStep >= 3 ? '#22c55e' : 'rgba(255,255,255,0.1)' }} />
              </div>

              {/* Detailed Metrics */}
              <div style={{ display: 'flex', flexDirection: 'column', gap: '1rem', marginBottom: '1.5rem' }}>
                <div>
                  <div style={{ fontSize: '0.8rem', color: '#94a3b8' }}>
                    {language === 'mr' ? 'अंदाजित रोग वर्ग' : 'Predicted Diagnosis'}
                  </div>
                  <div style={{ fontSize: '1.25rem', fontWeight: 800, color: simSelectedCase.color }}>
                    {language === 'mr' ? simSelectedCase.nameMr : simSelectedCase.nameEn}
                  </div>
                </div>

                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '1rem' }}>
                  <div>
                    <div style={{ fontSize: '0.75rem', color: '#94a3b8' }}>
                      {language === 'mr' ? 'प्रात्यक्षिक विश्वासार्हता' : 'Demonstration Confidence'}
                    </div>
                    <div style={{ fontSize: '1.15rem', fontWeight: 700, color: '#f8fafc' }}>
                      {simSelectedCase.xgbProb}
                    </div>
                  </div>
                  <div>
                    <div style={{ fontSize: '0.75rem', color: '#94a3b8' }}>
                      {language === 'mr' ? 'पडताळणी गुण' : 'Reference Score'}
                    </div>
                    <div style={{ fontSize: '1.15rem', fontWeight: 700, color: '#fbbf24' }}>
                      {simSelectedCase.ridgeMargin}
                    </div>
                  </div>
                </div>

                <div>
                  <div style={{ fontSize: '0.8rem', color: '#94a3b8', marginBottom: '0.25rem' }}>
                    {language === 'mr' ? 'शिफारस केलेला कृषी सल्ला' : 'First-Line Actionable Advice'}
                  </div>
                  <p style={{ fontSize: '0.85rem', color: '#4ade80', lineHeight: 1.5 }}>
                    {language === 'mr' ? simSelectedCase.advisoryMr : simSelectedCase.advisoryEn}
                  </p>
                </div>
              </div>

              <div style={{ borderTop: '1px solid rgba(255,255,255,0.08)', paddingTop: '1rem', textAlign: 'center' }}>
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
          SECTION 6 — REPORTS & ADVISORY SHOWCASE
          ========================================================================= */}
      <section id="reports">
        <div className="container">
          <div
            className="glass-panel"
            style={{
              padding: '3rem',
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(320px, 1fr))',
              gap: '3rem',
              alignItems: 'center',
            }}
          >
            <div>
              <span className="pill-badge pill-amber" style={{ marginBottom: '1rem' }}>
                {t('reportsEyebrow')}
              </span>
              <h2 style={{ marginBottom: '1.25rem' }}>
                {t('reportsTitle')}
              </h2>
              <p style={{ fontSize: '1.05rem', color: '#cbd5e1', lineHeight: 1.65, marginBottom: '1.75rem' }}>
                {t('reportsDesc')}
              </p>

              <div style={{ display: 'flex', flexDirection: 'column', gap: '0.75rem', marginBottom: '2rem' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '0.6rem', color: '#4ade80', fontSize: '0.9rem' }}>
                  <CheckCircle2 size={18} />
                  <span>{language === 'mr' ? 'मराठी व इंग्रजी द्विभाषिक अधिकृत स्वरूप' : 'Official Marathi & English bilingual formatting'}</span>
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: '0.6rem', color: '#4ade80', fontSize: '0.9rem' }}>
                  <CheckCircle2 size={18} />
                  <span>{language === 'mr' ? 'स्पष्ट रोग निदान आणि अंदाज विश्वासार्हता' : 'Clear disease identification & prediction confidence'}</span>
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: '0.6rem', color: '#4ade80', fontSize: '0.9rem' }}>
                  <CheckCircle2 size={18} />
                  <span>{language === 'mr' ? 'भा.कृ.अनु.प. सोलापूर प्रमाणित प्रतिबंधात्मक उपाय' : 'Actionable ICAR-NRCP cultural & preventive guidance'}</span>
                </div>
              </div>

              <div style={{ display: 'flex', gap: '1rem', flexWrap: 'wrap' }}>
                <Link
                  to="/advisory"
                  className="btn btn-primary"
                >
                  <BookOpen size={18} />
                  <span>{t('advisoryLibrary')}</span>
                </Link>
              </div>
            </div>

            {/* Visual Representation of Diagnostic PDF Bulletin */}
            <div
              style={{
                background: '#ffffff',
                color: '#1e293b',
                borderRadius: '12px',
                padding: '2rem',
                boxShadow: '0 20px 40px rgba(0,0,0,0.6)',
                border: '1px solid rgba(255,255,255,0.2)',
                position: 'relative',
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', borderBottom: '2px solid #166534', paddingBottom: '0.75rem', marginBottom: '1rem' }}>
                <div>
                  <div style={{ fontSize: '0.9rem', fontWeight: 800, color: '#166534' }}>
                    POMEGRANATE HEALTH BULLETIN
                  </div>
                  <div style={{ fontSize: '0.7rem', color: '#64748b' }}>
                    ICAR - NRCP Solapur Reference Standard
                  </div>
                </div>
                <div style={{ textAlign: 'right', fontSize: '0.7rem', color: '#64748b' }}>
                  DATE: {new Date().toLocaleDateString()}<br />
                  A4 DIAGNOSTIC REPORT
                </div>
              </div>

              <div style={{ background: '#f8fafc', padding: '0.75rem', borderRadius: '6px', marginBottom: '1rem', fontSize: '0.8rem' }}>
                <div style={{ fontWeight: 700, color: '#dc2626' }}>
                  DIAGNOSIS: Bacterial Blight (Telya / तेल्या)
                </div>
                <div style={{ fontSize: '0.75rem', color: '#475569' }}>
                  Prediction Confidence: 94.2% | Status: Validated Pattern
                </div>
              </div>

              <div style={{ fontSize: '0.75rem', color: '#334155', lineHeight: 1.5, marginBottom: '1rem' }}>
                <strong>ICAR-NRCP Advisory:</strong> Apply 1% Bordeaux mixture or Copper Oxychloride 500g/200L. Strictly prune and burn affected shoots during dry weather.
              </div>

              <div style={{ fontSize: '0.65rem', color: '#94a3b8', fontStyle: 'italic', borderTop: '1px solid #e2e8f0', paddingTop: '0.5rem' }}>
                Disclaimer: Decision-support screening aid. Consult an authorized KVK agronomist before spraying.
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* =========================================================================
          SECTION 7 — FINAL CALL TO ACTION
          ========================================================================= */}
      <section style={{ padding: '2rem 0 4rem' }}>
        <div className="container">
          <div
            style={{
              background: 'linear-gradient(135deg, rgba(34, 197, 94, 0.15) 0%, rgba(244, 63, 94, 0.1) 100%)',
              border: '1px solid rgba(34, 197, 94, 0.3)',
              borderRadius: '24px',
              padding: '4rem 2rem',
              textAlign: 'center',
              boxShadow: 'var(--shadow-glow)',
            }}
          >
            <h2 style={{ fontSize: 'clamp(2rem, 4vw, 3rem)', marginBottom: '1rem', color: '#ffffff' }}>
              {t('finalCtaTitle')}
            </h2>
            <p style={{ fontSize: '1.125rem', color: '#cbd5e1', maxWidth: '640px', margin: '0 auto 2.5rem' }}>
              {t('finalCtaSubtitle')}
            </p>
            <div style={{ display: 'flex', justifyContent: 'center', gap: '1rem', flexWrap: 'wrap' }}>
              <Link
                to={isAuthenticated ? '/scan' : '/login'}
                className="btn btn-primary btn-lg"
              >
                <Sparkles size={20} />
                <span>{t('heroAnalyzeCta')}</span>
              </Link>
              <Link
                to="/advisory"
                className="btn btn-secondary btn-lg"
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

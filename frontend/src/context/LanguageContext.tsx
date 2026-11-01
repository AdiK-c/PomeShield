import React, { createContext, useContext, useState, useEffect } from 'react';

export type Language = 'en' | 'mr';

interface Translations {
  [key: string]: {
    en: string;
    mr: string;
  };
}

export const translations: Translations = {
  // Brand & Header
  appTitle: {
    en: 'PomeShield',
    mr: 'डाळिंब रक्षक',
  },
  appTagline: {
    en: 'Pomegranate Crop Health',
    mr: 'डाळिंब पीक आरोग्य',
  },
  home: { en: 'Home', mr: 'मुख्यपृष्ठ' },
  dashboard: { en: 'Dashboard', mr: 'डॅशबोर्ड' },
  newScan: { en: 'New Scan', mr: 'नवीन स्कॅन' },
  scanHistory: { en: 'Scan History', mr: 'स्कॅन इतिहास' },
  advisoryLibrary: { en: 'Advisory', mr: 'सल्लागार' },
  marketplace: { en: 'Marketplace', mr: 'बाजारपेठ' },
  treatmentRequests: { en: 'Treatment Requests', mr: 'उपचार विनंत्या' },
  myOrders: { en: 'My Orders', mr: 'माझ्या ऑर्डर्स' },
  sellerPortal: { en: 'Seller Portal', mr: 'विक्रेता पोर्टल' },
  adminMarketplace: { en: 'Marketplace Admin', mr: 'बाजारपेठ प्रशासन' },
  expertReview: { en: 'Expert Review', mr: 'तज्ज्ञ पुनरावलोकन' },
  systemHealth: { en: 'System Status', mr: 'प्रणाली स्थिती' },
  login: { en: 'Log In', mr: 'लॉग इन' },
  register: { en: 'Register', mr: 'नोंदणी करा' },
  logout: { en: 'Log Out', mr: 'बाहेर पडा' },
  welcome: { en: 'Welcome', mr: 'स्वागत आहे' },

  // Roles
  roleFarmer: { en: 'Farmer', mr: 'शेतकरी' },
  roleExpert: { en: 'Agricultural Expert', mr: 'कृषी तज्ज्ञ' },
  roleAdmin: { en: 'Administrator', mr: 'प्रशासक' },

  // Statuses
  accepted: { en: 'Accepted Diagnosis', mr: 'स्वीकृत निदान' },
  reviewRequired: { en: 'Expert Review Recommended', mr: 'तज्ज्ञ पुनरावलोकन शिफारसीय' },
  modelsAgreed: { en: 'Consistent Assessment', mr: 'तपासणीत एकमत' },
  modelsDisagreed: { en: 'Discrepancy Flagged', mr: 'तपासणीत विसंगती' },
  severityUnavailable: { en: 'Severity Measurement Unavailable', mr: 'रोग तीव्रता मापन सध्यातरी अनुपलब्ध' },
  severityUnavailableNotice: {
    en: 'Automated pixel-level surface lesion quantification is unavailable on this baseline dataset.',
    mr: 'या संचावर स्वयंचलित पिक्सेल-पातळीवरील रोग तीव्रता मोजणी उपलब्ध नाही (वैज्ञानिक प्रामाणिकतेसाठी सुरक्षित मर्यादा).',
  },

  // Disease Names
  alternaria: { en: 'Alternaria Fruit Spot', mr: 'अल्टरनेरिया फळ ठिपके' },
  anthracnose: { en: 'Anthracnose', mr: 'काळे ठिपके (अँथ्रॅकनोज)' },
  bacterial_blight: { en: 'Bacterial Blight (Telya)', mr: 'तेल्या (बॅक्टेरियल ब्लाइट)' },
  cercospora: { en: 'Cercospora Leaf/Fruit Spot', mr: 'करपा (सर्कोस्पोरा ठिपके)' },
  healthy: { en: 'Healthy Pomegranate', mr: 'निरोगी डाळिंब' },
  healthy_leaf: { en: 'Healthy Pomegranate Foliage', mr: 'निरोगी डाळिंब पान / पालवी' },
  aphid_infestation: { en: 'Pomegranate Aphid Infestation', mr: 'डाळिंबावरील मावा कीड प्रादुर्भाव' },
  leaf_cutting_bee_damage: { en: 'Leaf-Cutting Bee Activity (Beneficial Pollinator)', mr: 'पाने कापणारी मधमाशी (उपयुक्त परागीभवन कीटक)' },
  alternaria_leaf: { en: 'Alternaria Foliar Blight (Unsupported)', mr: 'अल्टरनेरिया पानांवरील करपा (असमर्थित)' },
  anthracnose_leaf: { en: 'Anthracnose Foliar Spot (Unsupported)', mr: 'अँथ्रॅकनोज पानांवरील ठिपके (असमर्थित)' },
  bacterial_blight_leaf: { en: 'Bacterial Blight Foliar Spot (Unsupported)', mr: 'तेल्या पानांवरील ठिपके (असमर्थित)' },
  cercospora_leaf: { en: 'Cercospora Foliar Spot (Unsupported)', mr: 'सार्कोस्पोरा पानांवरील ठिपके (असमर्थित)' },
  uncertain: { en: 'Uncertain / Conflicting Symptoms', mr: 'अनिश्चित / विसंगत लक्षणे' },
  unknown: { en: 'Unindexed Condition', mr: 'अपुष्ट पीक स्थिती' },
  severityManual: { en: 'Manual Agronomist Estimate', mr: 'तज्ज्ञ प्रत्यक्ष अंदाज' },
  severityManualNotice: {
    en: 'Recorded visually by an accredited agronomist. No automated segmentation mask is claimed, and lesion area does not determine disease identity.',
    mr: 'अधिकृत कृषी तज्ज्ञांनी डोळ्यांनी पाहून नोंदवलेला अंदाज. कोणताही संगणकीय पिक्सेल मास्क वापरलेला नाही, आणि बाधित क्षेत्रावरून रोग ठरवला जात नाही.',
  },
  conditionsFavoring: { en: 'Conditions Favoring Disease', mr: 'रोगास अनुकूल हवामान' },

  // Actions
  uploadImage: { en: 'Upload Pomegranate Image', mr: 'डाळिंबाचे छायाचित्र अपलोड करा' },
  dragDropText: { en: 'Drag and drop image here or click to browse', mr: 'येथे छायाचित्र ड्रॅग करा किंवा निवडा' },
  supportedFormats: { en: 'Supported: JPEG, PNG, WebP (Max 10 MB)', mr: 'समर्थित: JPEG, PNG, WebP (कमाल १० MB)' },
  startScan: { en: 'Analyze Image & Detect Disease', mr: 'रोग निदान व विश्लेषण सुरू करा' },
  analyzing: { en: 'Analyzing Image & Evaluating Symptoms...', mr: 'छायाचित्र तपासणी व लक्षण विश्लेषण सुरू आहे...' },
  downloadPdfEn: { en: 'Download Health Bulletin (English PDF)', mr: 'इंग्रजी आरोग्य पत्रिका डाउनलोड करा (PDF)' },
  downloadPdfMr: { en: 'Download Health Bulletin (मराठी PDF)', mr: 'मराठी आरोग्य पत्रिका डाउनलोड करा (PDF)' },
  viewDetails: { en: 'View Detailed Diagnosis', mr: 'सविस्तर निकाल पहा' },

  // Diagnostic Report
  diagnosticSummary: { en: 'Assessment Summary', mr: 'रोग निदान सारांश' },
  predictedClass: { en: 'Possible Disease', mr: 'संभाव्य रोग प्रकार' },
  confidence: { en: 'Prediction Confidence', mr: 'अंदाज विश्वासार्हता' },
  xgboostProbability: { en: 'Prediction Confidence', mr: 'अंदाज विश्वासार्हता' },
  ridgeDecisionMargin: { en: 'Secondary Assessment Score', mr: 'दुय्यम पडताळणी गुण' },
  concordanceStatus: { en: 'Assessment Status', mr: 'तपासणी स्थिती' },
  decisionPolicy: { en: 'Guidance Status', mr: 'मार्गदर्शन स्थिती' },
  originalSample: { en: 'Submitted Field Sample', mr: 'तपासलेला नमुना' },
  gradcamExplain: { en: 'Areas Highlighted for Review', mr: 'तपासणीसाठी अधोरेखित भाग' },
  gradcamDisclaimer: {
    en: 'Highlighted areas show visual patterns that influenced the automated crop assessment. Consult a qualified agricultural expert for confirmation.',
    mr: 'अधोरेखित भाग हे संगणकीय तपासणीतील महत्त्वाचे संशयित भाग दर्शवतात. प्रत्यक्ष उपचारासाठी कृषी तज्ज्ञांचा सल्ला घ्या.',
  },
  symptoms: { en: 'Symptoms', mr: 'रोगाची लक्षणे' },
  preventiveMeasures: { en: 'Preventive Measures', mr: 'प्रतिबंधात्मक उपाय' },
  culturalPractices: { en: 'Cultural & Orchard Practices', mr: 'बागेची मशागत व स्वच्छता' },
  monitoringGuidance: { en: 'Field Monitoring Guidance', mr: 'नियमित पाहणी व मार्गदर्शन' },
  consultExpertGuidance: { en: 'When to Consult an Agronomist', mr: 'कृषी तज्ज्ञांचा सल्ला कधी घ्यावा?' },
  sourceAttribution: { en: 'Scientific Source Reference', mr: 'अधिकृत वैज्ञानिक संदर्भ' },
  expertReviewSection: { en: 'Expert Agronomist Verification', mr: 'कृषी तज्ज्ञ तपासणी व शेरा' },

  // Disclaimers
  statutoryDisclaimer: {
    en: 'Important: This tool provides preliminary crop-health guidance, not a confirmed diagnosis. Consult a qualified agricultural expert before taking treatment or pesticide decisions.',
    mr: 'महत्त्वाची सूचना: हे साधन प्राथमिक पीक-आरोग्य मार्गदर्शन प्रदान करते, अंतिम निदान नाही. कोणतेही उपचार किंवा कीटकनाशक फवारणीचा निर्णय घेण्यापूर्वी कृपया अधिकृत कृषी तज्ज्ञांचा सल्ला घ्या.',
  },

  // Auth
  usernameLabel: { en: 'Username', mr: 'वापरकर्ता नाव' },
  passwordLabel: { en: 'Password', mr: 'पासवर्ड' },
  emailLabel: { en: 'Email Address', mr: 'ईमेल पत्ता' },
  fullNameLabel: { en: 'Full Name', mr: 'पूर्ण नाव' },
  phoneLabel: { en: 'Phone Number (Optional)', mr: 'मोबाईल क्रमांक (पर्यायी)' },
  roleLabel: { en: 'Account Role', mr: 'खात्याचा प्रकार' },
  dontHaveAccount: { en: "Don't have an account? Register here", mr: 'खाते नाही? येथे नोंदणी करा' },
  alreadyHaveAccount: { en: 'Already have an account? Log in here', mr: 'आधीच नोंदणी केली आहे? लॉग इन करा' },

  // Landing Page Storytelling
  heroHeadline: { en: 'See the Signs. Protect the Harvest.', mr: 'लक्षणे वेळीच ओळखा. पीक सुरक्षित ठेवा.' },
  heroSubtitle: {
    en: 'A dedicated crop health and disease guidance system with verified agronomic advisory for pomegranate orchards.',
    mr: 'डाळिंब बागांच्या संरक्षणासाठी प्रमाणित कृषी सल्ला आणि रोग मार्गदर्शन प्रणाली.'
  },
  heroAnalyzeCta: { en: 'Analyze a Leaf', mr: 'पानाचे विश्लेषण करा' },
  heroExploreCta: { en: 'Explore Disease Library', mr: 'रोग ग्रंथालय पहा' },
  interactiveDemoTag: { en: 'Interactive Demonstration', mr: 'थेट प्रात्यक्षिक' },
  demoNotice: { en: 'Demonstration — uses verified sample dataset imagery', mr: 'प्रात्यक्षिक — प्रमाणित नमुना प्रतिमांवर आधारित' },

  problemEyebrow: { en: 'The Orchard Challenge', mr: 'डाळिंब बागेसमोरील आव्हान' },
  problemTitle: { en: 'The Hidden Cost of Delayed Orchard Diagnosis', mr: 'उशिरा रोग निदानाचे दुष्परिणाम' },
  problemSubtitle: {
    en: 'Bacterial Blight (Telya) and fungal pathogens spread rapidly through orchard foliage before fruit cracking appears. Early visual screening stops 60%–80% yield destruction.',
    mr: 'फळांवर तडे जाण्यापूर्वी पानांवर तेलकट डाग व बुरशीचे संक्रमण वेगाने पसरते. सुरुवातीच्या टप्प्यात अचूक निदानामुळे ६०% ते ८०% नुकसान टाळता येते.'
  },

  howItWorksEyebrow: { en: 'Workflow Pipeline', mr: 'कार्यपद्धती' },
  howItWorksTitle: { en: 'From Field Capture to Advisory Guidance', mr: 'शेतातील छायाचित्रापासून कृषी सल्ल्यापर्यंत' },
  step1Title: { en: '1. High-Resolution Field Capture', mr: '१. शेतातील छायाचित्र संकलन' },
  step1Desc: { en: 'Farmer captures or uploads a close-up photo of the symptomatic pomegranate leaf or fruit.', mr: 'शेतकरी संशयित डाळिंब पानाचे किंवा फळाचे स्पष्ट छायाचित्र अपलोड करतात.' },
  step2Title: { en: '2. Detailed Image Screening', mr: '२. सखोल छायाचित्र विश्लेषण' },
  step2Desc: { en: 'Visual screening examines leaf venation, discoloration, and lesion symptoms.', mr: 'पानावरील डाग, रंगबदल आणि रोगाच्या लक्षणांचे बारकाईने विश्लेषण केले जाते.' },
  step3Title: { en: '3. Multi-Check Verification', mr: '३. बहुस्तरीय तपासणी' },
  step3Desc: { en: 'The system cross-checks multiple indicators. If symptoms are ambiguous, expert review is recommended.', mr: 'अंदाजाची पडताळणी केली जाते. अनिश्चितता असल्यास कृषी तज्ज्ञांचा सल्ला शिफारस केला जातो.' },
  step4Title: { en: '4. ICAR-NRCP Advisory & Bulletins', mr: '४. अधिकृत कृषी सल्ला व आरोग्य पत्रिका' },
  step4Desc: { en: 'Receive verified cultural and organic management recommendations, plus an official downloadable PDF bulletin.', mr: 'भा.कृ.अनु.प. सोलापूर प्रमाणित उपाययोजना व डाउनलोड करण्यायोग्य अधिकृत आरोग्य पत्रिका प्राप्त करा.' },

  techEyebrow: { en: 'Crop Health Framework', mr: 'पीक संरक्षण पद्धती' },
  techTitle: { en: 'Automated Screening & Agricultural Transparency', mr: 'स्वयंचलित तपासणी आणि पारदर्शक मार्गदर्शन' },
  techDisclaimer: {
    en: 'Notice: This screening system evaluates uploaded images against verified reference disease patterns. Automated lesion severity quantification is marked unavailable without pixel-level ground truth. Always verify symptoms with an agronomist.',
    mr: 'सूचना: ही तपासणी प्रणाली प्रमाणित संदर्भ नमुन्यांच्या आधारे रोगाच्या लक्षणांची पडताळणी करते. उपचारांपूर्वी नेहमी कृषी तज्ज्ञांशी संपर्क साधा.'
  },

  simulatorEyebrow: { en: 'Try It Live', mr: 'थेट अनुभव घ्या' },
  simulatorTitle: { en: 'Interactive Diagnostic Demonstration', mr: 'थेट रोग निदान प्रात्यक्षिक' },
  simulatorDesc: { en: 'Test real verified samples from our research dataset to preview the screening workflow in real time.', mr: 'आमच्या संशोधन संचातील नमुने निवडून थेट संगणकीय तपासणीचा अनुभव घ्या.' },
  runSimulation: { en: 'Run Diagnostic Simulation', mr: 'रोग निदान चाचणी सुरू करा' },
  toggleGradCam: { en: 'Toggle Highlighted Regions', mr: 'अधोरेखित भाग दाखवा/लपवा' },
  rawView: { en: 'Original Image', mr: 'मूळ छायाचित्र' },
  heatmapView: { en: 'Image Highlight', mr: 'अधोरेखित भाग' },

  reportsEyebrow: { en: 'Actionable Guidance', mr: 'कृषी मार्गदर्शन' },
  reportsTitle: { en: 'Grounded ICAR-NRCP Advisory & Bulletins', mr: 'प्रमाणित कृषी सल्ला व आरोग्य पत्रिका' },
  reportsDesc: { en: 'Every diagnosis is paired with scientifically validated cultural, organic, and monitoring practices sourced from the ICAR-National Research Centre on Pomegranate (Solapur), available in English and Marathi.', mr: 'प्रत्येक निदानासोबत राष्ट्रीय डाळिंब संशोधन केंद्र (भा.कृ.अनु.प. सोलापूर) प्रमाणित उपाययोजना मराठी आणि इंग्रजीत उपलब्ध आहेत.' },

  finalCtaTitle: { en: 'See the Signs Before Disease Destroys the Harvest', mr: 'रोग वाढण्यापूर्वीच वेळीच उपाययोजना करा' },
  finalCtaSubtitle: { en: 'Join pomegranate growers and agricultural experts using reliable crop health screening.', mr: 'पारदर्शक आणि विश्वासार्ह डाळिंब रोग मार्गदर्शन प्रणालीचा वापर करा.' },

  // Profile Page
  myProfile: { en: 'Farmer Profile', mr: 'शेतकरी प्रोफाइल' },
  profileSub: {
    en: 'Manage your personal details, pomegranate orchard specifications, and account security',
    mr: 'तुमची वैयक्तिक माहिती, डाळिंब बाग तपशील आणि खाते सुरक्षा व्यवस्थापित करा',
  },
  personalInfo: { en: 'Personal Information', mr: 'वैयक्तिक माहिती' },
  farmDetails: { en: 'Pomegranate Orchard Specifications', mr: 'डाळिंब बाग व शेती तपशील' },
  security: { en: 'Account Security & Password', mr: 'खाते सुरक्षा आणि पासवर्ड' },
  fullName: { en: 'Full Name', mr: 'पूर्ण नाव' },
  username: { en: 'Username', mr: 'वापरकर्ता नाव' },
  email: { en: 'Email Address', mr: 'ईमेल पत्ता' },
  phoneNumber: { en: 'Phone Number', mr: 'फोन नंबर' },
  preferredLanguage: { en: 'Preferred Language', mr: 'पसंतीची भाषा' },
  farmLocation: { en: 'Farm Location (District / Taluka)', mr: 'बागेचे ठिकाण (जिल्हा / तालुका)' },
  orchardSize: { en: 'Orchard Size (Acres)', mr: 'बागेचे क्षेत्र (एकर)' },
  variety: { en: 'Pomegranate Variety', mr: 'डाळिंबाची जात' },
  plantationAge: { en: 'Plantation Age (Years)', mr: 'झाडांचे वय (वर्षे)' },
  irrigationType: { en: 'Irrigation System', mr: 'सिंचन पद्धती' },
  currentPassword: { en: 'Current Password', mr: 'सध्याचा पासवर्ड' },
  newPassword: { en: 'New Password', mr: 'नवीन पासवर्ड' },
  confirmPassword: { en: 'Confirm New Password', mr: 'नवीन पासवर्डची पुष्टी करा' },
  saveChanges: { en: 'Save Changes', mr: 'बदल जतन करा' },
  saving: { en: 'Saving...', mr: 'जतन करत आहे...' },
  changePasswordBtn: { en: 'Update Password', mr: 'पासवर्ड बदला' },
  profileUpdated: { en: 'Profile updated successfully!', mr: 'प्रोफाइल यशस्वीरित्या अद्ययावत केली!' },
  passwordChanged: { en: 'Password updated successfully!', mr: 'पासवर्ड यशस्वीरित्या बदलला!' },
  farmSaved: { en: 'Farm specifications saved to local profile cache!', mr: 'शेती तपशील प्रोफाइलमध्ये जतन झाले!' },
  passwordMismatch: { en: 'New passwords do not match', mr: 'नवीन पासवर्ड जुळत नाहीत' },
  passwordTooShort: { en: 'New password must be at least 8 characters with upper, lower, and digit', mr: 'नवीन पासवर्ड किमान ८ अक्षरांचा असावा (मोठे, लहान अक्षर व अंक)' },
  statsOverview: { en: 'Orchard Health & Activity Summary', mr: 'बाग आरोग्य आणि क्रियाकलाप सारांश' },
  totalScans: { en: 'Total Health Scans', mr: 'एकूण आरोग्य तपासण्या' },
  activeRequests: { en: 'Treatment Requests', mr: 'उपचार विनंत्या' },
  orderCount: { en: 'Marketplace Orders', mr: 'खरेदी ऑर्डर्स' },
  memberSince: { en: 'Member Since', mr: 'सदस्यता दिनांक' },

  // Notification System
  notificationsTitle: { en: 'Notifications', mr: 'सूचना' },
  markAllAsRead: { en: 'Mark all as read', mr: 'सर्व वाचलेले म्हणून चिन्हांकित करा' },
  noNotifications: { en: 'No notifications yet', mr: 'अद्याप कोणत्याही सूचना नाहीत' },
  unreadOnly: { en: 'Unread only', mr: 'फक्त न वाचलेले' },
  allCategories: { en: 'All Categories', mr: 'सर्व श्रेणी' },
  scanResults: { en: 'Scan Results', mr: 'तपासणी निकाल' },
  diseaseAlerts: { en: 'Disease Alerts', mr: 'रोग चेतावणी' },
  expertReviews: { en: 'Expert Reviews', mr: 'तज्ज्ञ पुनरावलोकन' },
  treatmentsCat: { en: 'Treatments', mr: 'उपचार' },
  marketplaceCat: { en: 'Marketplace', mr: 'मार्केटप्लेस' },
  ordersCat: { en: 'Orders', mr: 'ऑर्डर्स' },
  paymentsCat: { en: 'Payments', mr: 'पेमेंट्स' },
  accountCat: { en: 'Account', mr: 'खाते' },
  securityCat: { en: 'Security', mr: 'सुरक्षा' },
  systemCat: { en: 'System', mr: 'सिस्टम' },
  notificationPreferences: { en: 'Notification Preferences', mr: 'सूचना प्राधान्ये' },
  channelPreferences: { en: 'Delivery Channels', mr: 'वितरण माध्यमे' },
  inAppChannel: { en: 'In-App Alerts', mr: 'अ‍ॅपमधील सूचना' },
  emailChannel: { en: 'Email Notifications', mr: 'ईमेल सूचना' },
  smsChannel: { en: 'SMS Alerts', mr: 'एसएमएस सूचना' },
  pushChannel: { en: 'Browser Push Alerts', mr: 'ब्राउझर पुश सूचना' },
  categoryPreferences: { en: 'Alert Types', mr: 'सूचना प्रकार' },
  scanAlertsPref: { en: 'Diagnostic & Disease Alerts', mr: 'तपासणी व रोग चेतावणी' },
  treatmentAlertsPref: { en: 'Treatment & Quotation Updates', mr: 'उपचार व कोटेशन अद्यतने' },
  orderAlertsPref: { en: 'Order & Shipment Tracking', mr: 'ऑर्डर व शिपमेंट ट्रॅकिंग' },
  paymentAlertsPref: { en: 'Payment & Receipt Receipts', mr: 'पेमेंट व पावती नोंदी' },
  systemAlertsPref: { en: 'Security & System Notices', mr: 'सुरक्षा व सिस्टम सूचना' },
  viewAllNotifications: { en: 'View All Notifications', mr: 'सर्व सूचना पहा' },
  preferencesSaved: { en: 'Notification preferences updated successfully!', mr: 'सूचना प्राधान्ये यशस्वीरित्या जतन केली!' },
  markRead: { en: 'Mark as read', mr: 'वाचलेले म्हणून चिन्हांकित करा' },
  notificationsSubtitle: { en: 'Stay updated with disease alerts, orders, expert opinions, and security notices.', mr: 'रोग चेतावणी, ऑर्डर्स, तज्ज्ञ अभिप्राय आणि सुरक्षा सूचनांशी अद्ययावत रहा.' },

  // Phase 4 Marketplace Enhancements
  cart: { en: 'Cart', mr: 'खरेदी टोपली' },
  addToCart: { en: 'Add to Cart', mr: 'टोपलीत जोडा' },
  inCart: { en: 'In Cart', mr: 'टोपलीत जोडले' },
  cartEmpty: { en: 'Your cart is empty', mr: 'तुमची टोपली रिकामी आहे' },
  cartSummary: { en: 'Cart Summary', mr: 'टोपली सारांश' },
  checkoutOrder: { en: 'Proceed to Checkout', mr: 'खरेदी पूर्ण करा' },
  clearCart: { en: 'Clear Cart', mr: 'टोपली रिकामी करा' },
  subtotal: { en: 'Subtotal', mr: 'एकूण रक्कम' },
  estimatedTax: { en: 'Estimated GST (CGST+SGST/IGST)', mr: 'अंदाजित जीएसटी' },
  cancelOrder: { en: 'Cancel Order', mr: 'ऑर्डर रद्द करा' },
  cancelOrderConfirm: { en: 'Are you sure you want to cancel this order?', mr: 'तुम्हाला ही ऑर्डर नक्की रद्द करायची आहे का?' },
  cancellationReason: { en: 'Cancellation Reason', mr: 'रद्द करण्याचे कारण' },
  orderCancelledSuccess: { en: 'Order cancelled successfully and inventory released.', mr: 'ऑर्डर यशस्वीरित्या रद्द झाली आणि स्टॉक पुन्हा उपलब्ध झाला.' },
  trackingNumber: { en: 'Tracking Number', mr: 'ट्रॅकिंग क्रमांक' },
  deliveryDetails: { en: 'Delivery & Shipping Details', mr: 'वितरण तपशील' },
  sellerDashboard: { en: 'Seller Dashboard', mr: 'विक्रेता डॅशबोर्ड' },
  totalProducts: { en: 'Total Products', mr: 'एकूण उत्पादने' },
  activeProducts: { en: 'Active Products', mr: 'सक्रिय उत्पादने' },
  outOfStock: { en: 'Out of Stock', mr: 'स्टॉक संपला' },
  totalRevenue: { en: 'Total Revenue', mr: 'एकूण उत्पन्न' },
  recentOrders: { en: 'Recent Orders', mr: 'नुकत्याच आलेल्या ऑर्डर्स' },
  productModeration: { en: 'Product Moderation', mr: 'उत्पादन नियंत्रण' },
  activateProduct: { en: 'Activate Product', mr: 'उत्पादन सक्रिय करा' },
  deactivateProduct: { en: 'Deactivate Product', mr: 'उत्पादन निष्क्रिय करा' },
  safetyInstructions: { en: 'Safety Instructions & Toxicology', mr: 'सुरक्षा सूचना आणि विषविज्ञान' },
  toxicologyClassification: { en: 'Toxicity Classification', mr: 'विषारीपणा वर्ग' },
  antidoteNotice: { en: 'Antidote Statement', mr: 'विषबाधा उपाय' },

  // Phase 5 Razorpay Payment Integration
  payOnline: { en: 'Pay Online (Razorpay)', mr: 'ऑनलाइन पैसे द्या (Razorpay)' },
  payWithRazorpay: { en: 'Pay with Razorpay', mr: 'Razorpay द्वारे पैसे द्या' },
  paymentHistory: { en: 'Payment History', mr: 'पेमेंट इतिहास' },
  paymentsAndGateway: { en: 'Payments & Gateway', mr: 'पेमेंट आणि गेटवे' },
  paymentStatus: { en: 'Payment Status', mr: 'पेमेंट स्थिती' },
  initiatingPayment: { en: 'Initiating Razorpay payment...', mr: 'Razorpay पेमेंट सुरू करत आहे...' },
  paymentSuccessTitle: { en: 'Payment Verified & Confirmed', mr: 'पेमेंट यशस्वीरित्या पडताळले गेले' },
  paymentSuccessMsg: { en: 'Your payment was successfully verified with Razorpay. Order status updated to PAID.', mr: 'तुमचे पेमेंट Razorpay सह यशस्वीरित्या पडताळले गेले. ऑर्डर स्थिती PAID झाली आहे.' },
  paymentFailedTitle: { en: 'Payment Failed', mr: 'पेमेंट अयशस्वी झाले' },
  paymentFailedMsg: { en: 'Online payment could not be completed. You can safely retry payment.', mr: 'ऑनलाइन पेमेंट पूर्ण होऊ शकले नाही. तुम्ही पुन्हा सुरक्षितपणे प्रयत्न करू शकता.' },
  retryPayment: { en: 'Retry Payment', mr: 'पुन्हा पेमेंट करा' },
  transactionReference: { en: 'Transaction Reference', mr: 'व्यवहार संदर्भ' },
  gatewayOrderId: { en: 'Gateway Order ID', mr: 'गेटवे ऑर्डर आयडी' },
  gatewayPaymentId: { en: 'Gateway Payment ID', mr: 'गेटवे पेमेंट आयडी' },
  signatureVerified: { en: 'Signature Verified', mr: 'स्वाक्षरी पडताळली' },
  capturedRevenue: { en: 'Total Captured Revenue', mr: 'एकूण वसूल महसूल' },
  pendingPayments: { en: 'Pending Payments', mr: 'प्रलंबित पेमेंट्स' },
  failedPayments: { en: 'Failed Payments', mr: 'अयशस्वी पेमेंट्स' },
  refundedAmount: { en: 'Total Refunded', mr: 'एकूण परतावा' },
  issueRefund: { en: 'Issue Refund', mr: 'परतावा जारी करा' },
  refundAmountPaise: { en: 'Refund Amount (₹)', mr: 'परतावा रक्कम (₹)' },
  refundReason: { en: 'Refund Reason', mr: 'परतावा कारण' },
  confirmRefund: { en: 'Confirm Refund', mr: 'परताव्याची पुष्टी करा' },
};

interface LanguageContextType {
  language: Language;
  setLanguage: (lang: Language) => void;
  t: (key: string) => string;
}

const LanguageContext = createContext<LanguageContextType | undefined>(undefined);

export const LanguageProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [language, setLanguageState] = useState<Language>(() => {
    const saved = localStorage.getItem('pome_lang');
    return saved === 'mr' ? 'mr' : 'en';
  });

  const setLanguage = (lang: Language) => {
    setLanguageState(lang);
    localStorage.setItem('pome_lang', lang);
  };

  const t = (key: string): string => {
    if (translations[key] && translations[key][language]) {
      return translations[key][language];
    }
    return key;
  };

  useEffect(() => {
    document.documentElement.lang = language;
  }, [language]);

  return (
    <LanguageContext.Provider value={{ language, setLanguage, t }}>
      {children}
    </LanguageContext.Provider>
  );
};

export const useLanguage = (): LanguageContextType => {
  const context = useContext(LanguageContext);
  if (!context) {
    throw new Error('useLanguage must be used within a LanguageProvider');
  }
  return context;
};

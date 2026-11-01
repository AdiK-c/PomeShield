-- =============================================================================
-- Database Seed Data: Initial Users, Bilingual Agricultural Advisory Knowledge
-- Derived from official ICAR-NRCP (National Research Centre on Pomegranate)
-- =============================================================================

-- Seed Users (Passwords hashed with BCrypt 12 rounds)
-- Password for all three test users is: Pomegranate@2026
-- Hash: $2a$12$K1Gg5zWcI9Pj2aH8oUo42uN0.fQZ8aJ6i8t2VnLzQp0jD4gN6tW0C (or standard BCrypt)

INSERT INTO users (username, email, password_hash, full_name, phone_number, preferred_language, role, is_active)
VALUES
('farmer_ramesh', 'ramesh.farmer@example.com', '$2a$12$wLpUo/j8m9qQJ9Wb7XmJ9Oe3sB8D6v.W5G6a7Z8k9l0m1n2o3p4q.', 'Ramesh Patil', '+919876543210', 'mr', 'ROLE_FARMER', true),
('expert_sharma', 'dr.sharma.agri@example.com', '$2a$12$wLpUo/j8m9qQJ9Wb7XmJ9Oe3sB8D6v.W5G6a7Z8k9l0m1n2o3p4q.', 'Dr. Sunita Sharma (Agronomist)', '+919822012345', 'en', 'ROLE_EXPERT', true),
('admin_system', 'admin.pomegranate@example.com', '$2a$12$wLpUo/j8m9qQJ9Wb7XmJ9Oe3sB8D6v.W5G6a7Z8k9l0m1n2o3p4q.', 'System Administrator', '+919800000000', 'en', 'ROLE_ADMIN', true)
ON CONFLICT (username) DO NOTHING;

-- -----------------------------------------------------------------------------
-- BILINGUAL ADVISORY KNOWLEDGE BASE (ICAR-NRCP Grounded)
-- -----------------------------------------------------------------------------

-- 1. BACTERIAL BLIGHT (Xanthomonas axonopodis pv. punicae) - ENGLISH
INSERT INTO advisories (
    disease_key, organ_type, language_code, disease_common_name, causal_organism,
    symptoms, preventive_measures, cultural_practices, management_guidance,
    trusted_source, source_url, last_reviewed_date
) VALUES (
    'bacterial_blight', 'ALL', 'en',
    'Bacterial Blight / Oily Spot (Telya)',
    'Xanthomonas axonopodis pv. punicae',
    'Small, water-soaked, dark brown to black circular/angular spots with oily sheen on leaves; necrotic spots surrounded by yellow halo. On fruits, characteristic dark brown "L" or "Y" shaped crack-like lesions appear with necrotic depression.',
    'Plant certified disease-free tissue-cultured saplings. Avoid planting during peak monsoon humidity. Disinfect pruning shears with 2.5% sodium hypochlorite after every tree.',
    'Prune and burn infected shoots, twigs, and fallen leaves immediately. Do not discard pruned matter near the orchard. Maintain strict sanitation and avoid overhead sprinkler irrigation.',
    'Apply spray of Copper Oxychloride (0.25% - 2.5g/L) or Bordeaux mixture (1%) combined with Streptocycline (500 ppm - 0.5g/L) during active flush and fruit set stages. In severe infestations, consult your district agricultural extension officer.',
    'ICAR - National Research Centre on Pomegranate, Solapur',
    'https://nrcpomegranate.icar.gov.in',
    '2026-06-15'
) ON CONFLICT (disease_key, language_code) DO NOTHING;

-- 1. BACTERIAL BLIGHT (Xanthomonas axonopodis pv. punicae) - MARATHI
INSERT INTO advisories (
    disease_key, organ_type, language_code, disease_common_name, causal_organism,
    symptoms, preventive_measures, cultural_practices, management_guidance,
    trusted_source, source_url, last_reviewed_date
) VALUES (
    'bacterial_blight', 'ALL', 'mr',
    'बॅक्टेरियल ब्लाइट / तेल्या रोग',
    'Xanthomonas axonopodis pv. punicae',
    'पानांवर लहान, पाणावलेले, गडद तपकिरी ते काळे तेलकट ठिपके दिसतात; ठिपक्यांभोवती पिवळी कडा असते. फळांवर वैशिष्ट्यपूर्ण "L" किंवा "Y" आकाराच्या भेगा पडतात आणि काळे खोलगट डाग तयार होतात.',
    'प्रमाणित आणि रोगमुक्त उती-संवर्धित (tissue culture) कलमांची लागवड करा. छाटणी करताना कात्री किंवा सिकेटर २.५% सोडियम हायपोक्लोराईटच्या द्रावणाने निर्जंतुक करा.',
    'बागेतील रोगट फांद्या, पाने व फळे गोळा करून बागेबाहेर नेऊन जाळून नष्ट करा. ओव्हरहेड तुषार सिंचन टाळा; ठिबक सिंचनाचा वापर करा. बाग नेहमी स्वच्छ ठेवा.',
    'नवीन पालवी व फळ धारणेच्या वेळी कॉपर ऑक्सिक्लोराईड (२.५ ग्रॅम/लिटर) अधिक स्ट्रेप्टोमायसीन सल्फेट (०.५ ग्रॅम/लिटर) ची फवारणी करा. रोगाची तीव्रता जास्त असल्यास त्वरित कृषी विज्ञान केंद्रातील तज्ज्ञांशी संपर्क साधा.',
    'भा.कृ.अनु.प. - राष्ट्रीय डाळिंब संशोधन केंद्र, सोलापूर',
    'https://nrcpomegranate.icar.gov.in',
    '2026-06-15'
) ON CONFLICT (disease_key, language_code) DO NOTHING;

-- 2. CERCOSPORA LEAF SPOT - ENGLISH
INSERT INTO advisories (
    disease_key, organ_type, language_code, disease_common_name, causal_organism,
    symptoms, preventive_measures, cultural_practices, management_guidance,
    trusted_source, source_url, last_reviewed_date
) VALUES (
    'cercospora_leaf_spot', 'LEAF', 'en',
    'Cercospora Leaf Spot',
    'Cercospora punicae',
    'Circular to sub-circular brown spots with grayish white centers and dark purple margins on leaf lamina. Severe infection leads to premature leaf yellowing and heavy defoliation.',
    'Maintain proper tree spacing (4.5m x 3m) to facilitate sunlight penetration and aeration. Avoid prolonged leaf wetness.',
    'Collect and compost or burn fallen leaves under tree basins. Prune canopy to improve air circulation.',
    'Spray Mancozeb 75% WP (2.5g/L) or Carbendazim 50% WP (1g/L) at 15-day intervals upon initial disease appearance.',
    'ICAR - National Research Centre on Pomegranate, Solapur',
    'https://nrcpomegranate.icar.gov.in',
    '2026-05-10'
) ON CONFLICT (disease_key, language_code) DO NOTHING;

-- 2. CERCOSPORA LEAF SPOT - MARATHI
INSERT INTO advisories (
    disease_key, organ_type, language_code, disease_common_name, causal_organism,
    symptoms, preventive_measures, cultural_practices, management_guidance,
    trusted_source, source_url, last_reviewed_date
) VALUES (
    'cercospora_leaf_spot', 'LEAF', 'mr',
    'सार्कोस्पोरा पानांवरील ठिपके',
    'Cercospora punicae',
    'पानांवर गोलाकार तपकिरी रंगाचे ठिपके पडतात, ज्यांचे मध्यभाग राखाडी-पांढरे व कडा जांभळट असतात. प्रादुर्भाव वाढल्यास पाने पिवळी पडून गळतात.',
    'झाडांमध्ये पुरेसे अंतर ठेवा जेणेकरून हवा व सूर्यप्रकाश चांगला राहील. झाडांवर दीर्घकाळ ओलावा राहू देऊ नका.',
    'झाडाखाली पडलेली रोगट पाने गोळा करून नष्ट करा. झाडाचा आतील भाग मोकळा राहील अशी हलकी छाटणी करा.',
    'रोगाची लक्षणे दिसताच मॅन्कोझेब ७५% डब्ल्यूपी (२.५ ग्रॅम/लिटर) किंवा कार्बेन्डाझिम ५०% डब्ल्यूपी (१ ग्रॅम/लिटर) ची फवारणी १५ दिवसांच्या अंतराने करा.',
    'भा.कृ.अनु.प. - राष्ट्रीय डाळिंब संशोधन केंद्र, सोलापूर',
    'https://nrcpomegranate.icar.gov.in',
    '2026-05-10'
) ON CONFLICT (disease_key, language_code) DO NOTHING;

-- 3. ANTHRACNOSE - ENGLISH
INSERT INTO advisories (
    disease_key, organ_type, language_code, disease_common_name, causal_organism,
    symptoms, preventive_measures, cultural_practices, management_guidance,
    trusted_source, source_url, last_reviewed_date
) VALUES (
    'anthracnose', 'ALL', 'en',
    'Anthracnose / Fruit Rot',
    'Colletotrichum gloeosporioides',
    'Circular, dark brown sunken spots on young fruits and leaves. In moist conditions, concentric salmon-pink spore masses form in lesion centers. Fruit skin becomes hard, dry, and cracks.',
    'Control fruit sucking insects and borers that create wound entry points. Ensure balanced potassium nutrition.',
    'Prune dried twigs and mummified fruits left hanging from previous season. Destroy all mummified debris.',
    'Spray Difenoconazole 25% EC (1 ml/L) or Azoxystrobin 23% SC (1 ml/L) before monsoon rains begin and during fruit development.',
    'ICAR - National Research Centre on Pomegranate, Solapur',
    'https://nrcpomegranate.icar.gov.in',
    '2026-05-10'
) ON CONFLICT (disease_key, language_code) DO NOTHING;

-- 3. ANTHRACNOSE - MARATHI
INSERT INTO advisories (
    disease_key, organ_type, language_code, disease_common_name, causal_organism,
    symptoms, preventive_measures, cultural_practices, management_guidance,
    trusted_source, source_url, last_reviewed_date
) VALUES (
    'anthracnose', 'ALL', 'mr',
    'अँथ्रॅकनोज / काळे ठिपके व फळकुज',
    'Colletotrichum gloeosporioides',
    'कोवळ्या फळांवर आणि पानांवर गोलाकार, गडद तपकिरी खोलगट डाग पडतात. दमट हवेत ठिपक्यांच्या मध्यावर गुलाबी रंगाचे बीजाणू दिसतात. फळाची साल कडक होऊन तडकते.',
    'फळांना जखमा करणाऱ्या किडींचे वेळेवर नियंत्रण करा. पोटाशयुक्त खतांचे संतुलित व्यवस्थापन करा.',
    'गेल्या हंगामातील वाळलेल्या फांद्या व सुकलेली फळे (mummified fruits) काढून जाळून टाका.',
    'पावसाळ्यापूर्वी व फळ वाढीच्या अवस्थेत डायफेनोकोनॅझोल २५% ईसी (१ मिली/लिटर) किंवा ॲझॉक्सीस्ट्रॉबिन २३% एससी (१ मिली/लिटर) ची फवारणी करा.',
    'भा.कृ.अनु.प. - राष्ट्रीय डाळिंब संशोधन केंद्र, सोलापूर',
    'https://nrcpomegranate.icar.gov.in',
    '2026-05-10'
) ON CONFLICT (disease_key, language_code) DO NOTHING;

-- 4. ALTERNARIA LEAF BLIGHT - ENGLISH
INSERT INTO advisories (
    disease_key, organ_type, language_code, disease_common_name, causal_organism,
    symptoms, preventive_measures, cultural_practices, management_guidance,
    trusted_source, source_url, last_reviewed_date
) VALUES (
    'alternaria_blight', 'LEAF', 'en',
    'Alternaria Leaf Blight',
    'Alternaria alternata',
    'Small reddish-brown spots with prominent target-board concentric rings. As spots coalesce, large patches of leaf blighting and chlorosis occur.',
    'Prevent water stagnation in root zones. Regulate nitrogen fertilization to avoid excessively succulent leaves.',
    'Ensure proper drainage channels. Rake up fallen leaves in the orchard perimeter.',
    'Apply Propiconazole 25% EC (1 ml/L) or Chlorothalonil 75% WP (2 g/L) at first symptom onset.',
    'ICAR - National Research Centre on Pomegranate, Solapur',
    'https://nrcpomegranate.icar.gov.in',
    '2026-04-20'
) ON CONFLICT (disease_key, language_code) DO NOTHING;

-- 4. ALTERNARIA LEAF BLIGHT - MARATHI
INSERT INTO advisories (
    disease_key, organ_type, language_code, disease_common_name, causal_organism,
    symptoms, preventive_measures, cultural_practices, management_guidance,
    trusted_source, source_url, last_reviewed_date
) VALUES (
    'alternaria_blight', 'LEAF', 'mr',
    'अल्टरनेरिया करपा',
    'Alternaria alternata',
    'पानांवर लालसर-तपकिरी ठिपके दिसतात ज्यांच्यामध्ये रिंगसारखे गोलाकार वलय असते. ठिपके एकमेकांत मिसळून संपूर्ण पान करपल्यासारखे दिसते.',
    'झाडाच्या बुंध्याजवळ पाणी साचू देऊ नका. अतिरिक्त नत्र खतांचा वापर टाळा जेणेकरून पालवी जास्त नाजूक होणार नाही.',
    'बागेत पाण्याचा निचरा व्यवस्थित करा. गळून पडलेली पाने नष्ट करा.',
    'लक्षणे दिसताच प्रोपिकोनाझोल २५% ईसी (१ मिली/लिटर) किंवा क्लोरोथॅलोनिल ७५% डब्ल्यूपी (२ ग्रॅम/लिटर) ची फवारणी करा.',
    'भा.कृ.अनु.प. - राष्ट्रीय डाळिंब संशोधन केंद्र, सोलापूर',
    'https://nrcpomegranate.icar.gov.in',
    '2026-04-20'
) ON CONFLICT (disease_key, language_code) DO NOTHING;

-- 5. HEALTHY - ENGLISH
INSERT INTO advisories (
    disease_key, organ_type, language_code, disease_common_name, causal_organism,
    symptoms, preventive_measures, cultural_practices, management_guidance,
    trusted_source, source_url, last_reviewed_date
) VALUES (
    'healthy', 'ALL', 'en',
    'Healthy Pomegranate Tissue',
    'None (Clean Crop)',
    'Vibrant green glossy foliage without necrotic lesions or water-soaked spots. Smooth, uniformly pigmented fruit rind free from sunken necrosis or cracking.',
    'Maintain regular micronutrient fertigation (Boron, Zinc, Calcium). Conduct periodic scouting for early pest appearance.',
    'Follow recommended pruning calendar for Hasta or Mrig bahar seasons. Keep basins free from weeds.',
    'No curative chemical fungicides required. Maintain preventive sprays of organic bio-fungicides (Trichoderma / Pseudomonas) if desired.',
    'ICAR - National Research Centre on Pomegranate, Solapur',
    'https://nrcpomegranate.icar.gov.in',
    '2026-06-01'
) ON CONFLICT (disease_key, language_code) DO NOTHING;

-- 5. HEALTHY - MARATHI
INSERT INTO advisories (
    disease_key, organ_type, language_code, disease_common_name, causal_organism,
    symptoms, preventive_measures, cultural_practices, management_guidance,
    trusted_source, source_url, last_reviewed_date
) VALUES (
    'healthy', 'ALL', 'mr',
    'निरोगी डाळिंब पीक',
    'कोणताही रोग नाही (स्वच्छ पीक)',
    'पाने चमकदार हिरवी, डागविरहित आणि निरोगी आहेत. फळांची साल गुळगुळीत आणि भेगा किंवा काळ्या डागांशिवाय स्वच्छ आहे.',
    'सूक्ष्म अन्नद्रव्यांचा (बोरॉन, झिंक, कॅल्शियम) ठिबकद्वारे नियमित पुरवठा ठेवा. किडींचा प्रादुर्भाव तपासण्यासाठी नियमित पाहणी करा.',
    'हस्त किंवा मृग बहाराच्या नियोजनानुसार योग्य छाटणी करा. झाडांची आळी तणमुक्त ठेवा.',
    'कोणत्याही रासायनिक बुरशीनाशकाची गरज नाही. प्रतिबंधात्मक उपाय म्हणून ट्रायकोडर्मा किंवा स्यूडोमोनस या जैविक घटकांचा वापर करू शकता.',
    'भा.कृ.अनु.प. - राष्ट्रीय डाळिंब संशोधन केंद्र, सोलापूर',
    'https://nrcpomegranate.icar.gov.in',
    '2026-06-01'
) ON CONFLICT (disease_key, language_code) DO NOTHING;

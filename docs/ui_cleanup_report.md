# PomeShield — UI Cleanup & Farmer-Friendly Product Verification Report

**Project:** PomeShield — Pomegranate Crop Health & Advisory<br>
**Date:** October 28, 2026<br>
**Audience:** Farmers, Agronomists, Agricultural Extension Officers, and Evaluation Committee<br>

---

## Executive Summary

The user interface of PomeShield has been audited and cleaned to establish a professional, calm, farmer-friendly agricultural web application. All developer-facing terminology, unwanted "AI" branding, raw model names (MobileNetV2, XGBoost, RidgeClassifier), and promotional/decorative badges have been removed from user-facing screens and replaced with clear, understandable agricultural labels.

Under the hood, all robust backend pipelines, PostgreSQL data models, uncertainty gating, expert review triage, and bilingual PDF report generation remain 100% functional and intact.

---

## 1. User-Facing Labels Removed or Rewritten

| Previous Developer / Technical Label | Rewritten Farmer-Friendly Label | Context & User Placement |
| :--- | :--- | :--- |
| **"PomeShield AI"** | **"PomeShield"** | Header logo, title tags, metadata, hero heading, and footer branding |
| **"V1.0"** / **"v1.0"** | *Removed* | Product header and landing navigation |
| **"Pomegranate Disease Detection & Advisory"** | **"Pomegranate Crop Health"** | Subtitle in top header, browser document title |
| **"BILINGUAL I18N"** | *Removed* | Marketing badge in footer |
| **"OPENPDF BULLETINS"** | *Removed* | Marketing badge in footer |
| **"Predicted Class"** | **"Possible Disease"** (`संभाव्य रोग प्रकार`) | Scan results card, scan history table, expert queue |
| **"Confidence"** (unqualified) | **"Prediction Confidence"** (`अंदाज विश्वासार्हता`) | Used only where a genuine model probability is available |
| **"Expert Review Required"** | **"Expert Review Recommended"** (`तज्ज्ञ पुनरावलोकन शिफारसीय`) | Ambiguous scan results, advisory banners, triage notices |
| **"Grad-CAM Saliency"** | **"Areas Highlighted for Review"** / **"Image Highlight"** (`तपासणीसाठी अधोरेखित भाग`) | Visual explanation cards, heatmap overlay button |
| **"Classifier Metrics & Concordance"** | **"Assessment Summary"** | Scan results summary header |
| **"Decision Margin"** | *Hidden from Farmer Interface* | Retained exclusively inside collapsible "Technical Assessment Details" for expert agronomists |
| **"Predictive Entropy"** | *Hidden from Farmer Interface* | Retained in backend gating and internal diagnostic logs |
| **"Dual Model XGBoost + Ridge"** | **"Dual Check Verification"** | Landing architecture overview cards |
| **"1280-d MobileNetV2 GAP"** | **"Visual Screening"** | Landing architecture overview cards |
| **"AI Microservice Unavailable"** | **"Analysis Service Offline"** | Error states in scan upload and diagnostic polling |
| **"Original AI Diagnosis"** | **"Initial Screening Assessment"** | Expert review triage and detail inspection |

---

## 2. Hardcoded Values Removed or Corrected

1. **Header Version & Internal Flags:**
   - Removed hardcoded version tag `v1.0` and developer badges from `Navbar.tsx` and `Footer.tsx`.
2. **Promotional Footer Badges:**
   - Deleted the `BILINGUAL I18N` and `OPENPDF BULLETINS` promotional chips from the footer.
   - Cleaned the footer attribution to focus strictly on agricultural purpose, supported disease classes, ICAR-NRCP reference literature, concise safety disclaimer, and copyright.
3. **Showcase & Simulator Transparency:**
   - In `LandingPage.tsx`, hero sample cards and the interactive diagnostic simulator were updated to clearly state `"Sample Demonstration"` / `"Demonstration Confidence"`, ensuring sample values are never misrepresented as real live user scans.
4. **Empty State Authenticity:**
   - In `FarmerDashboard.tsx` and `ScanHistoryPage.tsx`, all mock scan counts and fake widgets were removed. The UI displays genuine empty states (`"No field scans recorded yet."`) with a prompt to initiate a real crop scan.
5. **Separation of Probabilities and Linear Decision Scores:**
   - Ridge decision margins are never formatted or misrepresented as percentages or probabilities. They are clearly labeled as linear decision scores and placed inside an expandable expert diagnostic view.

---

## 3. Simplified Agricultural Safety Notice

The statutory safety notice across `LanguageContext.tsx`, `LandingPage.tsx`, `ScanResultsPage.tsx`, and `Footer.tsx` was standardized to the following farmer-friendly wording:

> **Important:** This tool provides preliminary crop-health guidance, not a confirmed diagnosis. Consult a qualified agricultural expert before taking treatment or pesticide decisions.

In Marathi:
> **महत्त्वाची सूचना:** हे साधन केवळ प्राथमिक पीक-आरोग्य मार्गदर्शन प्रदान करते, अंतिम रोगनिदान नाही. औषध फवारणी किंवा उपचाराचे निर्णय घेण्यापूर्वी कृपया मान्यताप्राप्त कृषी तज्ज्ञांचा सल्ला घ्या.

---

## 4. Retained Technical Labels (With Justification)

Certain technical labels and metrics were retained in controlled locations for scientific and operational integrity:

| Retained Item | Location | Justification |
| :--- | :--- | :--- |
| `xgboostConfidence`, `ridgeConfidence` | TypeScript interfaces (`types/index.ts`) | Required for type safety and API contract synchronization with Spring Boot DTOs and FastAPI schemas. |
| Model A (XGBoost) & Model B (Ridge) | `ScanResultsPage.tsx` `<details>` collapsible | Placed inside an expandable *"Technical Assessment Details (Expert Diagnostics)"* drawer so certified agronomists and researchers can verify model agreement and decision margins without confusing farmers. |
| Grad-CAM button aria label | `LandingPage.tsx` & `ScanResultsPage.tsx` | Provides accessibility for assistive technologies and clear traceability for visual attention maps. |
| FastAPI & Spring Boot service endpoints | Backend controllers and API clients | Unaltered to guarantee 100% backward compatibility and test stability. |

---

## 5. Files Changed

| File Path | Description of Changes |
| :--- | :--- |
| `frontend/index.html` | Updated `<title>` to "PomeShield — Pomegranate Crop Health & Advisory" and added descriptive agricultural meta tag. |
| `frontend/src/context/LanguageContext.tsx` | Rewrote dictionary tokens: `appTitle` ("PomeShield"), `appTagline` ("Pomegranate Crop Health"), `predictedClass` ("Possible Disease"), `confidence` ("Prediction Confidence"), `reviewRequired` ("Expert Review Recommended"), concise safety disclaimer, and pipeline descriptions. |
| `frontend/src/components/common/Navbar.tsx` | Updated logo to "PomeShield" with "Pomegranate Crop Health" subtitle; removed "AI" and "v1.0"; added responsive drawer toggle; simplified links. |
| `frontend/src/components/common/Footer.tsx` | Removed "BILINGUAL I18N" and "OPENPDF BULLETINS" badges; standardized agricultural disclaimer; structured 4 clean columns (Mission, Diseases, ICAR reference, Privacy & Safety). |
| `frontend/src/pages/LandingPage.tsx` | Replaced raw model names and developer metrics with farmer-friendly concepts ("Dual Check Verification", "Visual Screening"); labeled interactive simulator cards as "Sample Demonstration"; updated hero toggle. |
| `frontend/src/pages/FarmerDashboard.tsx` | Removed XGBoost strings; displays clean "Prediction Confidence"; genuine empty state with real advisory links. |
| `frontend/src/pages/NewScanPage.tsx` | Replaced developer error and pipeline messages with friendly agricultural guidance. |
| `frontend/src/pages/ScanResultsPage.tsx` | Replaced "Classifier Metrics & Concordance" with "Assessment Summary"; moved raw decision margins into collapsible "Technical Assessment Details"; renamed Grad-CAM button to "Highlight Key Areas". |
| `frontend/src/pages/ScanHistoryPage.tsx` | Replaced raw multi-model score columns with unified "Confidence" column. |
| `frontend/src/pages/ExpertReviewQueuePage.tsx` | Updated table headers to "Possible Disease" and "Screening Confidence". |
| `frontend/src/pages/ExpertReviewDetailPage.tsx` | Updated triage panels to "Initial Screening Assessment" and cleaned internal comments. |
| `frontend/src/pages/AdminPage.tsx` | Replaced "AI Microservice" with "Analysis Microservice". |
| `frontend/src/test/scan_history.test.tsx` | Updated test expectations to match new navigation and table column labels. |
| `frontend/src/test/diagnostic_results.test.tsx` | Updated test expectations for "Assessment Summary" and "Expert Review Recommended". |
| `frontend/src/test/navigation_rbac.test.tsx` | Updated test assertions to match streamlined navbar links. |
| `frontend/src/test/landing_interactive.test.tsx` | Fixed aria-label matching for hero Grad-CAM toggle button. |

---

## 6. Verification Results

| Verification Suite | Target | Result | Evidence / Details |
| :--- | :--- | :---: | :--- |
| **Frontend Unit & Component Tests** | `npm test -- --run` (Vitest) | **PASS** | 7 test files, 21 passing tests out of 21 (0 failures). |
| **Frontend Production Build** | `npm run build` (Vite + TypeScript) | **PASS** | `tsc -b` and `vite build` completed in 573ms without any compiler or packaging errors. |
| **Spring Boot Backend Tests** | `mvn test` (Maven Surefire) | **PASS** | 44 tests passed out of 44 (0 failures, 0 errors, 0 skipped). Completed in 22.96s. |
| **FastAPI Microservice Tests** | `pytest ai-service/tests/ -v` | **PASS** | 53 tests passed out of 53 (0 failures, 0 errors). Completed in 32.51s. |
| **Browser Visual & Layout Verification** | Browser Subagent (`http://localhost:5173`) | **PASS** | Verified header ("PomeShield" / "Pomegranate Crop Health"), footer (concise notice, no badges), Farmer Dashboard (clean confidence labels), New Scan, and Scan History. Screenshots captured and verified. |

---

## 7. Conclusion

The PomeShield user interface now delivers a clean, reassuring, and trustworthy experience tailored for pomegranate growers and agricultural experts, free of confusing developer jargon or marketing exaggerations, while strictly preserving scientific accuracy and enterprise-grade backend stability.

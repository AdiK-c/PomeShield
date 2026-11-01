# Frontend Architecture Specification — Phase 9

**Project:** Pomegranate Crop Disease Detection and Intelligent Advisory System Using CNN Feature Extraction, XGBoost and Ridge Classifier<br>
**Milestone:** Phase 9 — Farmer-Centric React Web Application<br>
**Author:** AI Pair Programming Team<br>
**Date:** October 2026<br>
**Status:** Completed & Verified<br>

---

## 1. Architectural Overview & Design Philosophy

The client tier is implemented as a modern Single Page Application (SPA) utilizing **React 19**, **TypeScript 5.8**, and **Vite 6**. It acts as the primary user interaction layer for farmers, agricultural extension workers, and domain experts.

### 1.1 Architectural Decoupling & Gateway Pattern
- **Strict Layer Isolation:** The frontend communicates solely with the Spring Boot Enterprise Backend (`http://localhost:8080/api/v1`). It **never** initiates direct network calls to the internal FastAPI AI microservice (`:8000`), adhering to the Enterprise API Gateway pattern.
- **Stateless JWT Authorization:** Every protected API transaction includes an `Authorization: Bearer <jwt>` HTTP header, managed transparently via centralized Axios interceptors.
- **Fail-Safe Blob Streaming:** Specialized binary handling for serving raw input images (`GET /api/v1/scans/{id}/image`), Grad-CAM heatmaps (`GET /api/v1/scans/{id}/explain`), and A4 PDF Health Bulletins (`GET /api/v1/scans/{id}/report?lang=en|mr`).

```text
+----------------------------------------------------------------------------------+
|                            React 19 SPA (Client Tier)                            |
|                                                                                  |
|   +-------------------+  +--------------------+  +---------------------------+   |
|   |   AuthContext     |  |  LanguageContext   |  |   Centralized API Client  |   |
|   |  (JWT & RBAC)     |  |   (Bilingual i18n) |  |   (Axios + Interceptors)  |   |
|   +---------+---------+  +---------+----------+  +-------------+-------------+   |
+-------------|----------------------|---------------------------|-----------------+
              |                      |                           | HTTPS REST (JSON / Form / Blob)
              v                      v                           v
+----------------------------------------------------------------------------------+
|                       Spring Boot Gateway (Port 8080)                            |
|             AuthenticationFilter, ScanController, ReviewController               |
+----------------------------------------------------------------------------------+
```

---

## 2. Bilingual Internationalization (i18n) Engine

The system targets smallholder farmers in rural Maharashtra (India) as well as academic and institutional agronomists. Providing authentic, fluent Marathi (मराठी) without machine translation artifacts is essential.

### 2.1 Context-Driven Dictionary Design
The [`LanguageContext`](../frontend/src/context/LanguageContext.tsx) provides a reactive `t(key)` helper with complete coverage across:
- Navigation items and brand identity (`डाळिंब सल्लागार प्रणाली`)
- Disease taxonomy (e.g., *Bacterial Blight* $\to$ *जिवाणू करपा (तेलकट डाग)*; *Anthracnose* $\to$ *अँथ्रॅकनोज (काळे डाग)*; *Cercospora Leaf Spot* $\to$ *सार्कोस्पोरा डाग*)
- Diagnostic cards, uncertainty badges, and explainability notes
- ICAR-NRCP advisory categories (Organic, Chemical, Cultural, Preventive)
- Agronomist review forms and validation alerts

### 2.2 Typography & Unicode Rendering
- **Primary Typography:** Inter (Latin script) paired with **Noto Sans Devanagari** (Google Fonts).
- **Fallbacks:** System Devanagari fonts (Mangal, Nirmala UI, Arial Unicode MS) ensure consistent Devanagari conjunct rendering across older Android mobile web views and desktop browsers.

---

## 3. State Management & Authentication Architecture

### 3.1 Authentication Context (`AuthContext`)
- **Persistence:** JWT tokens, user metadata, and assigned roles are persisted in `localStorage`.
- **Silent Recovery:** On application mount, if a token is present, `GET /api/v1/auth/me` is dispatched to revalidate server-side session validity.
- **Role Helpers:**
  - `isFarmer`: Evaluates presence of `ROLE_FARMER`.
  - `isExpert`: Evaluates presence of `ROLE_EXPERT` or `ROLE_ADMIN`.
  - `isAdmin`: Evaluates presence of `ROLE_ADMIN`.
- **401 Interception:** Axios response interceptors purge expired sessions and redirect the user to `/login` without triggering infinite reload cycles.

### 3.2 Role-Based Access Control (`ProtectedRoute`)
Route access is restricted using a declarative route wrapper component:

```tsx
<Route path="/dashboard" element={
  <ProtectedRoute allowedRoles={['ROLE_FARMER']}>
    <FarmerDashboard />
  </ProtectedRoute>
} />
<Route path="/reviews" element={
  <ProtectedRoute allowedRoles={['ROLE_EXPERT', 'ROLE_ADMIN']}>
    <ExpertReviewQueuePage />
  </ProtectedRoute>
} />
```

---

## 4. UI/UX Design System & Agricultural Aesthetics

The visual language avoids generic templates, incorporating an organic, earthy agricultural theme tailored for field usability:

| Token | Color Code | Purpose |
| :--- | :--- | :--- |
| `--color-primary` | `#1b5e20` (Forest Green) | Primary actions, branding, approved states |
| `--color-primary-light` | `#2e7d32` | Hover accents, secondary buttons |
| `--color-accent` | `#e65100` (Pomegranate Amber) | Call-to-action highlights, warnings, high-priority notifications |
| `--color-bg` | `#f4f7f4` (Soft Leaf Tint) | Application background, minimizing eye strain under direct sunlight |
| `--color-surface` | `#ffffff` | Elevated cards, forms, modals |
| `--color-danger` | `#c62828` (Crimson) | Error states, disease warnings, rejection actions |

### 4.1 Accessibility & Responsiveness
- High-contrast text ratios conforming to WCAG 2.1 AA standards.
- Touch-friendly tap targets ($\ge 44 \times 44\text{ px}$) optimized for mobile devices.
- Fluid CSS Grid and Flexbox layouts supporting viewports from $320\text{ px}$ (smartphones) up to $2560\text{ px}$ (high-resolution desktop monitors).

---

## 5. Diagnostic Results & Explainability Components

The Diagnostic Results page ([`ScanResultsPage`](../frontend/src/pages/ScanResultsPage.tsx)) translates complex machine learning outputs into actionable, scientifically honest agronomic insights:

### 5.1 Dual-Classifier Visualization
1. **XGBoost Classifier:**
   - Displays `max_probability` calibrated via multiclass softprob formatted as a percentage (e.g., `94.2%`).
   - Accompanied by entropy metrics and full class probability distributions.
2. **Ridge Classifier:**
   - Displays `margin_gap` (e.g., `+1.84`), representing the signed geometric Euclidean distance to the separating hyperplane.
   - **Scientific Integrity Guard:** Ridge margins are explicitly rendered as geometric scores rather than calibrated probabilities, preventing misleading claims.

### 5.2 Model Disagreement & Uncertainty Gating
- Displays prominent status banners:
  - `PREDICTION_ACCEPTED`: Both models agree and confidence exceeds the operational threshold ($\tau = 0.75$).
  - `REVIEW_REQUIRED`: Models disagree or confidence falls below threshold; routes the scan automatically to the agronomist queue.
  - `INVALID_INPUT`: Image quality checks failed (e.g., severe blur, non-pomegranate image).
  - `MODEL_ERROR`: Diagnostic pipeline exception.

### 5.3 Grad-CAM Heatmap Viewer
- Displays the original image alongside the MobileNetV2 `out_relu` Grad-CAM heatmap.
- **Scientific Caveat:** Explicitly informs farmers that highlighted regions indicate convolutional feature activations rather than definitive biological lesion boundaries.

### 5.4 Honest Severity Disclosure
- Reflects the backend status: `SEVERITY_UNAVAILABLE`.
- Informs the user that automatic lesion area quantification is withheld to avoid speculative results until pixel-level lesion mask ground truth is integrated.

---

## 6. Bilingual Diagnostic PDF Health Bulletin Engine

Farmers can download an official A4 Diagnostic PDF Health Bulletin directly from the UI:
- **Download Action:** Dispatches `GET /api/v1/scans/{id}/report?lang=en` or `GET /api/v1/scans/{id}/report?lang=mr`.
- **Client-Side Blob Handling:** Receives `application/pdf` binary byte streams via Axios, creates a temporary browser object URL, triggers a native file download, and cleanly revokes the URL to prevent memory leaks.
- **Authentic Marathi PDF:** The downloaded PDF utilizes embedded Microsoft Devanagari TrueType fonts (`mangal.ttf`) rendered with `BaseFont.IDENTITY_H` encoding.

---

## 7. Agronomist Expert Review Console (`ROLE_EXPERT`)

Enables human-in-the-loop validation of ambiguous or borderline diagnoses:
- **Queue Overview:** Lists all scans flagged with `REVIEW_REQUIRED` alongside creation timestamps and model predictions.
- **Detail & Determination:** Agronomists inspect original images, review XGBoost and Ridge scores, select the verified disease diagnosis, record determination status (`APPROVED`, `CORRECTED`, `REJECTED`), and log field management recommendations.
- **Audit Synchronization:** Once submitted via `POST /api/v1/reviews`, the scan status immediately updates, and future PDF bulletin downloads include the expert determination and notes.

---

## 8. Automated Testing & Verification

The frontend includes unit and integration tests executed with **Vitest** and **React Testing Library**:

| Test Suite | File | Tests | Coverage Scope |
| :--- | :--- | :---: | :--- |
| **Authentication** | `src/test/auth.test.tsx` | 3 | Login submission, validation alerts, demo account buttons |
| **Navigation & RBAC** | `src/test/navigation_rbac.test.tsx` | 4 | Public routes, farmer dashboard guard, expert queue guard, language toggle |
| **Scan Upload** | `src/test/scan_upload.test.tsx` | 3 | Drag-and-drop preview, file size ceiling (10 MB), format rejection |
| **Diagnostic Results** | `src/test/diagnostic_results.test.tsx` | 3 | Dual-classifier cards, uncertainty banners, PDF download dispatch |
| **Expert Review** | `src/test/expert_review.test.tsx` | 2 | Queue listing, determination submission form |
| **Scan History** | `src/test/scan_history.test.tsx` | 2 | History table rendering, empty state handling |
| **Landing & Simulator** | `src/test/landing_interactive.test.tsx` | 3 | Hero showcase, sample switching, scanner laser, live simulator |
| **Total** | **7 files** | **20** | **100% Passing** |

---

## 9. Visual Identity Research & Reference Translation (parakram.site)

### 9.1 Directly Observed Features from Reference
- **Visual Foundation:** Immersive, dark-mode canvas (`#030303` base) with warm atmospheric radial glows and high-contrast editorial typography.
- **Micro-Interactions:** Subtle card borders with thin alpha highlights (`border-white/10`), rounded corner radii, and restrained motion.
- **Product Storytelling:** Sticky glassmorphic header, prominent hero section, and clean visual rhythm guiding the user through problem, process, technology, and interactive proof.
- **Accessibility:** High contrast text ratios, reduced motion support, and clear touch target sizing.

### 9.2 Proposed Agricultural Design Interpretations
- **Agricultural Color Palette:** Transformed the dark theme into an organic Deep Forest Green (`#06140b`) with radiant emerald leaf accents (`#22c55e`, `#16a34a`) and warm pomegranate ruby/amber highlights (`#f43f5e`, `#f59e0b`).
- **Interactive Scanning Beam:** Implemented a vertical laser scan animation (`.scan-line`) with 4-corner reticle marks simulating optical feature extraction on real leaf/fruit imagery.
- **Interactive Sample Showcase:** Integrated genuine dataset samples (Bacterial Blight, Anthracnose, Cercospora, Alternaria, Healthy) into both the hero section and an educational interactive diagnostic simulator.
- **Bilingual Devanagari Typography:** Paired `Inter` and `Outfit` with `Noto Sans Devanagari` to ensure typography in both Marathi and English.

---

## 10. Summary

The Phase 9 frontend delivers a modern, interactive, and scientifically grounded web platform. It equips smallholder farmers with an accessible diagnostic screening tool, enables agricultural extension experts to conduct human-in-the-loop review, and produces bilingual downloadable health bulletins.

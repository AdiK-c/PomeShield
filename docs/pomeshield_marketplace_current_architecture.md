# PomeShield Architecture & Marketplace Audit — Report 1: Current Architecture

**Document:** `docs/pomeshield_marketplace_current_architecture.md`<br>
**Phase:** Phase 1 (Strictly Read-Only Architecture Audit & Documentation Revision)<br>
**Revision Date:** October 2026<br>
**Status:** Final Documentation Revision (Documentation-Only)<br>
**Auditor:** Senior ML Systems & Software Architect<br>

---

## 1. Executive Summary

This report establishes the baseline technical architecture of the PomeShield platform based on an exhaustive, read-only audit of the codebase at `[local project directory]`.

PomeShield currently functions as a specialized agricultural diagnostic and decision-support system for pomegranate crops. It provides:
1. Deep learning computer-vision disease diagnosis (5 fruit classes + 3 experimental leaf classes).
2. Bilingual (English and Marathi) agronomic advisories curated from the National Research Centre on Pomegranate (ICAR-NRCP, Solapur).
3. Human-in-the-loop expert review triage for uncertain or out-of-distribution predictions.
4. Cryptographically signed bilingual PDF diagnostic bulletins.

**Key Finding Regarding Marketplace Capabilities:**<br>
There is currently **zero marketplace, product catalog, seller inventory, treatment bidding, order processing, or payment functionality** in the application codebase.

The finalized product scope expands PomeShield into a farmer-centered agricultural marketplace supporting:
- **Broad Agricultural Inputs Scope:** Crop protection chemicals (pesticides, fungicides, bactericides), chemical and organic fertilizers, micronutrients, bio-stimulants, and an extensible category for **other agricultural inputs** (e.g., pheromone traps, pruning sealants, bio-agents, spray equipment) relevant to pomegranate cultivation across **Maharashtra**.
- **Role Preservation & Dual Capabilities:** An approved retailer retains full farmer capabilities (scanning crops, viewing personal scan history, receiving advisories) without role destruction.
- **Server-Side Seller Matching:** Recommending suitable, verified retailers without pre-consent data leakage.
- **Granular, Unbundled Farmer Consent:** A multi-tier permission model distinguishing RFQ sharing from explicit, separate authorizations for full crop-history inspection, secured against IDOR and parameter tampering.
- **Dual Payment Channels:** Architecture for both offline (cash on pickup/delivery) and online payment gateway options, distinguishing direct-to-seller settlement from platform-collection models while keeping fund-flow decisions pending legal and payment-provider review.
- **Safe Seller Onboarding:** Eliminating privilege escalation by routing all seller registrations into an administrative verification queue prior to granting any seller role or category-specific listing rights.
- **Disciplined Recovery:** Replacing destructive table drops with enterprise backup, point-in-time recovery, and non-destructive forward-repair strategies.

> [!IMPORTANT]
> This document strictly distinguishes **verified existing repository components** from **proposed future designs**, **illustrative regulatory examples pending expert validation**, and **unresolved decisions requiring mentor/legal approval**.

---

## 2. Repository & Runtime Architecture Map

```mermaid
graph TB
    subgraph Client_Tier ["Presentation Tier (frontend/) - React 19 + TypeScript + Vite 8"]
        FarmerUI["Farmer Portal (/dashboard, /scan, /history)"]
        AdvisoryUI["Bilingual Advisory Library (/advisory)"]
        ExpertUI["Expert Review Queue (/expert/reviews)"]
        AdminUI["System Admin Console (/admin/capabilities)"]
    end

    subgraph Backend_Tier ["Enterprise Core (backend/) - Spring Boot 3.3.5 / Java 21"]
        Security["Spring Security 6 (Stateless JWT + BCrypt 12 rounds)"]
        AuthCtrl["AuthController (/api/v1/auth)"]
        ScanCtrl["ScanController (/api/v1/scans)"]
        AdvisoryCtrl["AdvisoryController (/api/v1/advisory)"]
        ReviewCtrl["ReviewController (/api/v1/reviews)"]
        HealthCtrl["HealthController (/api/v1/health, /capabilities)"]
        ScanSvc["ScanService & FileStorageService"]
        PdfSvc["PdfReportService (OpenPDF 2.0.3 + Devanagari Mangal)"]
        AiClient["DefaultAiServiceClient (WebClient, 5s connect, 30s read)"]
    end

    subgraph AI_Tier ["AI Microservice (ai-service/) - FastAPI / Python 3.14"]
        FastAPI_App["FastAPI Entrypoint (app.py :8000)"]
        PredictEndpoint["POST /api/v1/predict (Dual-Model + Gating)"]
        ExplainEndpoint["POST /api/v1/explain (Grad-CAM XAI)"]
        FeatureExt["MobileNetV2 (1280-d GAP embeddings)"]
        FruitEnsemble["Fruit Classifiers: XGBoost + Ridge"]
        LeafCandidate["Leaf Classifiers (Isolated Candidate)"]
        DecisionEngine["DecisionEngine (Agreement, Entropy, Rejection)"]
    end

    subgraph Data_Tier ["Persistence Tier"]
        Postgres[(PostgreSQL 15+ / HikariCP Pool)]
        Flyway["Flyway Migrations (V1__init_schema, V2__seed_data)"]
        LocalFS["Local Storage (storage/uploads/, storage/reports/)"]
    end

    Client_Tier -->|HTTPS / JSON / Multipart| Backend_Tier
    Backend_Tier -->|Reactive WebClient HTTP :8000| AI_Tier
    Backend_Tier -->|JPA / Hibernate| Postgres
    Backend_Tier -->|File I/O| LocalFS
```

### 2.1 File System & Service Layout
- `backend/`: Maven project (`pom.xml`) running on Spring Boot 3.3.5, Java 21, Spring Security 6, Spring Data JPA, Flyway.
- `ai-service/`: Python 3.14 FastAPI application (`requirements.txt`, `src/api/app.py`), scikit-learn 1.9, XGBoost 3.4, TensorFlow/Keras.
- `frontend/`: Node.js / Vite 8 project (`package.json`), React 19, TypeScript 7, React Router 7, Axios, Lucide React.
- `database/`: Standalone SQL backup scripts (`schema.sql`, `seed.sql`).
- `storage/`: Directory for uploaded images (`storage/uploads/`).
- `docs/`: Technical specifications, architectural documents, and security policies.
- `reports/`: Audit logs, test manifests, and validation reviews.

---

## 3. Tier-by-Tier Architectural Inspection

### 3.1 Presentation Tier (`frontend/src/`)
- **Routing & RBAC ([`App.tsx`](../frontend/src/App.tsx)):**
  - Uses `react-router-dom` v7.
  - Route guards implemented via [`ProtectedRoute.tsx`](../frontend/src/components/common/ProtectedRoute.tsx).
  - Enforces roles: `ROLE_FARMER`, `ROLE_EXPERT`, `ROLE_ADMIN`. (Note: The repository defines **no** `ROLE_USER`; default registered users hold `ROLE_FARMER`).
- **Pages & Workflows:**
  - [`FarmerDashboard.tsx`](../frontend/src/pages/FarmerDashboard.tsx): Metric widgets, quick scan launcher, recent scan timeline.
  - [`NewScanPage.tsx`](../frontend/src/pages/NewScanPage.tsx): Image capture/upload, organ selection (`FRUIT` vs `LEAF`), plot identifier input, location tags.
  - [`ScanResultsPage.tsx`](../frontend/src/pages/ScanResultsPage.tsx): Visualizes diagnosis, dual-model agreement, uncertainty badges, manual severity review dialog, and Grad-CAM explanation heatmap.
  - [`ScanHistoryPage.tsx`](../frontend/src/pages/ScanHistoryPage.tsx): Tabular/card view of previous farmer scans with filtering and PDF download trigger.
  - [`AdvisoryLibraryPage.tsx`](../frontend/src/pages/AdvisoryLibraryPage.tsx): Public agronomic disease catalog with bilingual toggle.
  - [`ExpertReviewQueuePage.tsx`](../frontend/src/pages/ExpertReviewQueuePage.tsx) & [`ExpertReviewDetailPage.tsx`](../frontend/src/pages/ExpertReviewDetailPage.tsx): Agronomist audit interface for re-evaluating uncertain diagnoses and manual severity assessments.
  - [`AdminPage.tsx`](../frontend/src/pages/AdminPage.tsx): Health monitoring and model capability overview.
- **State Management & Localization:**
  - [`AuthContext.tsx`](../frontend/src/context/AuthContext.tsx): Manages JWT persistence in `localStorage`, user session state, and login/logout events.
  - [`LanguageContext.tsx`](../frontend/src/context/LanguageContext.tsx): Bilingual dictionary provider supporting English (`en`) and Marathi (`mr`).
- **HTTP Client ([`api.ts`](../frontend/src/services/api.ts)):**
  - Axios client configured with a $30\text{-second}$ timeout and automatic Bearer JWT injection via request interceptors.

### 3.2 Enterprise Backend Tier (`backend/src/main/java/com/pomegranate/backend/`)
- **Authentication & Security ([`SecurityConfig.java`](../backend/src/main/java/com/pomegranate/backend/security/SecurityConfig.java)):**
  - Stateless Spring Security filter chain with [`JwtAuthenticationFilter`](../backend/src/main/java/com/pomegranate/backend/security/JwtAuthenticationFilter.java).
  - Password hashing: `BCryptPasswordEncoder(12)`.
  - JWT Tokens: JJWT 0.12.6, HMAC-SHA256, 24-hour default expiration.
  - Public endpoints: `/api/v1/auth/**`, `/api/v1/health`, `/api/v1/capabilities`, `/api/v1/advisory/**`.
  - Secured endpoints: `/api/v1/scans/**` (authenticated), `/api/v1/reviews/**` (strictly `ROLE_EXPERT` or `ROLE_ADMIN`).
- **Role Model Reality & Preservation Strategy:**
  - Current verified roles in [`Role.java`](../backend/src/main/java/com/pomegranate/backend/entity/Role.java) are: `ROLE_FARMER`, `ROLE_EXPERT`, `ROLE_ADMIN`.
  - A user who applies for and receives seller verification must **retain farmer capabilities**. To prevent destroying a seller's personal farm scanning workflow, the target architecture evaluates:
    - *Option B (Dual Authorities):* Granting dual authorities (`ROLE_FARMER` and `ROLE_SELLER`) during JWT generation when an active record exists in `sellers`.
- **Scan & Storage Ingestion ([`ScanService.java`](../backend/src/main/java/com/pomegranate/backend/service/ScanService.java) & [`FileStorageService.java`](../backend/src/main/java/com/pomegranate/backend/service/FileStorageService.java)):**
  - Validates image extensions (`.jpg`, `.jpeg`, `.png`, `.webp`) and MIME types (`image/jpeg`, etc.).
  - Generates UUID filenames and stores them in `./storage/uploads` with strict path traversal checks.
  - Dispatches multipart image payload to FastAPI service via [`DefaultAiServiceClient.java`](../backend/src/main/java/com/pomegranate/backend/client/ai/DefaultAiServiceClient.java).
  - Bounded timeouts: $5\text{s}$ connect timeout, $30\text{s}$ read timeout (`AI_SERVICE_READ_TIMEOUT_MS`).
- **Object-Level Authorization ([`ScanService.java#validateOwnershipOrRole`](../backend/src/main/java/com/pomegranate/backend/service/ScanService.java#L226)):**
  - Ensures a farmer can only retrieve, inspect, or delete their own scans.
  - Grants global read/review access only to `ROLE_EXPERT` and `ROLE_ADMIN`.
- **PDF Bulletin Generator ([`PdfReportService.java`](../backend/src/main/java/com/pomegranate/backend/service/PdfReportService.java)):**
  - Renders diagnostic certificates using OpenPDF 2.0.3.
  - Embeds uploaded crop photograph, dual-classifier agreement metrics, severity status, and ICAR-NRCP advisory guidance.
  - Uses bundled TrueType Devanagari fonts ([`mangal.ttf`](../backend/src/main/resources/fonts/mangal.ttf), `mangalb.ttf`) for Marathi rendering.

### 3.3 AI Microservice Tier (`ai-service/src/`)
- **FastAPI Core ([`app.py`](../ai-service/src/api/app.py)):**
  - Application lifespan event loads MobileNetV2 feature extractor and classifiers into persistent memory once at startup.
  - Provides `/health`, `/api/v1/info`, `/api/v1/predict`, `/api/v1/explain`, `/api/v1/advisory`, and `/api/v1/reviews`.
- **Model Architecture & Gating:**
  - Backbone: Pretrained MobileNetV2 (ImageNet weights) truncated at Global Average Pooling (GAP) producing a $1 \times 1280$ feature vector.
  - Fruit Models: Multi-class XGBoost classifier (`xgb_model.joblib`) + Ridge classifier (`ridge_pipeline.joblib`).
  - Fruit Taxonomy: 5 classes — `alternaria`, `anthracnose`, `bacterial_blight`, `cercospora`, `healthy`.
  - Decision Engine ([`decision_engine.py`](../ai-service/src/prediction/decision_engine.py)): Evaluates classifier agreement, margin gap thresholds, and Shannon entropy. Flags low-confidence or conflicting predictions as `REVIEW_REQUIRED`.
- **Experimental Leaf Track Isolation:**
  - Staged candidate files: `ai-service/models/leaf/candidate/`.
  - Taxonomy: 3 classes — `healthy_leaf`, `aphid_infestation`, `leaf_cutting_bee_damage`.
  - **Gating Mechanism:** `organ == "LEAF"` checks `settings.enable_experimental_leaf_track` (defaults to `False`). In standard farmer scans, leaf images are not inferred by production models; they are quarantined and routed directly to expert review triage with status `REVIEW_REQUIRED`.
- **Explainability ([`gradcam.py`](../ai-service/src/explainability/gradcam.py)):**
  - Computes Grad-CAM saliency heatmaps using target convolutional layers (`Conv_1` in MobileNetV2) to verify lesion focus.

### 3.4 Persistence Tier (`backend/src/main/resources/db/migration/`)
- **PostgreSQL 15+ Schema via Flyway:**
  - `V1__init_schema.sql`: Creates tables `users`, `scans`, `predictions`, `severity_results`, `advisories`, `expert_reviews`, `model_evaluations`, `audit_logs`.
  - `V2__seed_data.sql`: Seeds default accounts (`farmer_ramesh`, `expert_sharma`, `admin_system`) and bilingual ICAR-NRCP advisory knowledge.

---

## 4. Existing Tests & Verification Baseline

| Subsystem | Test Framework | Test Files / Location | Test Count | Pass Rate | Execution Command |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Backend** | JUnit 5 + MockWebServer + H2 | `backend/src/test/java/` (10 test classes) | **48 tests** | **100% (48/48)** | `mvn clean test` |
| **AI Service** | Pytest 9.1 + AnyIO | `ai-service/tests/` (6 test modules) | **64 tests** | **100% (64/64)** | `python -m pytest ai-service/tests` |
| **Frontend** | Vitest 5.0 + Testing Library | `frontend/src/test/` (10 test suites) | **35 tests** | **100% (35/35)** | `npm run test` |

**Verification Evidence Classification:**
- **Directly Observed Repository Evidence:** All 147 tests pass. Backend and AI services build cleanly without errors. Production fruit model checksums match baseline backups.
- **Observed vs Claimed Discrepancies:**
  - `docs/architecture.md` claimed automated HSV/Otsu lesion surface area segmentation for severity. Codebase inspection confirms that automated severity is marked `SEVERITY_UNAVAILABLE` due to the lack of validated segmentation masks.
- **Unverified Field Performance:** Diagnostic accuracy under uncontrolled Maharashtra orchard field conditions (direct sun glare, canopy shadow, dust, varying phone camera sensors) has not been verified through real-world agronomic trials.

---

## 5. Reusable Components for the Marketplace Extension

1. **Authentication & Identity Core:**
   - Stateless JWT authentication, secure password hashing (BCrypt 12 rounds), user session management, and `AuthContext` are directly reusable.
2. **Audit Logging Framework:**
   - `AuditLog` entity and repository are already wired to track sensitive actions, providing an immediate foundation for marketplace consent and disclosure tracking.
3. **Bilingual Localization Engine:**
   - `LanguageContext` on frontend and bilingual data modeling (`advisories` table, OpenPDF Devanagari font rendering) can be reused for product labels, seller catalogs, and farmer advisories in English and Marathi across Maharashtra districts.
4. **Secure Local File Storage:**
   - `FileStorageService` with MIME validation, UUID generation, and traversal protection can be reused for statutory seller license uploads.
5. **Diagnostic & Expert Review Pipeline:**
   - Crop scan records (`scans`), predictions (`predictions`), and expert reviews (`expert_reviews`) form the upstream source for initiating treatment requests.

---

## 6. Architectural Gaps & Mandated Redesign Points

| Area | Current Reality | Target Marketplace Requirement | Redesign Specification |
| :--- | :--- | :--- | :--- |
| **Seller Registration** | Registration endpoint allowed direct role escalation to `ROLE_SELLER`. | Privilege escalation prohibited. Public registration must never grant seller privileges. | **Corrected:** Public submission creates a `seller_applications` record with status `SUBMITTED`. An applicant registers with default role `ROLE_FARMER` (no `ROLE_USER` exists). `ROLE_SELLER` is granted exclusively upon administrator review without stripping farmer privileges. |
| **Role Preservation** | Single role enum in `users.role`. Blindly overwriting role strips farm scan access. | An approved retailer who also cultivates pomegranates must retain farm scan capabilities. | **Corrected:** Designed role-preservation via Spring Security dynamic dual-authority resolution in `CustomUserDetailsService` (user maintains `ROLE_FARMER` in database and receives both `ROLE_FARMER` and `ROLE_SELLER` granted authorities). |
| **Product Scope** | Advisory contains narrative text only (e.g., "Copper Oxychloride 0.25%"). | Structured catalog for crop protection, fertilizers, micronutrients, bio-stimulants, and other agricultural inputs. | **Corrected:** Extensible product-category model distinguishing regulatory frameworks (Insecticides Act 1968 vs Fertilizer Control Order 1985) and providing an extensible "other agricultural inputs" category (traps, sprayers). Regulatory rules labeled as pending expert validation. |
| **Crop History Privacy** | `ScanService` allows experts/admins to see all scans, and farmers see only their own. | Farmers must retain sovereign control over crop history. Sellers must never have unfettered access. | **Corrected:** 5-tier permission model. Full crop-history access requires an explicit, separate, time-bound consent step unbundled from basic treatment requests, strictly protected against IDOR and parameter tampering. |
| **Matching & Disclosure** | No matchmaking exists. | Automated recommendation of verified sellers based on location and inventory. | **Corrected:** Server-side algorithmic recommendation. Candidate sellers receive ZERO farmer data prior to explicit farmer recipient confirmation. |
| **Payment Architecture** | Zero payment code exists. | Support offline cash and online payment gateway options. | **Corrected:** Documented architecture distinguishing direct seller payments (cash, direct UPI) from gateway-based flows and platform collection, keeping fund flow, escrow, and legal responsibilities pending explicit approval. |
| **Migration Sequence** | Phase 5 and 6 collided on `V6`. | Unique, ordered, reviewable Flyway migrations for all phases. | **Corrected:** Separated into `V3` (Applications & Licenses), `V4` (Catalog & Inventory), `V5` (Requests & Consents), `V6` (Offers & Bidding), `V7` (Orders & Fulfillment), and `V8` (Payments & Reconciliation). |
| **Rollback Philosophy** | Previous draft suggested blanket table-dropping down-scripts. | Deployed environments cannot afford catastrophic data loss. | **Corrected:** Pre-migration backups, point-in-time recovery (PITR), and non-destructive forward-repair planning. |
| **Acceptance Criteria** | Claimed absolute "zero vulnerabilities". | Security gates must be measurable and realistic. | **Corrected:** Measurable gate: No unresolved Critical or High findings after independent review; Medium/Low documented with approved risk treatment. |
| **Operational Scope** | Project configured for local development. | Maharashtra-wide product scope. | **Corrected:** Documented statewide implications (district licensing variations, language coverage, logistics radiuses) without claiming statewide operational coverage currently exists. |

---

## 7. Evidence Classification Summary

- **Verified Codebase Facts:** 3-tier structure, 147 passing tests, untouched fruit models, gated leaf candidate, exact roles (`ROLE_FARMER`, `ROLE_EXPERT`, `ROLE_ADMIN`; no `ROLE_USER`), complete absence of marketplace entities.
- **Proposals Pending Implementation:** Data models `V3`–`V8`, marketplace endpoints, consent engine, bidding engine, order workflows, and payment contracts.
- **Decisions Pending Approval:** Fund-flow model (Direct vs Platform collection), seller verification authority, catalog curation governance, algorithmic matching weights, and expert SLA targets (detailed in Report 5).

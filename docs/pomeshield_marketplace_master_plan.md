# PomeShield Marketplace — Master Plan & Authoritative Architecture Specification

**Document:** `docs/pomeshield_marketplace_master_plan.md`<br>
**Phase:** Phase 1 (Architecture and Documentation Approval — Documentation-Only)<br>
**Revision Date:** October 2026<br>
**Status:** Authoritative Master Document for Mentor Review<br>
**Auditor:** Senior Software Architect, Security Specialist & Systems Reviewer<br>

---

## 1. Document Index & Navigation

This master plan serves as the authoritative, canonical entry point to the complete PomeShield Marketplace system specification. For detailed architectural, relational, API, and security specifications, refer to the five linked companion documents:

- [**Report 1: Current Architecture Baseline**](pomeshield_marketplace_current_architecture.md) — *Verified codebase inspection across frontend, backend, AI microservice, storage, and existing tests.*
- [**Report 2: Entity & Relational Migration Proposal**](pomeshield_marketplace_entity_and_migration_proposal.md) — *Relational data model, canonical lifecycle statuses, constraints, and unique migration roadmap (`V3`–`V8`).*
- [**Report 3: API Specification**](pomeshield_marketplace_api_specification.md) — *Verified existing routes vs. proposed marketplace endpoints, request/response contracts, per-request authorization, and error envelopes.*
- [**Report 4: Security, Privacy & Statutory Governance**](pomeshield_marketplace_security_and_privacy.md) — *Five-tier consent architecture, per-request IDOR defense, agrochemical statutory compliance, role preservation, and payment risk models.*
- [**Report 5: Phased Implementation Roadmap**](pomeshield_marketplace_phased_implementation_plan.md) — *Seven implementation phases, dependencies, acceptance criteria, regression checks, and decision gates.*

> [!CAUTION]
> **Strict Protection Boundary:** This is a **documentation-only deliverable**. Marketplace implementation, database migrations, package installations, configuration updates, and model retraining have **NOT** been authorized. Development remains strictly halted at **Decision Gate 1**.

---

## 2. Project Context & Central User Journey

PomeShield is an existing pomegranate crop-health application designed to help farmers scan crop photographs, understand possible diseases, receive bilingual advisory guidance (English and Marathi), review historical scans, and obtain human expert assistance when diagnoses are uncertain.

The planned marketplace **extends this existing workflow rather than replacing it**. The diagnostic crop-health system continues to operate independently.

```mermaid
sequenceDiagram
    autonumber
    actor Farmer as Farmer
    participant App as PomeShield Platform
    participant AI as AI Diagnostic Service
    participant Expert as Agricultural Expert
    actor Seller as Verified Seller

    Farmer->>App: 1. Uploads crop photograph (Fruit or Leaf)
    App->>AI: Dispatches image to AI Service
    AI-->>App: Returns prediction (XGBoost + Ridge), agreement & confidence
    App-->>Farmer: 2. Displays diagnosis & ICAR-NRCP advisory guidance
    opt Uncertain / Conflicting Diagnosis
        App->>Expert: Routes to expert triage queue (REVIEW_REQUIRED)
        Expert-->>App: Verifies or overrides diagnosis
    end
    opt Farmer Needs Commercial Inputs
        Farmer->>App: 3. Voluntarily initiates Treatment Request from scan
        App->>App: 4. Recommends eligible, verified nearby sellers server-side (ZERO seller data disclosure)
        Farmer->>App: 5. Reviews recipient sellers & grants explicit, field-level consent
        App-->>Seller: 6. Request becomes visible in authorized seller's inbox
        Seller->>App: 7. Submits itemized quotation (Offer)
        Farmer->>App: 8. Compares competing offers (prices, stock, fulfillment)
        Farmer->>App: 9. Accepts winning offer & places Order
        Seller->>App: 10. Fulfills order (Shop Pickup via OTP or Seller Delivery)
        Farmer->>Seller: 11. Payment execution (Direct Cash on Pickup / Direct UPI)
    end
```

---

## 3. Verified Current Architecture & Fruit-Model Protection Boundary

### 3.1 Verified System Architecture (Repository Evidence)
- **Frontend (`frontend/`):** React 19, TypeScript, Vite 8, React Router 7, Axios ($30\text{s}$ timeout), Framer Motion, Lucide Icons. Bilingual toggle natively managed via [`LanguageContext.tsx`](../frontend/src/context/LanguageContext.tsx) in English (`en`) and Marathi (`mr`).
- **Main Backend (`backend/`):** Spring Boot 3.3.5 running on Java 21 LTS. Stateless Spring Security 6 filter chain with JJWT 0.12.6 and `BCryptPasswordEncoder(12)`. Local file storage in `./storage/uploads` with MIME verification and path normalization in [`FileStorageService.java`](../backend/src/main/java/com/pomegranate/backend/service/FileStorageService.java). Diagnostic reports generated via OpenPDF 2.0.3 using TrueType Devanagari fonts ([`mangal.ttf`](../backend/src/main/resources/fonts/mangal.ttf)). WebClient communication with FastAPI with $5\text{s}$ connect and $30\text{s}$ read timeouts.
- **AI Microservice (`ai-service/`):** Python 3.14 FastAPI service with MobileNetV2 GAP ($1280\text{-d}$ embeddings), dual-classifier architecture (XGBoost + Ridge Classifier) across 5 fruit classes, and Grad-CAM explainability.
- **Database & Migrations (`backend/src/main/resources/db/migration/`):** PostgreSQL 15+ managed via Flyway. Inspection confirms exactly two migrations exist: `V1__init_schema.sql` and `V2__seed_data.sql`.
- **Existing Test Suites:** 48 backend JUnit tests, 64 pytest tests in `ai-service`, and 35 frontend Vitest tests pass in the baseline repository.

### 3.2 Explicit Fruit-Model Protection Boundary
1. **Model Weights Locked:** All 6 fruit model files in `ai-service/models/fruit/` must remain untouched and match the SHA-256 checksums in `ai-service/models/production_backup_stable/`.
2. **Experimental Leaf Candidate Gated:** The leaf candidate model in `ai-service/models/leaf/candidate/` must remain isolated and disabled by default (`settings.enable_experimental_leaf_track: false`). Standard leaf uploads route to expert triage.
3. **Decoupled Diagnostics:** Computer vision predictions are statistical indicators, **never statutory prescriptions**. Low-confidence or conflicting predictions (`REVIEW_REQUIRED`) cannot trigger automated chemical orders without agronomist (`ROLE_EXPERT`) review.
4. **Severity Integrity:** Automated pixel-level lesion surface quantification is marked `SEVERITY_UNAVAILABLE` on current baseline datasets due to lack of validated segmentation masks. Chemical dosages must never be automated from unvalidated severity calculations.

---

## 4. Canonical Roles & Dynamic Dual-Authority Architecture

### 4.1 Verified Repository Roles
Inspection of [`Role.java`](../backend/src/main/java/com/pomegranate/backend/entity/Role.java) and [`V1__init_schema.sql`](../backend/src/main/resources/db/migration/V1__init_schema.sql) confirms the verified roles are strictly:
- `ROLE_FARMER` (Default for all registered users)
- `ROLE_EXPERT`
- `ROLE_ADMIN`
*(There is no `ROLE_USER` in the repository).*

### 4.2 Architectural Resolution: Dynamic Dual Authorities
Agricultural input retailers in Maharashtra pomegranate districts are frequently cultivators who need to scan crops and view their own farm histories. Overwriting `users.role` with `ROLE_SELLER` would destroy their farmer capabilities.

```mermaid
flowchart TD
    User["Registered User (users.role = 'ROLE_FARMER')"] --> Apply["Submit Application (POST /api/v1/sellers/apply)"]
    Apply --> Pending["Staged in seller_applications (Status: 'SUBMITTED')<br/>User retains ONLY 'ROLE_FARMER'"]
    Pending --> AdminReview["Admin Review (PATCH /api/v1/admin/seller-applications/{id}/review)"]
    AdminReview -->|Approved| CreateSeller["Create sellers profile (user_id, is_active=true)<br/>users.role remains 'ROLE_FARMER'"]
    CreateSeller --> AuthFilter["JwtAuthenticationFilter / CustomUserDetailsService"]
    AuthFilter --> DualAuth["Dynamically assign authorities:<br/>['ROLE_FARMER', 'ROLE_SELLER']"]
    AdminReview -->|Suspended| SuspendSeller["sellers.is_active = false"]
    SuspendSeller --> FarmerOnly["Authorities revert immediately to:<br/>['ROLE_FARMER']"]
```

**Implementation-Supported Role Strategy:**
1. In [`JwtAuthenticationFilter.java`](../backend/src/main/java/com/pomegranate/backend/security/JwtAuthenticationFilter.java), `userDetailsService.loadUserByUsername(username)` is called on **every authenticated request**.
2. [`CustomUserDetailsService.java`](../backend/src/main/java/com/pomegranate/backend/security/CustomUserDetailsService.java) is extended to inject `SellerRepository`.
3. If `sellerRepository.findByUserIdAndIsActiveTrue(user.getId())` is present, `CustomUserDetailsService` grants **both** `ROLE_FARMER` and `ROLE_SELLER` authorities.
4. **Safety Invariants:**
   - Submitting an application creates a record in `seller_applications` with canonical status `SUBMITTED`; user retains unprivileged `ROLE_FARMER`.
   - Administrative approval creates an active profile in `sellers(is_active=true)`.
   - Administrative suspension (`sellers.is_active = false`) immediately revokes selling permissions without locking the user out of their personal farm scans.

---

## 5. Canonical Status Vocabulary & State Transitions

To prevent cross-document contradictions, all six documents adhere to this single canonical vocabulary:

| Lifecycle Domain | Canonical Statuses | Initial State | Terminal States | Authorized Actors |
| :--- | :--- | :---: | :---: | :--- |
| **Seller Application** | `SUBMITTED`, `UNDER_REVIEW`, `APPROVED`, `REJECTED`, `SUSPENDED` | `SUBMITTED` | `APPROVED`, `REJECTED` | Applicant submits (`SUBMITTED`); Admin transitions to `UNDER_REVIEW`, `APPROVED`, `REJECTED`, `SUSPENDED`. |
| **Seller Account** | `is_active = true`, `is_active = false` | `false` | N/A | Admin activates upon approval; deactivates upon suspension. |
| **Product Master** | `ACTIVE`, `INACTIVE` | `ACTIVE` | `INACTIVE` | Admin toggles regulatory approval status. |
| **Treatment Request** | `MATCHING`, `CONSENT_PENDING`, `OFFERS_OPEN`, `ORDERED`, `EXPIRED`, `CANCELLED` | `MATCHING` | `ORDERED`, `EXPIRED`, `CANCELLED` | Farmer initiates (`MATCHING`), confirms consent (`OFFERS_OPEN`), accepts quote (`ORDERED`), cancels (`CANCELLED`); System expires (`EXPIRED`). |
| **Seller Offer** | `SUBMITTED`, `ACCEPTED`, `REJECTED`, `EXPIRED`, `WITHDRAWN` | `SUBMITTED` | `ACCEPTED`, `REJECTED`, `EXPIRED`, `WITHDRAWN` | Authorized seller submits (`SUBMITTED`), withdraws (`WITHDRAWN`); Farmer accepts (`ACCEPTED`); Competing offers become `REJECTED`. |
| **Order Lifecycle** | `PLACED`, `CONFIRMED`, `READY_FOR_PICKUP`, `OUT_FOR_DELIVERY`, `DELIVERED`, `COMPLETED`, `CANCELLED` | `PLACED` | `COMPLETED`, `CANCELLED` | Farmer places (`PLACED`); Seller confirms/dispatches; Counter OTP verification completes (`COMPLETED`). |
| **Payment Status** | `PENDING`, `SETTLED_OFFLINE`, `GATEWAY_SUCCESS`, `FAILED`, `REFUNDED` | `PENDING` | `SETTLED_OFFLINE`, `GATEWAY_SUCCESS`, `REFUNDED` | Direct seller confirms offline cash (`SETTLED_OFFLINE`); Verified gateway webhook confirms (`GATEWAY_SUCCESS`). |
| **Crop-History Consent**| `is_revoked = false`, `is_revoked = true` (with `valid_until`) | Active | Revoked / Expired | Farmer grants; Farmer revokes (`is_revoked = true`); System expires past `valid_until`. |

---

## 6. Farmer Consent, Matching & Crop-History Privacy

### 6.1 Five Distinct Permission Tiers
1. **Tier 1 — Seller Recommendation (Zero Disclosure):** Server matches candidate sellers based on proximity and inventory. **Zero farmer data is disclosed to sellers.**
2. **Tier 2 — Recipient Confirmation:** Farmer reviews candidate sellers and selects specific recipients.
3. **Tier 3 — Treatment Request Disclosure:** Discloses requested inputs, crop stage, and general taluka. Redacts coordinates, street address, and photos unless explicitly consented in `farmer_consents`.
4. **Tier 4 — Full Crop-History Access (Separate Unbundled Opt-In):** Dedicated opt-in entity (`farmer_crop_history_consents`). Time-bound (tentative proposal: 14 days), purpose-bound, and scoped (`ALL_PLOTS` or `SPECIFIC_PLOT_ONLY`).
5. **Tier 5 — Order Fulfillment Access:** Winning seller receives delivery and contact details required for fulfillment and statutory tax invoicing.

### 6.2 Per-Request Server-Side IDOR & Parameter-Tampering Defense
Every request to inspect a farmer's crop history (`GET /api/v1/seller/farmers/{farmerId}/crop-history`) executes strict server-side validation:
1. Extracts `authenticated_seller_id` directly from the authenticated JWT principal.
2. Queries `farmer_crop_history_consents` where:
   `farmer_user_id = :farmerId` AND `seller_id = :authenticated_seller_id` AND `is_revoked = false` AND `valid_until > CURRENT_TIMESTAMP`.
3. If zero rows match, terminates immediately with `403 Forbidden`. Tampering with `farmerId` in the URL fails automatically.
4. Dynamically watermarks streamed historical images: `"Disclosed to: [Seller Name] | Confidential"`.
5. Logs every access in `request_disclosure_logs`.
6. Revocation blocks all future queries; anti-scraping rate limits (30 req/min) prevent bulk historical harvesting.

---

## 7. Product Catalog & Agricultural Safety Boundaries

The catalog supports an extensible 5-category architecture:
1. **Crop Protection (Pesticides, Fungicides, Bactericides):** Governed by the *Insecticides Act 1968*. Requires CIBRC registration numbers, toxicity bands, and Pre-Harvest Intervals (PHI).
2. **Fertilizers:** Bulk chemical and organic fertilizers under the *Fertilizer (Control) Order 1985 (FCO)*.
3. **Micronutrients:** Formulations under FCO standards.
4. **Bio-stimulants:** Formulations under FCO amendments.
5. **Other Agricultural Inputs:** Traps, pruning sealants, growth regulators, bio-agents, and sprayers.

**Agricultural Safety Boundaries:**
- All chemical names, application rates, dosages, and PHI days in documentation are labeled as illustrative proposals pending formal validation by certified agronomists and regulatory gazettes.
- AI diagnoses never automate chemical purchases; high-risk and uncertain diagnoses require agronomist (`ROLE_EXPERT`) review.
- Sellers can list products only in categories for which they hold verified statutory licenses (`seller_category_authorizations`).

---

## 8. Orders, Fulfillment & Payment Governance

### 8.1 Commercial Workflow
`Treatment Request` $\rightarrow$ `Eligible Seller Visibility` $\rightarrow$ `Seller Offer` $\rightarrow$ `Farmer Comparison` $\rightarrow$ `Offer Acceptance` $\rightarrow$ `Order (Frozen Snapshots)` $\rightarrow$ `Fulfillment (Pickup OTP / Delivery)` $\rightarrow$ `Payment Execution`.

- **Frozen Snapshots:** `order_items` captures brand name, chemical composition, pack size, batch number, and unit price as an immutable snapshot.
- **Counter Pickup OTP:** 6-digit server-generated OTP known only to the farmer; seller inputs OTP to complete pickup.

### 8.2 Payment Boundaries & Approval Gates
- **MVP Direction (Direct Seller Payment):** Supports Shop Pickup or Seller Delivery with direct payment between farmer and retailer (Cash on Pickup, Cash on Delivery, Direct Merchant UPI). PomeShield records order/payment status without pretending the platform has processed or escrowed funds.
- **Online Gateway & Platform Collection (Deferred):** Platform-integrated payment collection, gateway webhooks, split settlements, refunds, and commissions are classified as an **unresolved decision pending legal, commercial, and payment-provider approval** (requires compliance with RBI Payment Aggregator Guidelines 2020 and nodal escrow accounts).
- **PCI-DSS Compliance:** The platform will never collect, process, or store credit/debit card numbers, CVVs, or net banking passwords.

---

## 9. Migration Planning & Enterprise Recovery Strategy

### 9.1 Verified Existing Migrations vs. Unique Marketplace Roadmap
Inspection of `backend/src/main/resources/db/migration/` confirms existing history:
- `V1__init_schema.sql` (Existing Core Baseline)
- `V2__seed_data.sql` (Existing Baseline Seed Data)

The unique, ordered Flyway migration sequence reserved for future development is:
- `V3__marketplace_seller_applications_and_profiles.sql` (Phase 2: Applications, Profiles, Licenses)
- `V4__marketplace_product_catalog_and_inventory.sql` (Phase 3: Categories, Products, Label Instructions, Category Authorizations, Inventories)
- `V5__marketplace_treatment_requests_and_consent.sql` (Phase 4: Requests, Consents, Full History Grants, Matching, Logs)
- `V6__marketplace_offers_and_bidding.sql` (Phase 5: Offers & Quotation Items)
- `V7__marketplace_orders_and_fulfillment.sql` (Phase 6: Orders, Frozen Snapshots, Fulfillment OTPs)
- `V8__marketplace_payments_and_reconciliation.sql` (Phase 6: Payment Accounting & Gateway Webhook Logs)

### 9.2 Enterprise Recovery Strategy
- Deployed migrations are immutable.
- Production and staging deployments require pre-migration PostgreSQL binary dumps (`pg_dump -Fc`) and WAL point-in-time recovery (PITR) baselines.
- Anomalies are remediated via non-destructive forward-repair migrations or application feature flags (`app.marketplace.enabled: false`). Blanket `DROP TABLE ... CASCADE` scripts in deployed environments are strictly prohibited.

---

## 10. Implementation-Ready Roadmap (All 7 Phases)

### Phase 1: Architecture and Documentation Approval
- **Goal & Scope:** Complete architectural baseline inspection; correction of privilege escalation, role preservation, migration sequencing, canonical vocabulary, and consent privacy; delivery of master documentation suite.
- **Prerequisites:** Access to existing codebase and test manifests.
- **Deliverables:** Master plan and 5 companion reports in `docs/`.
- **Regression Checks:** Verification that all 147 baseline tests pass; fruit model checksums match backup.
- **Acceptance Criteria:** All documentation files cross-checked, consistent, and approved.
- **Approval Gate:** **Decision Gate 1 (Current Stop Point):** Explicit mentor review and approval.

### Phase 2: Seller Application and Verification
- **Goal & Scope:** Unprivileged seller application intake (`seller_applications`), statutory document ingestion (`seller_licenses`), and administrative approval portal.
- **Prerequisites:** Decision Gate 1 approval.
- **Deliverables:** Migration `V3`, entity classes, `SellerController`, `AdminSellerController`, `SellerApplicationPage`, `AdminSellerReviewQueuePage`.
- **Proposed DB & API:** Migration `V3`; `POST /api/v1/sellers/apply` (status: `SUBMITTED`), `POST /licenses`, `GET /admin/seller-applications`, `PATCH /review`.
- **Security & Privacy:** Dynamic dual-authority resolution; `ROLE_FARMER` capabilities preserved; MIME checks on license uploads.
- **Test Strategy:** JUnit tests for application state machine; security tests verifying unapproved applicants cannot access seller endpoints.
- **Regression Checks:** Full backend suite (`mvn test`) asserting existing scan and auth workflows pass.
- **Acceptance Criteria:** Retailer submits application; admin approves seller without stripping farmer access.
- **Approval Gate:** Decision Gate 2a (Admin verification safety sign-off).

### Phase 3: Product Catalogue and Inventory
- **Goal & Scope:** Master agricultural input catalog across 5 categories, product label instructions, category authorizations, and seller inventory pricing.
- **Prerequisites:** Phase 2 completion.
- **Deliverables:** Migration `V4`, `ProductCategory`, `Product`, `ProductLabelInstruction`, `SellerCategoryAuthorization`, `SellerInventory`, `ProductController`, `SellerInventoryPage`.
- **Proposed DB & API:** Migration `V4`; `GET /api/v1/products`, `GET /products/{id}`, `GET /seller/inventory`, `POST /seller/inventory`.
- **Security & Privacy:** Category Authorization Guard (`403 Forbidden` if stocking unauthorized categories); selling price $\le$ MRP check.
- **Test Strategy:** Validation of price boundaries; catalog search query performance tests.
- **Regression Checks:** Bilingual advisory endpoints (`/api/v1/advisory/**`) remain unaffected.
- **Acceptance Criteria:** Verified sellers can stock authorized categories; farmers can inspect approved label instructions and PHI days.
- **Approval Gate:** Decision Gate 2b (Agronomic expert review of master product formulations).

### Phase 4: Treatment Requests and Farmer Consent
- **Goal & Scope:** Treatment request creation, server-side seller matching, recipient confirmation, request-specific consent, and separate full crop-history consent with IDOR defense.
- **Prerequisites:** Phase 3 completion.
- **Deliverables:** Migration `V5`, request entities, consent entities, `TreatmentRequestController`, `SellerInboxController`, `ConfirmRecipientsModal`, `CropHistoryConsentModal`.
- **Proposed DB & API:** Migration `V5`; `POST /treatment-requests`, `GET /recommendations`, `POST /consent`, `POST /crop-history-consent`, `DELETE /crop-history-consent/{id}`, `GET /seller/inbox/requests`, `GET /seller/farmers/{id}/crop-history`.
- **Security & Privacy:** Zero pre-consent disclosure; per-request server-side authorization joining seller ID and active consent; dynamic watermarking on historical scans.
- **Test Strategy:** Security penetration tests asserting unauthorized sellers receive `403` when altering `farmerId` (IDOR defense); field redaction unit tests.
- **Regression Checks:** Personal scan history (`/api/v1/scans`) remains private to the owning farmer.
- **Acceptance Criteria:** Farmer creates request, reviews recommended sellers, grants granular consent; authorized sellers see only permitted fields.
- **Approval Gate:** Decision Gate 3a (Privacy and DPDP compliance sign-off).

### Phase 5: Seller Matching and Offers
- **Goal & Scope:** Quotation submission by authorized sellers, itemized pricing, delivery options, and side-by-side farmer comparison.
- **Prerequisites:** Phase 4 completion.
- **Deliverables:** Migration `V6`, `SellerOffer`, `SellerOfferItem`, `SellerOfferController`, `FarmerOfferController`, `SubmitOfferModal`, `FarmerCompareOffersPage`.
- **Proposed DB & API:** Migration `V6`; `POST /seller/inbox/requests/{id}/offers`, `GET /treatment-requests/{id}/offers`, `POST /offers/{id}/accept`.
- **Security & Privacy:** Offers locked to seller catalog MRP; offer acceptance transitions competing quotes to `REJECTED`.
- **Test Strategy:** Concurrency tests ensuring race conditions cannot produce double-acceptance of offers.
- **Regression Checks:** Diagnostic prediction endpoints operate with unchanged inference latency.
- **Acceptance Criteria:** Seller submits itemized quote; farmer compares quotes and accepts winning offer.
- **Approval Gate:** Decision Gate 3b (Commercial bidding rules sign-off).

### Phase 6: Orders and Fulfillment
- **Goal & Scope:** Order conversion, immutable frozen price snapshots, fulfillment tracking, pickup OTP verification, offline direct payments, and gateway integration architecture.
- **Prerequisites:** Phase 5 completion.
- **Deliverables:** Migrations `V7` and `V8`, `Order`, `OrderItem`, `OrderFulfillment`, `Payment`, `PaymentTransaction`, `OrderController`, `PaymentController`, `OrderTrackingPage`.
- **Proposed DB & API:** Migrations `V7` & `V8`; `GET /orders`, `PATCH /orders/{id}/status`, `POST /verify-pickup`, `POST /payments/initiate`, `POST /payments/webhook`.
- **Security & Privacy:** Counter pickup protected via 6-digit OTP; frozen snapshots of purchased items; PCI-DSS compliance; webhook HMAC verification and idempotency keys.
- **Test Strategy:** Order state machine lifecycle tests; payment webhook signature and replay-attack tests.
- **Regression Checks:** PDF bulletin generation (`/api/v1/scans/{id}/report`) remains operational.
- **Acceptance Criteria:** Farmer completes order with pickup OTP; offline direct cash payment recorded; online gateway intent handled idempotently.
- **Approval Gate:** Decision Gate 3c (Financial and tax compliance sign-off).

### Phase 7: Notifications, Hardening, and End-to-End Validation
- **Goal & Scope:** In-app notification polling/badges, API rate limiting, independent OWASP security penetration testing, and full-stack regression verification.
- **Prerequisites:** Phase 6 completion.
- **Deliverables:** Notification services, rate-limiting filters, penetration testing report, runbooks.
- **Security Acceptance Gate:**
  - **Zero unresolved Critical or High severity vulnerabilities** in static (SAST) and dynamic (DAST) penetration testing.
  - All **Medium and Low severity findings formally documented** with approved risk treatment plans.
- **Test Strategy:** Execution of complete full-stack regression suites:
  - Backend: `mvn clean test` (100% pass across all existing + new tests).
  - AI Service: `python -m pytest ai-service/tests` (64/64 pass).
  - Frontend: `npm run test` (100% pass).
- **Approval Gate:** **Decision Gate 4 (Final Pre-Deployment Sign-off):** Comprehensive stakeholder, legal, and mentor sign-off before staging or production deployment.

---

## 11. Mentor-Review Verification Checklist

Use this checklist during review to verify compliance with architectural standards:

- [ ] **Fruit Model Safety:** Confirm fruit model artifacts (`ai-service/models/fruit/`) have zero modifications and matching SHA-256 checksums.
- [ ] **Leaf Isolation:** Confirm the experimental leaf candidate remains gated (`enable_experimental_leaf_track: false`).
- [ ] **Role Preservation:** Confirm applicant registration defaults to `ROLE_FARMER` (no `ROLE_USER`) and that seller approval preserves farmer capabilities via dynamic dual authorities.
- [ ] **Migration Sequence:** Confirm migrations are uniquely ordered `V3` through `V8` without version reuse or destructive rollbacks.
- [ ] **Canonical Statuses:** Confirm application status uses canonical `SUBMITTED`, `UNDER_REVIEW`, `APPROVED`, `REJECTED`, `SUSPENDED`.
- [ ] **Consent Decoupling:** Confirm treatment request sharing and full crop-history sharing are separate permissions.
- [ ] **Anti-Tampering & IDOR Defense:** Confirm `GET /api/v1/seller/farmers/{farmerId}/crop-history` enforces per-request server-side authorization matching the authenticated seller ID.
- [ ] **Product Category Extensibility:** Confirm the catalog explicitly includes "other agricultural inputs" alongside pesticides, fertilizers, and micronutrients.
- [ ] **Regulatory Honesty:** Confirm all chemical dosages, PHI days, and treatment rules are labeled as illustrative proposals pending agronomist validation.
- [ ] **Payment Governance:** Confirm direct-to-seller settlement is recommended for MVP, while platform collection and escrow are marked as unresolved decisions pending legal review.
- [ ] **Measurable Security Gate:** Confirm measurable vulnerability standards (no unresolved Critical/High findings) replace unmeasurable absolute claims.

---

## 12. Explicit Implementation & Deployment Status Confirmation

> **FORMAL STATUS STATEMENT:**<br>
> Development, database migrations, package installations, configuration updates, and model retraining have **NOT** been authorized and have **NOT** occurred.<br>
> The PomeShield platform remains in its verified baseline state. All marketplace capabilities exist solely as documented specifications awaiting mentor approval at **Decision Gate 1**.

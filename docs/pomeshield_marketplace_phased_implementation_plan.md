# PomeShield Architecture & Marketplace Audit — Report 5: Phased Implementation Plan

**Document:** `docs/pomeshield_marketplace_phased_implementation_plan.md`<br>
**Phase:** Phase 1 (Strictly Read-Only Architecture Audit & Documentation Revision)<br>
**Revision Date:** October 2026<br>
**Status:** Final Documentation Revision (Documentation-Only)<br>
**Auditor:** Senior ML Systems & Software Architect<br>

---

## 1. Executive Summary

This report establishes the engineering roadmap for extending PomeShield into an agricultural support and marketplace platform across **Maharashtra**.

The revised implementation roadmap:
- Fully resolves all audit findings (eliminating privilege escalation, establishing unique migration versions `V3`–`V8`, enforcing multi-category statutory compliance, preserving farmer capabilities for retailers, and establishing granular crop-history consent with IDOR defense).
- Breaks development down into **seven sequential, dependency-aware phases**.
- Classifies business and architectural decisions into **Finalized Product Decisions** versus **Proposals Pending Mentor / Legal / Qualified Expert Validation**.
- Replaces blanket table drops with enterprise backup and non-destructive forward-repair planning.
- Replaces absolute claims with measurable security acceptance gates.
- Enforces strict **Decision Gates** halting development until explicit approval is granted.

> [!CAUTION]
> In accordance with the non-negotiable rules of Phase 1, **no code, database migrations, configuration files, or model artifacts have been modified or executed**. Implementation will begin only upon explicit user and mentor sign-off.

---

## 2. Revised Phased Implementation Roadmap Overview

```mermaid
flowchart TD
    P1["Phase 1:<br/>Read-Only Audit & Documentation Revision<br/>(COMPLETED)"] --> Gate1{"Decision Gate 1:<br/>Mentor Documentation Approval"}
    Gate1 -->|Approved| P2["Phase 2:<br/>Seller Onboarding, Applications & Verification (V3)"]
    P2 --> P3["Phase 3:<br/>Governed Input Catalog & Seller Inventory (V4)"]
    P3 --> Gate2{"Decision Gate 2:<br/>Catalog & Licensing Validation"}
    Gate2 -->|Approved| P4["Phase 4:<br/>Treatment Requests, Matching & Consent (V5)"]
    P4 --> P5["Phase 5:<br/>Seller Offers, Bidding & Comparison (V6)"]
    P5 --> P6["Phase 6:<br/>Orders, Fulfillment & Payment Workflows (V7, V8)"]
    P6 --> Gate3{"Decision Gate 3:<br/>Security & Payment Compliance Audit"}
    Gate3 -->|Approved| P7["Phase 7:<br/>Notifications, Security Hardening & End-to-End Tests"]
    P7 --> Gate4{"Decision Gate 4:<br/>Final Pre-Deployment Sign-off"}
```

---

## 3. Phase-by-Phase Technical Specifications

### Phase 1: Read-Only Audit & Documentation Revision (Current Phase)
- **Status:** **Completed (Documentation-Only).**
- **Scope:** Complete architectural audit; correction of privilege escalation vulnerability, unique migration sequencing (`V3`–`V8`), extensible product-category modeling (including other agricultural inputs), role preservation for farmer-retailers, and five-tier consent structure with IDOR defense; creation of revised documentation suite.
- **Artifacts:** Revised `docs/pomeshield_marketplace_*.md`.
- **Modifications to Application Code:** Zero.

---

### Phase 2: Seller Onboarding, Application Workflow & Statutory Verification
- **Primary Objective:** Build unprivileged seller application submission, statutory license document ingestion (Insecticides Act 1968, FCO 1985), and administrative verification workflows that preserve existing farmer capabilities.
- **Dependencies:** Decision Gate 1 (Mentor approval of Phase 1 documents).
- **Proposed Database Changes:** Unique migration `V3__marketplace_seller_applications_and_profiles.sql` (Creates `seller_applications`, `sellers`, `seller_licenses`).
- **Proposed Backend API:**
  - `POST /api/v1/sellers/apply` (Creates application in `SUBMITTED` state; role remains `ROLE_FARMER`).
  - `POST /api/v1/sellers/applications/{id}/licenses` (Uploads statutory documents).
  - `GET /api/v1/admin/seller-applications` (Admin review queue).
  - `PATCH /api/v1/admin/seller-applications/{id}/review` (Approves application, creates `sellers` row, grants `ROLE_SELLER` dynamically in `CustomUserDetailsService` while preserving underlying `ROLE_FARMER`).
- **Proposed Frontend UI:** `SellerApplicationPage.tsx`, `AdminSellerReviewQueuePage.tsx`.
- **Security & Privacy Requirements:**
  - Zero privilege escalation: public submission never grants seller role.
  - License files stored via `FileStorageService` with strict MIME and path normalization.
- **Testing Strategy:** JUnit tests for state transitions (`SUBMITTED` $\rightarrow$ `APPROVED` / `REJECTED`) and verification that approved sellers can still access `/api/v1/scans`; Vitest tests for document uploader and admin actions.
- **Required External Approvals:** Mentor sign-off on admin verification workflow.
- **Recovery & Rollback:** Non-destructive forward-repair or isolated staging down-scripts; pre-migration database snapshot.

---

### Phase 3: Governed Multi-Category Input Catalog, Eligibility Rules & Seller Inventory
- **Primary Objective:** Implement the multi-category input master catalog (fungicides, bactericides, fertilizers, micronutrients, bio-stimulants, and other agricultural inputs), label instructions, category authorizations, and seller inventory pricing.
- **Dependencies:** Phase 2 completion.
- **Proposed Database Changes:** Unique migration `V4__marketplace_product_catalog_and_inventory.sql` (Creates `product_categories`, `products`, `product_label_instructions`, `seller_category_authorizations`, `seller_inventories`).
- **Proposed Backend API:**
  - `GET /api/v1/products` (Filters by category, target disease, toxicity band, crop).
  - `GET /api/v1/products/{id}` (Label instructions, PHI days, contraindications).
  - `GET /api/v1/seller/inventory` & `POST /api/v1/seller/inventory` (Price and stock management).
- **Proposed Frontend UI:** `ProductCatalogPage.tsx`, `SellerInventoryPage.tsx`.
- **Security & Regulatory Safeguards:**
  - Category Authorization Check: Seller can stock Category X **only** if holding active `seller_category_authorizations`.
  - Selling price must be $\le$ MRP and $>0$.
  - Mandatory rendering of toxicity bands and Pre-Harvest Interval (PHI) days.
  - All treatment and regulatory rules labeled as illustrative proposals pending qualified expert validation.
- **Testing Strategy:** Validation of price boundaries; catalog search query performance tests.
- **Required External Approvals:** Agronomic expert and regulatory sign-off on master product data and label instructions.

---

### Phase 4: Consent-Driven Farmer Requests, Seller Recommendations & Crop-History Permissions
- **Primary Objective:** Build treatment RFQs, server-side matching recommendation, recipient confirmation, request-specific consent, separate full crop-history permissions, and seller request inboxes with per-request IDOR defense.
- **Dependencies:** Phase 3 completion.
- **Proposed Database Changes:** Unique migration `V5__marketplace_treatment_requests_and_consent.sql` (Creates `treatment_requests`, `treatment_request_items`, `farmer_consents`, `consent_disclosure_grants`, `farmer_crop_history_consents`, `seller_matches`, `request_disclosure_logs`).
- **Proposed Backend API:**
  - `POST /api/v1/treatment-requests` (Initiates RFQ in `MATCHING` state; zero seller data disclosure).
  - `GET /api/v1/treatment-requests/{id}/recommendations` (Server-side candidate matching).
  - `POST /api/v1/treatment-requests/{id}/consent` (Farmer confirms recipient sellers and field disclosure flags).
  - `POST /api/v1/treatment-requests/{id}/crop-history-consent` (Separate explicit opt-in for multi-year crop history).
  - `DELETE /api/v1/farmer/consents/crop-history/{grantId}` (Immediate revocation of history access).
  - `GET /api/v1/seller/inbox/requests` & `GET /api/v1/seller/inbox/requests/{id}` (Filtered seller inbox).
  - `GET /api/v1/seller/farmers/{farmerId}/crop-history` (Per-request server-side authorization check against IDOR; dynamic watermarking).
- **Proposed Frontend UI:** `CreateTreatmentRequestPage.tsx`, `ConfirmRecipientsModal.tsx`, `CropHistoryConsentModal.tsx`, `SellerInboxPage.tsx`.
- **Security & Privacy Safeguards:**
  - Zero Pre-Consent Leakage: Recommended sellers receive no farmer identification until confirmed.
  - Strict server-side joins on `consent_disclosure_grants` and `farmer_crop_history_consents` matching the authenticated seller ID.
  - Parameter tampering / IDOR blocked server-side (`403 Forbidden`).
  - Immutable audit logging in `request_disclosure_logs`.
- **Testing Strategy:** Automated security tests asserting unauthorized sellers cannot access unshared requests or ungranted crop histories by altering path parameters.
- **Required External Approvals:** Legal/privacy review of consent disclosures and DPDP compliance.

---

### Phase 5: Seller Bidding, Itemized Offers & Farmer Comparison
- **Primary Objective:** Allow authorized sellers to submit itemized price quotations and enable farmers to compare competing offers side-by-side.
- **Dependencies:** Phase 4 completion.
- **Proposed Database Changes:** Unique migration `V6__marketplace_offers_and_bidding.sql` (Creates `seller_offers`, `seller_offer_items`).
- **Proposed Backend API:**
  - `POST /api/v1/seller/inbox/requests/{requestId}/offers` (Quotation submission).
  - `GET /api/v1/treatment-requests/{id}/offers` (Farmer comparison).
  - `POST /api/v1/treatment-requests/{id}/offers/{offerId}/accept` (Offer acceptance).
- **Proposed Frontend UI:** `SubmitOfferModal.tsx`, `FarmerCompareOffersPage.tsx`.
- **Business & Integrity Rules:**
  - Quoted prices cannot exceed seller's active catalog MRP.
  - Farmer acceptance of an offer automatically transitions competing offers to `REJECTED`.
- **Testing Strategy:** Concurrency tests ensuring race conditions cannot produce double-acceptance of offers.

---

### Phase 6: Orders, Pickup/Delivery Fulfillment & Payment Workflows
- **Primary Objective:** Convert accepted offers into binding commercial orders, manage shop pickup and seller delivery, generate pickup OTPs, and support offline direct payments and online gateway architecture.
- **Dependencies:** Phase 5 completion.
- **Proposed Database Changes:**
  - Unique migration `V7__marketplace_orders_and_fulfillment.sql` (Creates `orders`, `order_items`, `order_fulfillments`).
  - Unique migration `V8__marketplace_payments_and_reconciliation.sql` (Creates `payments`, `payment_transactions`).
- **Proposed Backend API:**
  - `GET /api/v1/orders` & `GET /api/v1/orders/{id}` (Order tracking with frozen snapshots).
  - `PATCH /api/v1/orders/{id}/status` (Fulfillment state machine).
  - `POST /api/v1/orders/{id}/verify-pickup` (OTP counter verification).
  - `POST /api/v1/orders/{id}/payments/initiate` (Offline direct confirmation or Online gateway intent).
  - `POST /api/v1/payments/webhook` (Idempotent signature-verified payment listener).
- **Proposed Frontend UI:** `OrderTrackingPage.tsx`, `SellerFulfillmentPage.tsx`, `PickupVerificationModal.tsx`.
- **Security & Integrity Safeguards:**
  - `OrderItem` stores immutable frozen snapshots of brand name, chemical composition, pack size, and unit price.
  - Counter pickup verified via 6-digit server-generated OTP known only to the farmer.
  - PCI-DSS adherence: zero sensitive card/CVV data stored.
  - Fund flow, escrow, split settlement, refunds, and dispute liability classified as unresolved decisions pending explicit approval.
- **Testing Strategy:** State machine transition tests; payment idempotency and webhook HMAC signature verification tests.
- **Required External Approvals:** Commercial, legal, and payment-provider sign-off on fund-flow model.

---

### Phase 7: Notifications, Security Hardening & End-to-End Verification
- **Primary Objective:** Add in-app notification polling/badges, perform OWASP security penetration testing, conduct full-stack regression sweeps, and establish operational runbooks.
- **Dependencies:** Phase 6 completion.
- **Scope & Activities:**
  - In-app notification polling for quote alerts, order updates, and consent notices.
  - API rate-limiting filters (Bucket4j / Spring Security).
  - Penetration testing targeting IDOR, privilege escalation, and SQL injection.
  - Execution of all full-stack regression suites (Maven backend, Pytest AI service, Vitest frontend).
- **Measurable Security Acceptance Gate:**
  - **No unresolved Critical or High severity findings** in independent static/dynamic security analysis and penetration testing.
  - All **Medium and Low severity findings formally documented** with approved risk treatment plans and scheduled remediation milestones.
- **Required External Approvals:** Decision Gate 4 (Final pre-deployment mentor and stakeholder sign-off).

---

## 4. MVP Release Boundaries & Backlog Prioritization

| Release Tier | Included Features & Workflows | Deferred to Subsequent Releases |
| :--- | :--- | :--- |
| **MVP (Release 1.0)** | 1. Seller registration via unprivileged application staging (`V3`).<br/>2. Manual admin document verification of retail licenses.<br/>3. Master catalog for Maharashtra pomegranate inputs covering pesticides, fertilizers, micronutrients, bio-stimulants, and other agricultural inputs (`V4`).<br/>4. Seller inventory pricing, batch tracking, and stock management.<br/>5. Scan-linked treatment requests.<br/>6. Server-side matching + farmer recipient selection.<br/>7. Explicit, separate full crop-history consent opt-in with IDOR defense (`V5`).<br/>8. Seller bidding & farmer comparison (`V6`).<br/>9. Orders with shop pickup & local seller delivery (`V7`).<br/>10. Offline Direct Cash on Pickup / Cash on Delivery payments (`V8`).<br/>11. In-app notifications & access audit logging. | 1. Automated API integration with State Department of Agriculture portal.<br/>2. Online payment gateway split settlements and escrow collection.<br/>3. 3rd-party logistics (3PL) API integrations (e.g., Shiprocket).<br/>4. Pan-crop agricultural input catalogs (non-pomegranate).<br/>5. SMS / WhatsApp Business API notifications.<br/>6. Farmer credit / financing options. |

---

## 5. Decisions Finalized vs Decisions Requiring Approval

In accordance with mentor directives, tentative metrics and policies are **strictly classified as proposals pending validation**:

| Item # | Decision Area | Status | Recommended Proposal (Pending Validation) | Rationale & Dependencies | Approval Owner |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **1** | **Product Scope** | **FINALIZED** | Support pesticides, fertilizers, micronutrients, bio-stimulants, and extensible other inputs. | Reflects actual agricultural input needs of Maharashtra pomegranate cultivators. | Stakeholders / Mentor |
| **2** | **Seller Onboarding & Role** | **FINALIZED** | Unprivileged application staging (`seller_applications`). Role preservation for farmer-retailers. | Eliminates privilege escalation while preserving personal farm scanning capabilities. | Security / Mentor |
| **3** | **Recipient Confirmation** | **FINALIZED** | Server-side matching recommendation; farmer explicitly confirms recipients before disclosure. | Guarantees zero pre-consent farmer data leakage to candidate sellers. | Privacy / Mentor |
| **4** | **Full Crop-History Access** | **FINALIZED** | Separate, unbundled, time-bound consent grant (`farmer_crop_history_consents`) with IDOR defense. | Protects farmer data sovereignty while enabling agronomic consulting. | Privacy / Mentor |
| **5** | **Initial Geographic Target** | **FINALIZED** | Maharashtra-wide product scope. Development and testing remain strictly local-only. | Matches regional cultivation geography. Public operational launch requires separate gate. | Stakeholders / Mentor |
| **6** | **Payment Collection Entity** | *PENDING APPROVAL* | **Proposal:** Direct-to-Seller Settlement (Cash on Pickup / Direct UPI) for MVP. Platform collection deferred. | Avoids RBI Payment Aggregator licensing, nodal accounts, and escrow liability. | Legal / Financial Review |
| **7** | **Seller Verification Method** | *PENDING APPROVAL* | **Proposal:** Manual administrative document verification against District Agriculture Office records. | State agriculture portal currently lacks public verification APIs. | Agronomic / Ops Lead |
| **8** | **Offer Expiry Window** | *PROPOSAL ONLY* | **Tentative Proposal:** 48 hours validity for seller price quotes. | Agrochemical prices and inventory fluctuate rapidly during disease outbreaks. | Commercial Lead |
| **9** | **Request Expiry Window** | *PROPOSAL ONLY* | **Tentative Proposal:** 7 days validity for unaccepted treatment requests. | Prevents stale RFQs from lingering in seller inboxes. | Commercial Lead |
| **10** | **Commercial Data Retention** | *PROPOSAL ONLY* | **Tentative Proposal:** 7-year retention for completed orders; 30-day purge for unaccepted requests. | Balances statutory GST / commercial tax auditing with DPDP data minimization. | Legal / Tax Counsel |
| **11** | **Expert Escalation SLA** | *PROPOSAL ONLY* | **Tentative Proposal:** Target 12-hour turnaround for uncertain predictions. | Subject to actual agronomist staffing, KVK availability, and working hours. | Agronomic Lead |
| **12** | **Notification Channel** | *PENDING APPROVAL* | **Proposal:** In-app notification polling and badge counts for MVP; SMS/WhatsApp deferred. | Avoids recurring third-party messaging gateway costs during initial pilot. | Technical / Budget Lead |

---

## 6. Implementation Key Decision Gates

Development will not proceed across phase boundaries without explicit verification and approval:

1. **Decision Gate 1 (Current):** Mentor review and sign-off on revised documentation (`docs/pomeshield_marketplace_*.md`) and resolution of open decisions.
2. **Decision Gate 2 (Post-Phase 3):** Agronomic review of master product catalog and verification of seller onboarding safety before opening treatment requests.
3. **Decision Gate 3 (Post-Phase 6):** Security penetration test and payment flow verification before enabling notifications and pilot testing.
4. **Decision Gate 4 (Pre-Deployment):** Final stakeholder, legal, and operational sign-off before any public staging or production release.

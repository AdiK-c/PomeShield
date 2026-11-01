# PomeShield Architecture & Marketplace Audit — Report 4: Security & Privacy Specification

**Document:** `docs/pomeshield_marketplace_security_and_privacy.md`<br>
**Phase:** Phase 1 (Strictly Read-Only Architecture Audit & Documentation Revision)<br>
**Revision Date:** October 2026<br>
**Status:** Final Documentation Revision (Documentation-Only)<br>
**Auditor:** Senior ML Systems & Software Architect<br>

---

## 1. Executive Summary

This report establishes the security, privacy, and regulatory governance framework required to evolve PomeShield into an open multi-tenant agricultural marketplace across **Maharashtra**.

The core tenets of this specification are:
1. **Farmer Data Sovereignty:** The farmer's complete historical crop scan, disease, and orchard metadata remains private by default.
2. **Five Distinct Permission Levels:** Algorithmic recommendation, recipient confirmation, request disclosure, full crop-history access, and order fulfillment access are architecturally separated into distinct, auditable permission boundaries.
3. **Per-Request Server-Side IDOR Defense:** Crop-history access enforces strict server-side authorization matching authenticated seller identity, active farmer consent, declared purpose, expiry, revocation status, and approved plot scope, actively rejecting identifier-tampering.
4. **Prevention of Privilege Escalation & Role Preservation:** Seller onboarding is routed through an unprivileged applicant staging workflow (`ROLE_FARMER`). Seller roles and category-specific listing rights are granted exclusively via administrator review while preserving the retailer's personal farmer scanning capabilities.
5. **Decoupling Diagnostics from Prescription:** Deep learning predictions never automatically authorize chemical sales; high-risk and uncertain diagnoses require mandatory agronomic expert clearance.
6. **Payment Governance:** Preserving offline and online payment requirements while distinguishing direct seller payments from gateway-based flows and platform collection, keeping fund-flow, escrow, and settlement decisions pending legal and payment-provider approval.
7. **Measurable Security Gates:** Replacing unmeasurable absolute claims with a concrete vulnerability management standard.

---

## 2. Prevention of Privilege Escalation & Role Preservation (Finding 2 & 3 Resolution)

### 2.1 The Vulnerability in Previous Drafts
In earlier draft designs, an authenticated user submitting `POST /api/v1/sellers/register` could immediately elevate their account to `ROLE_SELLER`. Furthermore, draft documents erroneously referenced a non-existent `ROLE_USER`. In the actual codebase, [`Role.java`](../backend/src/main/java/com/pomegranate/backend/entity/Role.java) strictly contains: `ROLE_FARMER`, `ROLE_EXPERT`, `ROLE_ADMIN`. Default registered accounts hold `ROLE_FARMER`.

### 2.2 Corrected Applicant Lifecycle & Role Preservation
To guarantee defense-in-depth, seller onboarding is re-architected into a multi-stage approval workflow that preserves farmer capabilities:

```mermaid
stateDiagram-v2
    [*] --> SUBMITTED: Farmer submits application (Role: ROLE_FARMER)
    SUBMITTED --> UNDER_REVIEW: Uploads statutory licenses (Insecticides / FCO)
    UNDER_REVIEW --> APPROVED: Admin validates documents & grants ROLE_SELLER
    UNDER_REVIEW --> REJECTED: Admin rejects invalid / expired documents
    APPROVED --> CATEGORY_AUTHORIZED: Admin assigns specific category licenses
    CATEGORY_AUTHORIZED --> SUSPENDED: License lapses or disciplinary action
    SUSPENDED --> CATEGORY_AUTHORIZED: Re-verification and reinstatement
```

1. **Unprivileged Applicant State:**
   - Registration creates a record in `seller_applications` with status `SUBMITTED`.
   - The user account retains its existing role (`ROLE_FARMER`).
   - The applicant has zero access to the seller inbox, matching engine, or inventory modules.
2. **Statutory Document Ingestion:**
   - The applicant uploads physical license copies (`PESTICIDE_RETAIL`, `FERTILIZER_RETAIL`, `GENERAL_AGRI_INPUTS`) with license number, issuing district authority, and validity dates.
3. **Administrative Approval Boundary:**
   - Only `ROLE_ADMIN` can transition an application to `APPROVED` via `PATCH /api/v1/admin/seller-applications/{id}/review`.
4. **Role Preservation for Farmer-Retailers:**
   - Retailers in agricultural districts are frequently pomegranate cultivators themselves. Overwriting `ROLE_FARMER` with `ROLE_SELLER` would destroy their personal scan history and ability to submit crop scans.
   - The platform preserves farmer capabilities using:
     - *Dual Authority Issuance:* In `CustomUserDetailsService`, issuing dual granted authorities (`ROLE_FARMER` and `ROLE_SELLER`) when an active record exists in `sellers`.
5. **Category-Specific Listing Authorizations:**
   - Holding `ROLE_SELLER` does not grant unrestricted rights to sell all inputs.
   - `seller_category_authorizations` maps verified licenses to specific product categories:
     - A seller holding only a Fertilizer Dealership License (under Fertilizer Control Order 1985) is authorized **only** for fertilizers and micronutrients.
     - Attempting to list or quote on fungicides or insecticides without an Insecticides Act 1968 license is blocked server-side (`403 Forbidden`).

---

## 3. Five-Tier Farmer Consent & Crop-History Privacy (Finding 4 Resolution)

```mermaid
graph TD
    T1["Tier 1: Recommendation Engine<br/>(Server-Side Matchmaking - ZERO Farmer Data Disclosed)"] --> T2["Tier 2: Recipient Confirmation<br/>(Farmer Selects Approved Seller Candidates)"]
    T2 --> T3["Tier 3: Treatment Request Disclosure<br/>(Specific RFQ Shared - Redacted Coordinates/Phone)"]
    T2 -.-> T4["Tier 4: Separate Full Crop-History Opt-In<br/>(Dedicated, Time-Bound, Revocable Grant)"]
    T3 --> T5["Tier 5: Order Fulfillment Access<br/>(Commercial Invoice & Delivery Data for Accepted Order)"]
```

### 3.1 Distinct Permission Definitions
1. **Tier 1 — Seller Recommendation (Zero Disclosure):**
   - The server matches nearby verified retailers based on distance and stock.
   - **No notification, identification, or data is sent to candidate sellers.**
2. **Tier 2 — Recipient Confirmation:**
   - The farmer reviews recommended retailers and explicitly checks which specific sellers may receive the RFQ.
3. **Tier 3 — Treatment Request Disclosure:**
   - Discloses **only** the inputs requested, crop stage, and general taluka/district.
   - Sensitive fields (phone number, exact street address, crop photographs, plot coordinates) are dynamically redacted unless the farmer explicitly checks their disclosure boxes in `farmer_consents`.
4. **Tier 4 — Full Crop-History Sharing (Separate, Unbundled Opt-In):**
   - A dedicated, explicit consent step allowing a selected seller to inspect the farmer's **multi-year scan and diagnosis history** for second-opinion agronomic consulting.
   - Managed via a separate database entity: `farmer_crop_history_consents`.
   - Requires explicit purpose declaration (e.g., "Review history for chronic bacterial blight management") and has an enforced time-bound expiry (tentative proposal: 14 days).
5. **Tier 5 — Order Fulfillment Access:**
   - When a farmer accepts an offer, the winning seller receives the necessary delivery address and contact details required to execute pickup/delivery and issue a statutory GST tax invoice.

### 3.2 Per-Request Server-Side IDOR & Parameter-Tampering Defense
To prevent Insecure Direct Object References (IDOR) where a seller alters a URL parameter (`farmerId` or `scanId`) to probe unshared farmer records, every history request executes strict server-side validation:

1. **Identity Extraction:** Extracts the `authenticated_seller_id` directly from the authenticated JWT security context (never trusts client-supplied seller IDs).
2. **Grant Verification Query:** Executes an atomic database query joining `farmer_crop_history_consents`:
   ```sql
   SELECT id, approved_scope, plot_identifier
   FROM farmer_crop_history_consents
   WHERE farmer_user_id = :requestedFarmerId
     AND seller_id = :authenticatedSellerId
     AND is_revoked = false
     AND valid_until > CURRENT_TIMESTAMP;
   ```
3. **Enforcement Gate:** If zero rows return, the request is rejected immediately with `403 Forbidden ("Access Denied: No active or valid crop history disclosure consent granted for this farmer")`.
4. **Scope Filtering:** If `approved_scope == 'SPECIFIC_PLOT_ONLY'`, the scan query enforces an additional `WHERE scans.plot_identifier = :plotIdentifier` filter.
5. **Anti-Scraping Dynamic Watermarking:** All historical crop images streamed via proxy have an indelible semi-transparent watermark:<br>
   `"Disclosed to: [Seller Name] | Purpose: [Purpose] | Confidential"`.
6. **Immutable Audit Logging:** Every history access event is logged in `request_disclosure_logs` (`access_type: "FULL_HISTORY_SCAN_VIEW"`).

### 3.3 Consent Revocation & Honest Technical Limitations
- **Revocation Capability:** A farmer can revoke Tier 3 or Tier 4 consent at any time via the UI/API.
- **Enforcement:** Revocation updates `is_revoked = true` in the database. Any future query by that seller will immediately return `403 Forbidden`.
- **Honest Technical Limitations:** Revocation **cannot undo information already viewed, cached in memory, or legitimately recorded by the seller** during the active access window.
- **Compensating Safeguards Against Data Scraping:** Rate limiting (30 requests/minute), prohibiting bulk data export, and dynamic image watermarking.

---

## 4. Statutory Regulations & Treatment Safeguards (Finding 6 & 7 Resolution)

### 4.1 Statutory Legal Frameworks & Product Scope in Maharashtra
Agrochemical distribution in Maharashtra is governed by strict statutory frameworks:
1. **Insecticides Act 1968 & Insecticides Rules 1971:** Retailers must hold a valid Form VIII license. Off-label recommendation or stocking unapproved formulations is a statutory offense.
2. **Fertilizer (Control) Order 1985 (FCO):** Regulates specifications, dealer registration certificates, and quality standards for fertilizers and micronutrients.
3. **Other Agricultural Inputs:** Pheromone traps, sticky traps, pruning sealants, growth regulators, bio-stimulants, and spray equipment represent an extensible category. Statutory licensing requirements for biologicals and physical equipment must be validated with State Department of Agriculture authorities rather than assumed.

### 4.2 Decoupling ML Diagnostics from Chemical Prescriptions
- **Core Principle:** An AI computer vision diagnosis is a statistical indicator, **never a statutory pesticide prescription**.
- **Enforced Safety Controls:**
  1. *Confidence Score Boundary:* A high model confidence score (e.g., 98% Bacterial Blight) does **not** automatically prescribe chemical bactericides.
  2. *Uncertainty & Rejection Gating:* If the AI decision engine flags a scan as `REVIEW_REQUIRED` (classifier disagreement, entropy $>0.8$, or margin $<0.2$), commercial treatment requests cannot be automatically dispatched. The case must route to an agronomist (`ROLE_EXPERT`) for verification.
  3. *Restricted Chemical Safeguard:* Schedule-restricted bactericides (e.g., Streptocycline) require verified agronomist review or valid prescription upload before an order can be confirmed.
  4. *Pre-Harvest Interval (PHI) Enforcement:* Pre-Harvest Intervals (waiting period in days before harvest) must be displayed prominently on product views and order confirmations to prevent chemical residues on harvested fruit.
  5. *Illustrative Status:* All specific chemical names, dosages, and application methods in documentation are labeled as illustrative examples pending formal validation by certified agronomists.

---

## 5. Payment Architecture & Financial Governance (Finding 5 Resolution)

### 5.1 Direct Settlement vs Platform Collection Architecture

| Architectural Dimension | Model A: Direct-to-Seller (Recommended for MVP) | Model B: Platform Collection (Payment Aggregator) |
| :--- | :--- | :--- |
| **Fund Flow** | Farmer pays Seller directly via Cash on Pickup, Cash on Delivery, or direct Seller UPI. | Farmer pays PomeShield; PomeShield settles to Seller periodically. |
| **PomeShield Liability** | Information and discovery platform only. Zero financial escrow liability. | PomeShield acts as Payment Aggregator. Subject to RBI Payment Aggregator Guidelines (2020). |
| **Escrow & Capital Req.** | Zero escrow required. No nodal bank accounts. | Mandatory escrow account with a scheduled commercial bank; net worth requirements ($\ge$ ₹15 Cr). |
| **Refunds & Disputes** | Handled directly between farmer and retailer at store counter. | PomeShield must build automated refund webhooks, dispute arbitration, and reverse payouts. |
| **Tax & GST Invoicing** | Seller issues Form GSTR-1 invoice directly to farmer. | Complex TCS (Tax Collected at Source) under Section 52 of CGST Act. |
| **Status** | **Recommended Proposal for MVP.** | **Unresolved Decision Pending Explicit Legal & Financial Approval.** |

### 5.2 Payment Security & Webhook Idempotency
1. **PCI-DSS Compliance:** PomeShield will never collect, process, or store credit/debit card numbers, CVVs, or net banking passwords.
2. **Webhook Cryptographic Verification:** All online payment callbacks must verify HMAC-SHA256 signatures against gateway secrets.
3. **Idempotency Protection:** Payment and order confirmation transactions enforce unique UUID `idempotency_key` constraints in `payment_transactions` to prevent double-charging or duplicate order creation on network retries.

---

## 6. Measurable Security Acceptance Criteria (Finding 9 Resolution)

In place of unmeasurable absolute claims (such as "zero vulnerabilities"), the platform establishes a concrete, industry-standard security verification gate prior to deployment:

1. **Static Application Security Testing (SAST):** Zero unresolved **Critical** or **High** severity vulnerabilities in automated code security sweeps (e.g., SonarQube / Snyk).
2. **Dynamic Penetration Testing (DAST):** Independent security audit verifying zero unresolved Critical or High findings across OWASP Top 10 categories (specifically IDOR, broken object-level authorization, SQL injection, and privilege escalation).
3. **Treatment of Lower-Severity Findings:** All **Medium** and **Low** severity findings must be formally documented with approved risk treatment plans and scheduled remediation milestones.

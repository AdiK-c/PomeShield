# PomeShield Architecture & Marketplace Audit — Report 2: Entity & Migration Proposal

**Document:** `docs/pomeshield_marketplace_entity_and_migration_proposal.md`<br>
**Phase:** Phase 1 (Strictly Read-Only Architecture Audit & Documentation Revision)<br>
**Revision Date:** October 2026<br>
**Status:** Final Documentation Revision (Documentation-Only)<br>
**Auditor:** Senior ML Systems & Software Architect<br>

---

## 1. Executive Summary

This report specifies the target relational data model required to extend PomeShield into an agricultural support and marketplace platform. It defines:
1. How existing entities (`users`, `scans`, `predictions`, `audit_logs`) are reused without altering their core semantics or breaking existing relationships.
2. The complete schema of proposed marketplace entities covering seller onboarding, product catalogs, treatment requests, farmer-governed consent, offers, orders, fulfillment, and payments.
3. Strict foreign-key constraints, check constraints, state transition enums, and indexes.
4. **Resolution of Mandatory Audit Findings:**
   - **Finding 1 (Unique Migration Sequence):** Establishes a strictly ordered, unique Flyway migration roadmap (`V3` through `V8`) with zero version collisions, ensuring offers (`V6`), orders/fulfillment (`V7`), and payments (`V8`) occupy distinct migrations.
   - **Finding 2 (Role Preservation):** Solves the dual-capability requirement, ensuring an approved retailer who also cultivates crops retains full farmer privileges through a compatible role-hierarchy or multi-authority grant.
   - **Finding 3 (Role Consistency):** Removes unsupported assumptions regarding `ROLE_USER`; aligns applicant eligibility with verified repository roles (`ROLE_FARMER`).
   - **Finding 4 (Crop-History Privacy & Anti-Tampering):** Enforces per-request server-side authorization joining authenticated seller identity, active farmer consent, declared purpose, expiry, revocation status, and approved scope to defeat IDOR.
   - **Finding 5 (Payment Architecture):** Distinguishes direct seller payments from gateway-based flows and platform collection, keeping fund flow, escrow, and legal liabilities pending explicit approval.
   - **Finding 6 & 7 (Product Scope & Regulatory Validation):** Incorporates an extensible "other agricultural inputs" category alongside pesticides, fertilizers, and micronutrients; labels all chemical and regulatory rules as illustrative proposals pending validation by qualified experts and statutory authorities.
   - **Finding 8 (Non-Destructive Recovery):** Replaces blanket table-dropping down-scripts with enterprise backup, point-in-time recovery (PITR), and forward-repair planning.

> [!IMPORTANT]
> This document is a **design specification only**. In accordance with Phase 1 constraints, **no database migrations or schema modifications have been executed**.

---

## 2. Existing Data Model & Reusability Assessment

```mermaid
erDiagram
    USERS ||--o{ SCANS : creates
    USERS ||--o{ EXPERT_REVIEWS : conducts
    USERS ||--o{ AUDIT_LOGS : generates
    SCANS ||--|| PREDICTIONS : produces
    SCANS ||--o| SEVERITY_RESULTS : measures
    SCANS ||--o{ EXPERT_REVIEWS : audited_by
    ADVISORIES ||--o{ PREDICTIONS : references
```

### 2.1 Reusable Existing Tables & Role Architecture
- **`users` Table:**
  - *Current Verified Structure:* `id`, `username`, `email`, `password_hash`, `full_name`, `phone_number`, `preferred_language`, `role`, `is_active`, timestamps.
  - *Current Verified Role Model:* The enum `Role` in [`Role.java`](../backend/src/main/java/com/pomegranate/backend/entity/Role.java) contains strictly: `ROLE_FARMER`, `ROLE_EXPERT`, `ROLE_ADMIN`. (There is no `ROLE_USER` in the repository).
  - *Applicant Eligibility:* An applicant user registers initially with the default role `ROLE_FARMER`.
  - *Role Preservation Architecture:* A verified retailer who also manages orchards must retain the ability to upload scans, view their farm history, and access advisories. Overwriting `ROLE_FARMER` with `ROLE_SELLER` would strip these capabilities. The proposed design resolves this via:
    - *Approach B (Multi-Authority Evolution):* In migration `V3`, introduce an auxiliary `user_roles(user_id, role)` table or issue dual JWT authorities (`ROLE_FARMER` and `ROLE_SELLER`) in `CustomUserDetailsService` when an active profile exists in `sellers`.
- **`scans` & `predictions` Tables:**
  - *Reusability:* Serves as the upstream origin for treatment requests. A treatment request references `scans.id` optionally (a farmer can request inputs from a specific scan or for routine seasonal nutrition/pest management).
- **`audit_logs` Table:**
  - *Reusability:* Directly reused to record all farmer consent grants, history disclosures, offer submissions, order state transitions, and administrative seller approvals.

---

## 3. Proposed Marketplace Entity-Relationship Model

```mermaid
erDiagram
    USERS ||--o| SELLER_APPLICATIONS : "applies for seller account"
    USERS ||--o| SELLERS : "has verified profile (1:1)"
    SELLERS ||--o{ SELLER_LICENSES : "holds statutory"
    SELLERS ||--o{ SELLER_CATEGORY_AUTHORIZATIONS : "authorized for"
    SELLERS ||--o{ SELLER_INVENTORIES : "stocks"
    SELLERS ||--o{ SELLER_OFFERS : "submits"

    PRODUCT_CATEGORIES ||--o{ PRODUCTS : "contains"
    PRODUCT_CATEGORIES ||--o{ SELLER_CATEGORY_AUTHORIZATIONS : "authorizes"
    PRODUCTS ||--o{ PRODUCT_LABEL_INSTRUCTIONS : "defines"
    PRODUCTS ||--o{ SELLER_INVENTORIES : "stocked as"
    PRODUCTS ||--o{ TREATMENT_REQUEST_ITEMS : "requested as"
    PRODUCTS ||--o{ OFFER_ITEMS : "quoted as"
    PRODUCTS ||--o{ ORDER_ITEMS : "purchased as"

    USERS ||--o{ TREATMENT_REQUESTS : "creates (Farmer)"
    SCANS ||--o{ TREATMENT_REQUESTS : "originates from (optional)"
    TREATMENT_REQUESTS ||--o{ TREATMENT_REQUEST_ITEMS : "specifies"
    TREATMENT_REQUESTS ||--o{ FARMER_CONSENTS : "governed by"
    FARMER_CONSENTS ||--o{ CONSENT_DISCLOSURE_GRANTS : "grants request access"
    USERS ||--o{ FARMER_CROP_HISTORY_CONSENTS : "explicitly grants full history"
    SELLERS ||--o{ FARMER_CROP_HISTORY_CONSENTS : "receives history access"

    TREATMENT_REQUESTS ||--o{ SELLER_MATCHES : "matched to"
    TREATMENT_REQUESTS ||--o{ SELLER_OFFERS : "receives"

    SELLER_OFFERS ||--o{ OFFER_ITEMS : "contains"
    SELLER_OFFERS ||--o| ORDERS : "converted to"
    USERS ||--o{ ORDERS : "places (Farmer)"
    SELLERS ||--o{ ORDERS : "fulfills (Seller)"
    ORDERS ||--o{ ORDER_ITEMS : "comprises"
    ORDERS ||--|| ORDER_FULFILLMENTS : "fulfilled by"
    ORDERS ||--o{ PAYMENTS : "paid through"
    PAYMENTS ||--o{ PAYMENT_TRANSACTIONS : "logs"
```

---

## 4. Proposed Entities Detailed Specification

### 4.1 Domain 1: Seller Applications, Profiles & Statutory Licensing (Phase 2)

#### `seller_applications`
- **Purpose:** Intake table for prospective retailers. Submitting an application **never** grants `ROLE_SELLER`.
- **Fields:**
  - `id` (BIGSERIAL, PK)
  - `applicant_user_id` (BIGINT, NOT NULL, FK $\rightarrow$ `users(id)`, ON DELETE CASCADE)
  - `business_name` (VARCHAR(150), NOT NULL)
  - `trade_license_number` (VARCHAR(100), NOT NULL, UNIQUE)
  - `gstin` (VARCHAR(15), NULL)
  - `store_address` (VARCHAR(255), NOT NULL)
  - `district` (VARCHAR(100), NOT NULL)
  - `taluka` (VARCHAR(100), NOT NULL)
  - `pincode` (VARCHAR(10), NOT NULL)
  - `latitude` (DOUBLE PRECISION, NOT NULL)
  - `longitude` (DOUBLE PRECISION, NOT NULL)
  - `application_status` (VARCHAR(30), NOT NULL, DEFAULT `'SUBMITTED'`) — Enum: `SUBMITTED`, `UNDER_REVIEW`, `APPROVED`, `REJECTED`, `SUSPENDED`
  - `reviewed_by_admin_id` (BIGINT, NULL, FK $\rightarrow$ `users(id)`)
  - `admin_review_notes` (TEXT, NULL)
  - `reviewed_at` (TIMESTAMP WITH TIME ZONE, NULL)
  - `created_at`, `updated_at` (TIMESTAMP WITH TIME ZONE, NOT NULL)
- **Constraints & Indexes:**
  - `CONSTRAINT chk_app_status CHECK (application_status IN ('SUBMITTED', 'UNDER_REVIEW', 'APPROVED', 'REJECTED', 'SUSPENDED'))`
  - `CREATE INDEX idx_seller_apps_status ON seller_applications(application_status)`

#### `sellers`
- **Purpose:** Active, verified business profile. A row is created here **only** when an application transitions to `APPROVED`. At that exact transaction boundary, the applicant's user account receives `ROLE_SELLER` while retaining `ROLE_FARMER` capabilities.
- **Fields:**
  - `id` (BIGSERIAL, PK)
  - `user_id` (BIGINT, UNIQUE, FK $\rightarrow$ `users(id)`, ON DELETE RESTRICT)
  - `application_id` (BIGINT, UNIQUE, FK $\rightarrow$ `seller_applications(id)`, ON DELETE RESTRICT)
  - `business_name` (VARCHAR(150), NOT NULL)
  - `trade_license_number` (VARCHAR(100), NOT NULL, UNIQUE)
  - `gstin` (VARCHAR(15), NULL)
  - `store_address` (VARCHAR(255), NOT NULL)
  - `district` (VARCHAR(100), NOT NULL)
  - `taluka` (VARCHAR(100), NOT NULL)
  - `pincode` (VARCHAR(10), NOT NULL)
  - `latitude` (DOUBLE PRECISION, NOT NULL)
  - `longitude` (DOUBLE PRECISION, NOT NULL)
  - `is_active` (BOOLEAN, NOT NULL, DEFAULT TRUE)
  - `supports_delivery` (BOOLEAN, NOT NULL, DEFAULT FALSE)
  - `delivery_radius_km` (DOUBLE PRECISION, NOT NULL, DEFAULT 0.0)
  - `verified_at` (TIMESTAMP WITH TIME ZONE, NOT NULL)
  - `created_at`, `updated_at` (TIMESTAMP WITH TIME ZONE, NOT NULL)

#### `seller_licenses`
- **Purpose:** Statutory retail licenses required under Indian law (Insecticides Act 1968, Fertilizer Control Order 1985).
- **Fields:**
  - `id` (BIGSERIAL, PK)
  - `seller_id` (BIGINT, NOT NULL, FK $\rightarrow$ `sellers(id)`, ON DELETE CASCADE)
  - `license_type` (VARCHAR(50), NOT NULL) — Enum: `PESTICIDE_RETAIL`, `FERTILIZER_RETAIL`, `SEEDS_RETAIL`, `GENERAL_AGRI_INPUTS`
  - `license_number` (VARCHAR(100), NOT NULL)
  - `issuing_authority` (VARCHAR(150), NOT NULL) — E.g., "District Agricultural Officer, Solapur"
  - `valid_from` (DATE, NOT NULL)
  - `valid_until` (DATE, NOT NULL)
  - `document_file_path` (VARCHAR(500), NOT NULL)
  - `is_verified` (BOOLEAN, NOT NULL, DEFAULT FALSE)
  - `verified_at` (TIMESTAMP WITH TIME ZONE, NULL)
  - `created_at` (TIMESTAMP WITH TIME ZONE, NOT NULL)

#### `seller_category_authorizations`
- **Purpose:** Fine-grained authorization linking a seller to permitted product categories based on validated statutory licenses.
- **Fields:**
  - `id` (BIGSERIAL, PK)
  - `seller_id` (BIGINT, NOT NULL, FK $\rightarrow$ `sellers(id)`, ON DELETE CASCADE)
  - `category_id` (BIGINT, NOT NULL, FK $\rightarrow$ `product_categories(id)`, ON DELETE CASCADE)
  - `license_id` (BIGINT, NULL, FK $\rightarrow$ `seller_licenses(id)`, ON DELETE CASCADE) — *Nullable if category does not require a statutory license under state rules*
  - `authorized_at` (TIMESTAMP WITH TIME ZONE, NOT NULL)
  - `is_active` (BOOLEAN, NOT NULL, DEFAULT TRUE)
- **Validation Mandate:** Statutory category-authorization rules must be validated with State Department of Agriculture authorities before enforcement.

---

### 4.2 Domain 2: Product Catalog & Extensible Categories (Phase 3)

#### `product_categories`
- **Purpose:** Extensible taxonomy of agricultural inputs with category-specific regulatory classifications.
- **Fields:**
  - `id` (BIGSERIAL, PK)
  - `name` (VARCHAR(100), NOT NULL, UNIQUE) — E.g., `Crop Protection (Pesticides/Fungicides)`, `Fertilizers`, `Micronutrients`, `Bio-stimulants`, `Other Agricultural Inputs`
  - `code` (VARCHAR(50), NOT NULL, UNIQUE)
  - `governing_statute` (VARCHAR(100), NULL) — E.g., `Insecticides Act 1968`, `Fertilizer Control Order 1985`, or `State Horticultural Guidelines`
  - `requires_statutory_license` (BOOLEAN, NOT NULL, DEFAULT FALSE)
  - `description` (TEXT, NULL)

#### `products`
- **Purpose:** Verified master repository of agricultural chemical, nutritional, and physical formulations.
- **Fields:**
  - `id` (BIGSERIAL, PK)
  - `category_id` (BIGINT, NOT NULL, FK $\rightarrow$ `product_categories(id)`)
  - `brand_name` (VARCHAR(150), NOT NULL)
  - `generic_chemical_name` (VARCHAR(200), NOT NULL) — E.g., "Copper Oxychloride 50% WP", "Water Soluble NPK 00-52-34", "Pheromone Trap for Fruit Borer"
  - `manufacturer` (VARCHAR(150), NOT NULL)
  - `regulatory_registration_number` (VARCHAR(100), NULL) — *CIBRC number for pesticides, FCO number for fertilizers, or trade registration for other inputs*
  - `target_crop` (VARCHAR(100), NOT NULL, DEFAULT 'Pomegranate')
  - `toxicity_classification` (VARCHAR(50), NULL) — Enum: `GREEN_BAND` (Caution), `BLUE_BAND` (Danger), `YELLOW_BAND` (Poison), `RED_BAND` (Extreme Poison), `NOT_APPLICABLE`
  - `requires_prescription` (BOOLEAN, NOT NULL, DEFAULT FALSE)
  - `standard_pack_size` (VARCHAR(50), NOT NULL)
  - `is_active` (BOOLEAN, NOT NULL, DEFAULT TRUE)
  - `created_at`, `updated_at` (TIMESTAMP WITH TIME ZONE, NOT NULL)

#### `product_label_instructions`
- **Purpose:** Regulatory label instructions, pre-harvest intervals (PHI), approved pests/diseases, dosage, and safety contraindications.
- **Fields:**
  - `id` (BIGSERIAL, PK)
  - `product_id` (BIGINT, NOT NULL, FK $\rightarrow$ `products(id)`, ON DELETE CASCADE)
  - `target_disease_or_pest` (VARCHAR(100), NOT NULL)
  - `recommended_dosage` (VARCHAR(150), NOT NULL)
  - `waiting_period_days_phi` (INTEGER, NOT NULL, DEFAULT 0)
  - `contraindications` (TEXT, NULL)
  - `application_method` (VARCHAR(100), NOT NULL)
  - `validation_source` (VARCHAR(150), NOT NULL, DEFAULT 'Pending Agronomic Expert Validation')

---

### 4.3 Domain 3: Seller Inventory (Phase 3)

#### `seller_inventories`
- **Purpose:** Tracks stock, maximum retail price (MRP), offer price, and stock freshness.
- **Fields:**
  - `id` (BIGSERIAL, PK)
  - `seller_id` (BIGINT, NOT NULL, FK $\rightarrow$ `sellers(id)`, ON DELETE CASCADE)
  - `product_id` (BIGINT, NOT NULL, FK $\rightarrow$ `products(id)`, ON DELETE CASCADE)
  - `stock_quantity` (INTEGER, NOT NULL, DEFAULT 0)
  - `unit_of_measure` (VARCHAR(20), NOT NULL)
  - `mrp_inr` (DECIMAL(10, 2), NOT NULL)
  - `selling_price_inr` (DECIMAL(10, 2), NOT NULL)
  - `batch_number` (VARCHAR(100), NULL)
  - `manufacturing_date` (DATE, NULL)
  - `expiry_date` (DATE, NULL)
  - `is_available` (BOOLEAN, NOT NULL, DEFAULT TRUE)
  - `last_stock_updated_at` (TIMESTAMP WITH TIME ZONE, NOT NULL)

---

### 4.4 Domain 4: Treatment Requests & Granular Consent (Phase 4)

#### `treatment_requests`
- **Purpose:** A structured request for agricultural inputs initiated by a farmer.
- **Fields:**
  - `id` (BIGSERIAL, PK)
  - `farmer_user_id` (BIGINT, NOT NULL, FK $\rightarrow$ `users(id)`, ON DELETE CASCADE)
  - `originating_scan_id` (BIGINT, NULL, FK $\rightarrow$ `scans(id)`, ON DELETE SET NULL)
  - `target_disease_key` (VARCHAR(100), NULL)
  - `crop_stage` (VARCHAR(50), NULL)
  - `orchard_area_acres` (DOUBLE PRECISION, NULL)
  - `preferred_fulfillment_mode` (VARCHAR(30), NOT NULL) — Enum: `PICKUP`, `DELIVERY`, `ANY`
  - `delivery_district` (VARCHAR(100), NOT NULL)
  - `delivery_taluka` (VARCHAR(100), NOT NULL)
  - `delivery_pincode` (VARCHAR(10), NOT NULL)
  - `urgency_level` (VARCHAR(20), NOT NULL, DEFAULT `'NORMAL'`)
  - `status` (VARCHAR(30), NOT NULL, DEFAULT `'MATCHING'`) — Enum: `MATCHING`, `CONSENT_PENDING`, `OFFERS_OPEN`, `ORDERED`, `EXPIRED`, `CANCELLED`
  - `expires_at` (TIMESTAMP WITH TIME ZONE, NOT NULL)
  - `created_at`, `updated_at` (TIMESTAMP WITH TIME ZONE, NOT NULL)

#### `treatment_request_items`
- **Fields:**
  - `id` (BIGSERIAL, PK)
  - `request_id` (BIGINT, NOT NULL, FK $\rightarrow$ `treatment_requests(id)`, ON DELETE CASCADE)
  - `product_id` (BIGINT, NULL, FK $\rightarrow$ `products(id)`)
  - `generic_category` (VARCHAR(100), NOT NULL)
  - `quantity_requested` (INTEGER, NOT NULL)
  - `unit` (VARCHAR(20), NOT NULL)

#### `farmer_consents` (Request-Specific Disclosure)
- **Purpose:** Master consent record governing data disclosed **for a single treatment request**.
- **Fields:**
  - `id` (BIGSERIAL, PK)
  - `request_id` (BIGINT, NOT NULL, UNIQUE, FK $\rightarrow$ `treatment_requests(id)`, ON DELETE CASCADE)
  - `farmer_user_id` (BIGINT, NOT NULL, FK $\rightarrow$ `users(id)`)
  - `disclose_phone_number` (BOOLEAN, NOT NULL, DEFAULT FALSE)
  - `disclose_exact_address` (BOOLEAN, NOT NULL, DEFAULT FALSE)
  - `disclose_crop_images` (BOOLEAN, NOT NULL, DEFAULT FALSE)
  - `disclose_diagnosis_details` (BOOLEAN, NOT NULL, DEFAULT TRUE)
  - `disclose_plot_coordinates` (BOOLEAN, NOT NULL, DEFAULT FALSE)
  - `consent_timestamp` (TIMESTAMP WITH TIME ZONE, NOT NULL)
  - `consent_ip_address` (VARCHAR(45), NOT NULL)

#### `consent_disclosure_grants`
- **Purpose:** Restricts request access strictly to confirmed recipient sellers.
- **Fields:**
  - `id` (BIGSERIAL, PK)
  - `consent_id` (BIGINT, NOT NULL, FK $\rightarrow$ `farmer_consents(id)`, ON DELETE CASCADE)
  - `seller_id` (BIGINT, NOT NULL, FK $\rightarrow$ `sellers(id)`, ON DELETE CASCADE)
  - `granted_at` (TIMESTAMP WITH TIME ZONE, NOT NULL)
  - `is_revoked` (BOOLEAN, NOT NULL, DEFAULT FALSE)
  - `revoked_at` (TIMESTAMP WITH TIME ZONE, NULL)

#### `farmer_crop_history_consents` (Separate Full-History Permission)
- **Purpose:** Dedicated, unbundled consent record granting a specific seller temporary access to the farmer's **multi-year crop scan and diagnosis history**.
- **Fields:**
  - `id` (BIGSERIAL, PK)
  - `farmer_user_id` (BIGINT, NOT NULL, FK $\rightarrow$ `users(id)`, ON DELETE CASCADE)
  - `seller_id` (BIGINT, NOT NULL, FK $\rightarrow$ `sellers(id)`, ON DELETE CASCADE)
  - `associated_treatment_request_id` (BIGINT, NULL, FK $\rightarrow$ `treatment_requests(id)`)
  - `purpose_specification` (VARCHAR(255), NOT NULL) — E.g., "Agronomic history review for systemic bacterial blight management"
  - `approved_scope` (VARCHAR(100), NOT NULL, DEFAULT `'ALL_PLOTS'`) — Enum: `ALL_PLOTS`, `SPECIFIC_PLOT_ONLY`
  - `plot_identifier` (VARCHAR(100), NULL)
  - `granted_at` (TIMESTAMP WITH TIME ZONE, NOT NULL)
  - `valid_until` (TIMESTAMP WITH TIME ZONE, NOT NULL) — Enforced time-bound window (tentative proposal: 14 days)
  - `is_revoked` (BOOLEAN, NOT NULL, DEFAULT FALSE)
  - `revoked_at` (TIMESTAMP WITH TIME ZONE, NULL)
  - `revocation_reason` (TEXT, NULL)

#### `request_disclosure_logs`
- **Purpose:** Immutable audit log tracking every single view or data access by a seller.
- **Fields:**
  - `id` (BIGSERIAL, PK)
  - `request_id` (BIGINT, NULL, FK $\rightarrow$ `treatment_requests(id)`)
  - `history_consent_id` (BIGINT, NULL, FK $\rightarrow$ `farmer_crop_history_consents(id)`)
  - `seller_id` (BIGINT, NOT NULL, FK $\rightarrow$ `sellers(id)`)
  - `accessed_by_user_id` (BIGINT, NOT NULL, FK $\rightarrow$ `users(id)`)
  - `access_type` (VARCHAR(50), NOT NULL) — Enum: `TREATMENT_REQUEST_VIEW`, `FULL_HISTORY_SCAN_VIEW`, `IMAGE_WATERMARKED_VIEW`
  - `ip_address` (VARCHAR(45), NOT NULL)
  - `fields_disclosed_json` (TEXT, NOT NULL)
  - `accessed_at` (TIMESTAMP WITH TIME ZONE, NOT NULL)

---

### 4.5 Domain 5: Seller Offers (Phase 5)

#### `seller_offers`
- **Fields:**
  - `id` (BIGSERIAL, PK)
  - `request_id` (BIGINT, NOT NULL, FK $\rightarrow$ `treatment_requests(id)`, ON DELETE CASCADE)
  - `seller_id` (BIGINT, NOT NULL, FK $\rightarrow$ `sellers(id)`, ON DELETE RESTRICT)
  - `total_price_inr` (DECIMAL(10, 2), NOT NULL)
  - `delivery_fee_inr` (DECIMAL(10, 2), NOT NULL, DEFAULT 0.0)
  - `offered_fulfillment_mode` (VARCHAR(30), NOT NULL) — Enum: `PICKUP`, `DELIVERY`
  - `estimated_delivery_hours` (INTEGER, NULL)
  - `seller_notes` (TEXT, NULL)
  - `status` (VARCHAR(30), NOT NULL, DEFAULT `'SUBMITTED'`) — Enum: `SUBMITTED`, `ACCEPTED`, `REJECTED`, `EXPIRED`, `WITHDRAWN`
  - `valid_until` (TIMESTAMP WITH TIME ZONE, NOT NULL) — Tentative proposal: 48 hours
  - `created_at`, `updated_at` (TIMESTAMP WITH TIME ZONE, NOT NULL)

#### `seller_offer_items`
- **Fields:**
  - `id` (BIGSERIAL, PK)
  - `offer_id` (BIGINT, NOT NULL, FK $\rightarrow$ `seller_offers(id)`, ON DELETE CASCADE)
  - `product_id` (BIGINT, NOT NULL, FK $\rightarrow$ `products(id)`)
  - `offered_brand_name` (VARCHAR(150), NOT NULL)
  - `offered_generic_name` (VARCHAR(200), NOT NULL)
  - `pack_size` (VARCHAR(50), NOT NULL)
  - `quantity` (INTEGER, NOT NULL)
  - `unit_price_inr` (DECIMAL(10, 2), NOT NULL)
  - `subtotal_inr` (DECIMAL(10, 2), NOT NULL)

---

### 4.6 Domain 6: Orders & Fulfillment (Phase 6)

#### `orders`
- **Fields:**
  - `id` (BIGSERIAL, PK)
  - `order_reference_number` (VARCHAR(50), NOT NULL, UNIQUE)
  - `farmer_user_id` (BIGINT, NOT NULL, FK $\rightarrow$ `users(id)`)
  - `seller_id` (BIGINT, NOT NULL, FK $\rightarrow$ `sellers(id)`)
  - `accepted_offer_id` (BIGINT, NOT NULL, UNIQUE, FK $\rightarrow$ `seller_offers(id)`)
  - `subtotal_inr` (DECIMAL(10, 2), NOT NULL)
  - `tax_amount_inr` (DECIMAL(10, 2), NOT NULL, DEFAULT 0.0)
  - `delivery_fee_inr` (DECIMAL(10, 2), NOT NULL, DEFAULT 0.0)
  - `total_amount_inr` (DECIMAL(10, 2), NOT NULL)
  - `order_status` (VARCHAR(30), NOT NULL, DEFAULT `'PLACED'`) — Enum: `PLACED`, `CONFIRMED`, `READY_FOR_PICKUP`, `OUT_FOR_DELIVERY`, `DELIVERED`, `COMPLETED`, `CANCELLED`
  - `payment_status` (VARCHAR(30), NOT NULL, DEFAULT `'PENDING'`) — Enum: `PENDING`, `AUTHORIZED`, `PAID`, `REFUNDED`, `FAILED`
  - `created_at`, `updated_at` (TIMESTAMP WITH TIME ZONE, NOT NULL)

#### `order_items`
- **Purpose:** Immutable frozen audit snapshot of purchased goods (immune to future product catalog or price edits).
- **Fields:**
  - `id` (BIGSERIAL, PK)
  - `order_id` (BIGINT, NOT NULL, FK $\rightarrow$ `orders(id)`, ON DELETE CASCADE)
  - `product_id` (BIGINT, NOT NULL, FK $\rightarrow$ `products(id)`)
  - `snapshot_brand_name` (VARCHAR(150), NOT NULL)
  - `snapshot_chemical_name` (VARCHAR(200), NOT NULL)
  - `snapshot_registration_number` (VARCHAR(100), NULL)
  - `snapshot_pack_size` (VARCHAR(50), NOT NULL)
  - `batch_number` (VARCHAR(100), NULL)
  - `manufacturing_date` (DATE, NULL)
  - `expiry_date` (DATE, NULL)
  - `quantity` (INTEGER, NOT NULL)
  - `unit_price_inr` (DECIMAL(10, 2), NOT NULL)
  - `line_total_inr` (DECIMAL(10, 2), NOT NULL)

#### `order_fulfillments`
- **Fields:**
  - `id` (BIGSERIAL, PK)
  - `order_id` (BIGINT, NOT NULL, UNIQUE, FK $\rightarrow$ `orders(id)`, ON DELETE CASCADE)
  - `fulfillment_type` (VARCHAR(30), NOT NULL) — Enum: `SHOP_PICKUP`, `SELLER_DELIVERY`
  - `pickup_verification_code` (VARCHAR(10), NULL) — 6-digit OTP known only to farmer
  - `recipient_name` (VARCHAR(100), NOT NULL)
  - `recipient_phone` (VARCHAR(20), NOT NULL)
  - `delivery_address` (VARCHAR(255), NULL)
  - `dispatched_at` (TIMESTAMP WITH TIME ZONE, NULL)
  - `completed_at` (TIMESTAMP WITH TIME ZONE, NULL)

---

### 4.7 Domain 7: Payments & Financial Reconciliation (Phase 6)

#### `payments`
- **Purpose:** Master payment tracking supporting both offline (cash on pickup/delivery) and online gateway channels.
- **Fields:**
  - `id` (BIGSERIAL, PK)
  - `order_id` (BIGINT, NOT NULL, FK $\rightarrow$ `orders(id)`, ON DELETE RESTRICT)
  - `payment_channel` (VARCHAR(30), NOT NULL) — Enum: `OFFLINE_DIRECT`, `ONLINE_GATEWAY`
  - `payment_method` (VARCHAR(30), NOT NULL) — Enum: `CASH_ON_PICKUP`, `CASH_ON_DELIVERY`, `DIRECT_SELLER_UPI`, `GATEWAY_UPI`, `GATEWAY_CARD`, `GATEWAY_NETBANKING`
  - `gateway_provider` (VARCHAR(50), NULL) — E.g., `RAZORPAY`, `CASHFREE`, `NONE`
  - `amount_inr` (DECIMAL(10, 2), NOT NULL)
  - `status` (VARCHAR(30), NOT NULL, DEFAULT `'PENDING'`) — Enum: `PENDING`, `SETTLED_OFFLINE`, `GATEWAY_SUCCESS`, `FAILED`, `REFUNDED`
  - `settled_at` (TIMESTAMP WITH TIME ZONE, NULL)
  - `created_at` (TIMESTAMP WITH TIME ZONE, NOT NULL)

#### `payment_transactions`
- **Purpose:** Idempotent gateway transaction attempt and webhook event log.
- **Fields:**
  - `id` (BIGSERIAL, PK)
  - `payment_id` (BIGINT, NOT NULL, FK $\rightarrow$ `payments(id)`, ON DELETE CASCADE)
  - `gateway_order_id` (VARCHAR(100), NULL, UNIQUE)
  - `gateway_payment_id` (VARCHAR(100), NULL, UNIQUE)
  - `gateway_signature` (VARCHAR(255), NULL)
  - `idempotency_key` (VARCHAR(100), NOT NULL, UNIQUE)
  - `transaction_type` (VARCHAR(30), NOT NULL) — Enum: `INTENT_CREATED`, `WEBHOOK_CAPTURE`, `REFUND_PROCESSED`
  - `raw_sanitized_payload` (TEXT, NULL) — *Strictly redacted: no card PAN or CVV*
  - `is_successful` (BOOLEAN, NOT NULL)
  - `created_at` (TIMESTAMP WITH TIME ZONE, NOT NULL)

---

## 5. Corrected Unique Migration Roadmap (Finding 1 Resolution)

To completely eliminate version collisions, each logical development phase is assigned a unique, ordered Flyway migration version:

```mermaid
flowchart TD
    V1["V1__init_schema.sql (Existing Applied)"] --> V2["V2__seed_data.sql (Existing Applied)"]
    V2 --> V3["V3__marketplace_seller_applications_and_profiles.sql (Phase 2)"]
    V3 --> V4["V4__marketplace_product_catalog_and_inventory.sql (Phase 3)"]
    V4 --> V5["V5__marketplace_treatment_requests_and_consent.sql (Phase 4)"]
    V5 --> V6["V6__marketplace_offers_and_bidding.sql (Phase 5)"]
    V6 --> V7["V7__marketplace_orders_and_fulfillment.sql (Phase 6)"]
    V7 --> V8["V8__marketplace_payments_and_reconciliation.sql (Phase 6)"]
```

| Migration Script | Phase | Single Responsibility Scope | Tables Created | Key Dependencies |
| :--- | :---: | :--- | :--- | :--- |
| **`V1__init_schema.sql`** | Baseline | Core Platform Baseline | `users`, `scans`, `predictions`, `severity_results`, `advisories`, `expert_reviews`, `model_evaluations`, `audit_logs` | Existing Applied |
| **`V2__seed_data.sql`** | Baseline | Seed Users & Advisory Knowledge | Seed accounts & ICAR-NRCP bilingual data | Existing Applied |
| **`V3__marketplace_seller_applications_and_profiles.sql`** | Phase 2 | Seller Applications & Licensing | `seller_applications`, `sellers`, `seller_licenses` | References `users(id)` |
| **`V4__marketplace_product_catalog_and_inventory.sql`** | Phase 3 | Input Catalogs & Seller Inventories | `product_categories`, `products`, `product_label_instructions`, `seller_category_authorizations`, `seller_inventories` | References `sellers(id)` |
| **`V5__marketplace_treatment_requests_and_consent.sql`** | Phase 4 | Requests, Matching & Granular Consent | `treatment_requests`, `treatment_request_items`, `farmer_consents`, `consent_disclosure_grants`, `farmer_crop_history_consents`, `seller_matches`, `request_disclosure_logs` | References `users(id)`, `scans(id)`, `sellers(id)`, `products(id)` |
| **`V6__marketplace_offers_and_bidding.sql`** | Phase 5 | Seller Bidding & Offers | `seller_offers`, `seller_offer_items` | References `treatment_requests(id)`, `sellers(id)` |
| **`V7__marketplace_orders_and_fulfillment.sql`** | Phase 6 | Orders, Frozen Snapshots & Fulfillment | `orders`, `order_items`, `order_fulfillments` | References `seller_offers(id)`, `sellers(id)`, `users(id)` |
| **`V8__marketplace_payments_and_reconciliation.sql`** | Phase 6 | Payment Accounting & Gateway Logs | `payments`, `payment_transactions` | References `orders(id)` |

---

## 6. Enterprise Recovery & Non-Destructive Rollback Strategy (Finding 8 Resolution)

In production and deployed staging environments, blanket `DROP TABLE ... CASCADE` scripts are strictly prohibited because they destroy persistent operational records. The platform adopts an enterprise recovery model:

1. **Pre-Migration Backups:** Prior to executing any Flyway migration in staging/production, a full PostgreSQL binary dump (`pg_dump -Fc`) and WAL point-in-time recovery (PITR) snapshot are executed.
2. **Forward-Repair Planning:** If an issue is discovered post-migration, the default remediation is an additive, forward-repair migration (e.g., adding a nullable column, adjusting check constraints, or deprecating a table) rather than rolling back historical schema versions.
3. **Feature Flag Isolation:** All new marketplace tables and endpoints are gated behind configuration feature flags (`app.marketplace.enabled: false`). If an anomaly occurs, marketplace features are disabled at the application layer without requiring destructive database schema changes.
4. **Controlled Staging Rollbacks:** Paired down-scripts (`UX`) dropping newly created tables are restricted strictly to isolated developer test environments where no persistent user data exists.

# PomeShield Architecture & Marketplace Audit — Report 3: API Specification

**Document:** `docs/pomeshield_marketplace_api_specification.md`<br>
**Phase:** Phase 1 (Strictly Read-Only Architecture Audit & Documentation Revision)<br>
**Revision Date:** October 2026<br>
**Status:** Final Documentation Revision (Documentation-Only)<br>
**Auditor:** Senior ML Systems & Software Architect<br>

---

## 1. Executive Summary

This document specifies the complete API architecture for the PomeShield platform:
1. **Existing Verified API Routes:** Directly audited and verified from controller source code in `backend/` and `ai-service/`.
2. **Proposed Marketplace API Endpoints:** A comprehensive RESTful interface designed to support seller onboarding without privilege escalation, role preservation for farmer-retailers, multi-category agricultural input catalogs, server-side matching recommendations, unbundled farmer consent, bidding, order fulfillment, and dual offline/online payment flows.

> [!IMPORTANT]
> All routes in **Section 3** are **design proposals for future implementation phases**. In accordance with Phase 1 constraints, **no endpoints have been implemented or modified**.

---

## 2. Existing Verified API Routes

### 2.1 Spring Boot Enterprise Backend (`http://localhost:8080/api/v1`)

| Method | Endpoint Route | Authenticated Roles | Summary & Request/Response | File Path & Status |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/auth/register` | Public (Unauthenticated) | Registers user with default role `ROLE_FARMER`. Returns JWT token. | [`AuthController.java`](../backend/src/main/java/com/pomegranate/backend/controller/AuthController.java) (Verified) |
| `POST` | `/auth/login` | Public (Unauthenticated) | Authenticates user with BCrypt verification. Returns Bearer JWT token. | [`AuthController.java`](../backend/src/main/java/com/pomegranate/backend/controller/AuthController.java) (Verified) |
| `GET` | `/auth/me` | `ROLE_FARMER`, `ROLE_EXPERT`, `ROLE_ADMIN` | Returns authenticated user profile, phone, preferred language, and role. | [`AuthController.java`](../backend/src/main/java/com/pomegranate/backend/controller/AuthController.java) (Verified) |
| `GET` | `/health` | Public | Backend liveness and downstream AI service connectivity health probe. | [`HealthController.java`](../backend/src/main/java/com/pomegranate/backend/controller/HealthController.java) (Verified) |
| `GET` | `/capabilities` | Public | Supported organs, model architectures, and active system capabilities. | [`HealthController.java`](../backend/src/main/java/com/pomegranate/backend/controller/HealthController.java) (Verified) |
| `GET` | `/advisory` | Public | Returns catalog of supported diseases and languages (`en`, `mr`). | [`AdvisoryController.java`](../backend/src/main/java/com/pomegranate/backend/controller/AdvisoryController.java) (Verified) |
| `GET` | `/advisory/{diseaseClass}` | Public | Detailed ICAR-NRCP bilingual advisory for a given disease class (`?lang=en` or `mr`). | [`AdvisoryController.java`](../backend/src/main/java/com/pomegranate/backend/controller/AdvisoryController.java) (Verified) |
| `POST` | `/scans` | `ROLE_FARMER`, `ROLE_EXPERT`, `ROLE_ADMIN` | Multipart image upload + organ (`FRUIT`/`LEAF`). Calls FastAPI, stores scan, returns diagnosis. | [`ScanController.java`](../backend/src/main/java/com/pomegranate/backend/controller/ScanController.java) (Verified) |
| `GET` | `/scans` | `ROLE_FARMER`, `ROLE_EXPERT`, `ROLE_ADMIN` | Lists scans owned by the authenticated farmer (`?all=false` or paged). | [`ScanController.java`](../backend/src/main/java/com/pomegranate/backend/controller/ScanController.java) (Verified) |
| `GET` | `/scans/{scanId}` | Owner Farmer, `ROLE_EXPERT`, `ROLE_ADMIN` | Retrieves scan details, dual-model prediction, and severity assessment. | [`ScanController.java`](../backend/src/main/java/com/pomegranate/backend/controller/ScanController.java) (Verified) |
| `DELETE` | `/scans/{scanId}` | Owner Farmer, `ROLE_ADMIN` | Soft or hard deletion of scan record and local image file. | [`ScanController.java`](../backend/src/main/java/com/pomegranate/backend/controller/ScanController.java) (Verified) |
| `GET` | `/scans/{scanId}/report` | Owner Farmer, `ROLE_EXPERT`, `ROLE_ADMIN` | Streams bilingual PDF crop diagnostic bulletin (`application/pdf`). | [`ScanController.java`](../backend/src/main/java/com/pomegranate/backend/controller/ScanController.java) (Verified) |
| `GET` | `/scans/{scanId}/image` | Owner Farmer, `ROLE_EXPERT`, `ROLE_ADMIN` | Streams original stored crop photograph with MIME probing. | [`ScanController.java`](../backend/src/main/java/com/pomegranate/backend/controller/ScanController.java) (Verified) |
| `GET` | `/scans/{scanId}/explain` | Owner Farmer, `ROLE_EXPERT`, `ROLE_ADMIN` | Proxies Grad-CAM heatmap generation request to AI microservice. | [`ScanController.java`](../backend/src/main/java/com/pomegranate/backend/controller/ScanController.java) (Verified) |
| `GET` | `/reviews` | `ROLE_EXPERT`, `ROLE_ADMIN` | Agronomist queue of uncertain predictions requiring human audit. | [`ReviewController.java`](../backend/src/main/java/com/pomegranate/backend/controller/ReviewController.java) (Verified) |
| `GET` | `/reviews/{reviewId}` | `ROLE_EXPERT`, `ROLE_ADMIN` | Fetches details and history of a specific expert review case. | [`ReviewController.java`](../backend/src/main/java/com/pomegranate/backend/controller/ReviewController.java) (Verified) |
| `PATCH` | `/reviews/{reviewId}` | `ROLE_EXPERT`, `ROLE_ADMIN` | Updates expert verification, overrides disease label, adds agronomist comments. | [`ReviewController.java`](../backend/src/main/java/com/pomegranate/backend/controller/ReviewController.java) (Verified) |

### 2.2 FastAPI AI Microservice (`http://localhost:8000`)

| Method | Endpoint Route | Summary & Implementation Details | File Path & Status |
| :--- | :--- | :--- | :--- |
| `GET` | `/health` | Evaluates model loading readiness and microservice liveness. | [`app.py`](../ai-service/src/api/app.py) (Verified) |
| `GET` | `/api/v1/info` | Returns model architectures, class indices, and upload constraints. | [`app.py`](../ai-service/src/api/app.py) (Verified) |
| `POST` | `/api/v1/predict` | Executes MobileNetV2 feature extraction and dual XGBoost+Ridge inference with gating. Supports `?organ=FRUIT` or `?organ=LEAF`. | [`app.py`](../ai-service/src/api/app.py) (Verified) |
| `POST` | `/api/v1/explain` | Computes Grad-CAM convolutional saliency map on target layer. | [`app.py`](../ai-service/src/api/app.py) (Verified) |
| `GET` | `/api/v1/advisory` | Returns disease catalog metadata. | [`app.py`](../ai-service/src/api/app.py) (Verified) |
| `GET` | `/api/v1/advisory/{disease}` | Returns ICAR-NRCP advisory details in English or Marathi. | [`app.py`](../ai-service/src/api/app.py) (Verified) |
| `GET` | `/api/v1/reviews` | Internal queue of cases flagged by decision policy engine. | [`app.py`](../ai-service/src/api/app.py) (Verified) |

---

## 3. Proposed Marketplace API Specification (New Endpoints)

### 3.1 Endpoint Group 1: Seller Application & Verification Lifecycle (Phase 2)

#### `POST /api/v1/sellers/apply`
- **Purpose:** An existing authenticated user submits an unprivileged seller application.
- **Calling Role:** Authenticated User holding `ROLE_FARMER`. (There is no `ROLE_USER` in the repository).
- **Behavior:** Creates a record in `seller_applications` with status `SUBMITTED`. **Does not elevate or change user role.**
- **Request Body:**
  ```json
  {
    "businessName": "Solapur Krishi Seva Kendra",
    "tradeLicenseNumber": "MAH-AGR-2024-8971",
    "gstin": "27AAAAA0000A1Z5",
    "storeAddress": "Station Road, Pandharpur",
    "district": "Solapur",
    "taluka": "Pandharpur",
    "pincode": "413304",
    "latitude": 17.6778,
    "longitude": 75.3283,
    "supportsDelivery": true,
    "deliveryRadiusKm": 25.0
  }
  ```
- **Response `201 Created`:**
  ```json
  {
    "applicationId": 12,
    "applicationStatus": "SUBMITTED",
    "message": "Seller application submitted. Upload statutory licenses for administrative review."
  }
  ```
- **MVP Status:** Required for MVP.

#### `POST /api/v1/sellers/applications/{applicationId}/licenses` (Multipart)
- **Purpose:** Upload statutory pesticide/fertilizer sale licenses for an application.
- **Calling Role:** Applicant (Must own the application).
- **Form Data:** `file` (PDF/JPG max 5MB), `licenseType` (`PESTICIDE_RETAIL`, `FERTILIZER_RETAIL`, `GENERAL_AGRI_INPUTS`), `licenseNumber`, `issuingAuthority`, `validFrom`, `validUntil`.
- **Response `201 Created`:** Returns license record with `isVerified: false`.
- **MVP Status:** Required for MVP.

#### `GET /api/v1/admin/seller-applications`
- **Purpose:** Administrator reviews pending seller applications.
- **Calling Role:** `ROLE_ADMIN`.
- **Query Params:** `?status=SUBMITTED&district=Solapur&page=0&size=20`.
- **MVP Status:** Required for MVP.

#### `PATCH /api/v1/admin/seller-applications/{applicationId}/review`
- **Purpose:** Administrator approves, rejects, or suspends an application.
- **Calling Role:** `ROLE_ADMIN`.
- **Request Body:**
  ```json
  {
    "decision": "APPROVED",
    "adminNotes": "Physical shop license verified with Solapur District Agriculture Office.",
    "authorizedCategories": ["PESTICIDES_FUNGICIDES", "FERTILIZERS", "MICRONUTRIENTS"]
  }
  ```
- **State Transition & Role Preservation Action:**
  - Application transitions to `APPROVED`.
  - A new profile is inserted into `sellers`.
  - The user account receives `ROLE_SELLER` dynamically in `CustomUserDetailsService` while **retaining full `ROLE_FARMER` capabilities** (dynamic dual-authority token/session issuance without modifying underlying user identity).
  - `seller_category_authorizations` rows are inserted for approved categories.
- **MVP Status:** Required for MVP.

---

### 3.2 Endpoint Group 2: Product Catalog & Extensible Categories (Phase 3)

#### `GET /api/v1/products`
- **Purpose:** Browse agricultural inputs across crop protection, fertilizers, micronutrients, bio-stimulants, and other agricultural inputs.
- **Calling Role:** Public / All Authenticated Roles.
- **Query Params:** `?category=Pesticides&targetDisease=bacterial_blight&crop=Pomegranate&search=Copper`.
- **Response `200 OK`:** Paged list of `ProductDto` (brand name, chemical name, regulatory registration #, toxicity band, pack sizes).
- **MVP Status:** Required for MVP.

#### `GET /api/v1/products/{id}`
- **Purpose:** Detailed product specification including verified label instructions, Pre-Harvest Interval (PHI) days, and safety contraindications.
- **Calling Role:** Public / All.
- **Response `200 OK`:** Full `ProductDetailDto`.
- **Regulatory Note:** Label instructions are labeled as illustrative proposals pending formal validation by certified agronomists and statutory regulatory bodies.
- **MVP Status:** Required for MVP.

#### `GET /api/v1/seller/inventory`
- **Purpose:** Retailer manages active store stock and prices.
- **Calling Role:** `ROLE_SELLER` (Verified only).
- **Response `200 OK`:** List of `InventoryItemDto` (MRP, selling price, stock count, batch number, expiry date, availability).
- **MVP Status:** Required for MVP.

#### `POST /api/v1/seller/inventory`
- **Purpose:** Add product to seller stock.
- **Calling Role:** `ROLE_SELLER`.
- **Validation:**
  - Selling price must be $\le$ MRP and $>0$.
  - **Category Authorization Guard:** Verifies that the seller holds an active `seller_category_authorizations` for the product's category. If unlicensed $\rightarrow$ throws `403 Forbidden ("Seller is not licensed to stock Pesticides")`.
- **MVP Status:** Required for MVP.

---

### 3.3 Endpoint Group 3: Treatment Requests, Matching & Granular Consent (Phase 4)

#### `POST /api/v1/treatment-requests`
- **Purpose:** Farmer initiates an RFQ based on a diagnostic scan or seasonal need.
- **Calling Role:** `ROLE_FARMER` (or a user holding `ROLE_SELLER` acting as a farmer).
- **Request Body:**
  ```json
  {
    "originatingScanId": 104,
    "targetDiseaseKey": "bacterial_blight",
    "cropStage": "FRUIT_SET",
    "orchardAreaAcres": 4.5,
    "preferredFulfillmentMode": "ANY",
    "deliveryDistrict": "Solapur",
    "deliveryTaluka": "Pandharpur",
    "deliveryPincode": "413304",
    "urgencyLevel": "HIGH",
    "items": [
      {
        "productId": 12,
        "genericCategory": "Copper Fungicide",
        "quantityRequested": 4,
        "unit": "PACK"
      }
    ]
  }
  ```
- **Response `201 Created`:** Returns `TreatmentRequestDto` in status `MATCHING`.
- **Privacy Assurance:** **Zero seller notification or data disclosure occurs at this stage.**
- **MVP Status:** Required for MVP.

#### `GET /api/v1/treatment-requests/{id}/recommendations`
- **Purpose:** Farmer reviews recommended sellers generated server-side.
- **Calling Role:** `ROLE_FARMER` (Must own request).
- **Matching Logic (Server-Side):**
  - *Hard Filters:* Seller verified (`is_active: true`), authorized for required categories, delivers to or within pickup range of farmer taluka.
  - *Ranking Factors:* Geographic distance, verified stock availability, stock freshness.
- **Response `200 OK`:** List of `SellerRecommendationDto` (seller ID, business name, distance km, stock match percentage).
- **MVP Status:** Required for MVP.

#### `POST /api/v1/treatment-requests/{id}/consent`
- **Purpose:** Farmer confirms recipient sellers and defines explicit field disclosure for THIS request.
- **Calling Role:** `ROLE_FARMER` (Must own request).
- **Request Body:**
  ```json
  {
    "selectedSellerIds": [5, 12],
    "disclosePhoneNumber": true,
    "discloseExactAddress": false,
    "discloseCropImages": true,
    "discloseDiagnosisDetails": true,
    "disclosePlotCoordinates": false
  }
  ```
- **State Transition:** Request transitions from `MATCHING` $\rightarrow$ `OFFERS_OPEN`.
- **Atomic Action:** Creates `farmer_consents` and `consent_disclosure_grants` for seller 5 and seller 12 only.
- **MVP Status:** Required for MVP.

#### `POST /api/v1/treatment-requests/{id}/crop-history-consent` (Separate Full-History Opt-In)
- **Purpose:** Dedicated, unbundled consent grant allowing selected sellers to inspect the farmer's **multi-year crop scan history**.
- **Calling Role:** `ROLE_FARMER` (Must own request).
- **Request Body:**
  ```json
  {
    "authorizedSellerId": 5,
    "purpose": "Agronomic history review for systemic bacterial blight management",
    "approvedScope": "ALL_PLOTS",
    "validityDays": 14
  }
  ```
- **Response `201 Created`:** Returns `CropHistoryConsentDto` with grant ID and `validUntil` timestamp.
- **MVP Status:** Required for MVP.

#### `DELETE /api/v1/farmer/consents/crop-history/{grantId}`
- **Purpose:** Farmer immediately revokes a seller's full crop-history access.
- **Calling Role:** `ROLE_FARMER` (Must own consent).
- **Action:** Sets `is_revoked = true`. Future queries by that seller immediately fail with `403 Forbidden`.
- **MVP Status:** Required for MVP.

---

### 3.4 Endpoint Group 4: Seller Inbox & Controlled History Disclosure (Phase 4)

#### `GET /api/v1/seller/inbox/requests`
- **Purpose:** Seller views treatment requests they have been **explicitly granted consent to view**.
- **Calling Role:** `ROLE_SELLER` (Verified only).
- **Authorization Guard:**
  - Queries `treatment_requests` inner joined on `consent_disclosure_grants` where `seller_id = :authSellerId` AND `is_revoked = false` AND `status = 'OFFERS_OPEN'`.
  - Sellers can **never** query all requests across Maharashtra or browse unshared farmer RFQs.
- **MVP Status:** Required for MVP.

#### `GET /api/v1/seller/inbox/requests/{id}`
- **Purpose:** Seller views details of an authorized treatment request.
- **Calling Role:** `ROLE_SELLER`.
- **Disclosure Filter:**
  1. Checks active grant in `consent_disclosure_grants`. If absent $\rightarrow$ `403 Forbidden`.
  2. Applies `farmer_consents` field filters (redacts phone, exact street address, or images if unconsented).
  3. Writes audit record to `request_disclosure_logs`.
- **MVP Status:** Required for MVP.

#### `GET /api/v1/seller/farmers/{farmerId}/crop-history` (Per-Request Server-Side IDOR Defense)
- **Purpose:** Seller inspects a farmer's historical crop scans and diagnoses.
- **Calling Role:** `ROLE_SELLER`.
- **Server-Side Authorization & Anti-Tampering Checks:**
  1. Extract `authenticated_seller_id` from security principal.
  2. Query `farmer_crop_history_consents` where:
     `farmer_user_id = :farmerId` AND `seller_id = :authenticated_seller_id` AND `is_revoked = false` AND `valid_until > CURRENT_TIMESTAMP`.
  3. If no matching active row is found $\rightarrow$ reject immediately with `403 Forbidden ("Access Denied: No active or valid crop history disclosure consent granted for this farmer")`.
  4. If `approved_scope == "SPECIFIC_PLOT_ONLY"`, filter scans strictly to `scans.plot_identifier = :plot_identifier`.
  5. IDOR Defense: If the seller tampers with `farmerId` in the path, the authorization query returns zero rows, preventing unauthorized cross-tenant browsing.
  6. Dynamic Watermarking: All returned images streamed via proxy include semi-transparent watermarks: `"Disclosed to: [Seller Name] | Confidential"`.
  7. Audit Logging: Logs access event in `request_disclosure_logs` (`access_type: "FULL_HISTORY_SCAN_VIEW"`).
- **MVP Status:** Required for MVP.

---

### 3.5 Endpoint Group 5: Seller Offers & Farmer Comparison (Phase 5)

#### `POST /api/v1/seller/inbox/requests/{requestId}/offers`
- **Purpose:** Authorized seller submits an itemized quotation.
- **Calling Role:** `ROLE_SELLER` (Must hold active disclosure grant).
- **Request Body:**
  ```json
  {
    "offeredFulfillmentMode": "DELIVERY",
    "deliveryFeeInr": 100.0,
    "estimatedDeliveryHours": 24,
    "validityHours": 48,
    "sellerNotes": "Original ICAR-recommended batch with tax invoice.",
    "items": [
      {
        "productId": 12,
        "quantity": 4,
        "unitPriceInr": 450.0
      }
    ]
  }
  ```
- **Validation:** Quoted items must match or substitute requested items; prices must be $\le$ seller's active MRP.
- **MVP Status:** Required for MVP.

#### `GET /api/v1/treatment-requests/{id}/offers`
- **Purpose:** Farmer compares competing offers received.
- **Calling Role:** `ROLE_FARMER` (Must own request).
- **Response `200 OK`:** Paged comparison of quotes (seller name, rating, total cost, breakdown, pickup vs delivery, expiry).
- **MVP Status:** Required for MVP.

#### `POST /api/v1/treatment-requests/{id}/offers/{offerId}/accept`
- **Purpose:** Farmer accepts winning offer and converts it to a pending order.
- **Calling Role:** `ROLE_FARMER` (Must own request).
- **State Transition:** Offer becomes `ACCEPTED`; competing offers transition to `REJECTED`; request becomes `ORDERED`.
- **MVP Status:** Required for MVP.

---

### 3.6 Endpoint Group 6: Orders & Fulfillment (Phase 6)

#### `GET /api/v1/orders`
- **Purpose:** List orders.
- **Calling Role:** `ROLE_FARMER` (Farmer's orders) or `ROLE_SELLER` (Seller store orders).
- **MVP Status:** Required for MVP.

#### `GET /api/v1/orders/{id}`
- **Purpose:** Fetch detailed order receipt with immutable frozen price and batch snapshots.
- **Calling Role:** Order Farmer or Order Seller or `ROLE_ADMIN`.
- **MVP Status:** Required for MVP.

#### `PATCH /api/v1/orders/{id}/status`
- **Purpose:** Seller updates fulfillment progress.
- **Calling Role:** Order Seller.
- **Request Body:**
  ```json
  {
    "orderStatus": "READY_FOR_PICKUP",
    "batchNumbers": {"12": "BATCH-PUN-2026-08"},
    "trackingReference": null
  }
  ```
- **Validation:** Enforces state transition machine: `PLACED` $\rightarrow$ `CONFIRMED` $\rightarrow$ `READY_FOR_PICKUP` / `OUT_FOR_DELIVERY` $\rightarrow$ `DELIVERED` / `COMPLETED`.
- **MVP Status:** Required for MVP.

#### `POST /api/v1/orders/{id}/verify-pickup`
- **Purpose:** Verifies farmer's 6-digit pickup OTP at the store counter.
- **Calling Role:** Order Seller.
- **Request Body:** `{"pickupCode": "849201"}`.
- **Response `200 OK`:** Transitions order to `COMPLETED`.
- **MVP Status:** Required for MVP.

---

### 3.7 Endpoint Group 7: Payments (Offline & Online Architecture) (Phase 6)

#### `POST /api/v1/orders/{id}/payments/initiate`
- **Purpose:** Initiate order payment flow.
- **Calling Role:** Order Farmer.
- **Request Body (Offline Cash / Direct UPI):**
  ```json
  {
    "paymentChannel": "OFFLINE_DIRECT",
    "paymentMethod": "CASH_ON_PICKUP"
  }
  ```
  *(Or Gateway Flow: `{"paymentChannel": "ONLINE_GATEWAY", "paymentMethod": "GATEWAY_UPI", "provider": "RAZORPAY"}`)*
- **Response `200 OK`:**
  - If Direct Offline: Confirms offline settlement terms and updates order status.
  - If Online Gateway: Returns `gatewayOrderId`, public key, and currency amount for client-side SDK checkout.
- **Important Classification:** Offline direct payment is required for MVP. Gateway-based flows, split settlements, platform fees, and dispute liabilities are classified as **unresolved decisions pending legal, commercial, and payment-provider approval**.

#### `POST /api/v1/payments/webhook`
- **Purpose:** Idempotent payment gateway webhook receiver.
- **Calling Role:** Payment Gateway Webhook Service (Unauthenticated, signature verified).
- **Headers:** `X-Razorpay-Signature: <hmac-sha256-hex>`.
- **Processing:**
  1. Computes HMAC-SHA256 over raw payload using gateway secret. Rejects if mismatched (`400 Bad Request`).
  2. Evaluates idempotency key from event ID. Ignores duplicates (`200 OK`).
  3. Updates `payments.status` and `orders.payment_status`.
- **MVP Status:** Scheduled for Phase 6.

---

## 4. Error Response Envelope Standard

All endpoints adhere to the unified PomeShield error envelope:
```json
{
  "timestamp": "2026-10-29T18:45:00Z",
  "status": 403,
  "error": "Forbidden",
  "message": "Access Denied: No active or valid crop history disclosure consent granted for this farmer.",
  "path": "/api/v1/seller/farmers/42/crop-history",
  "requestId": "f8a0d91a-c112-4d56-b33a-912fbb128912"
}
```

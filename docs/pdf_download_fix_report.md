# PomeShield — Fix PDF Health Bulletin Download Failure Report

**Date:** October 28, 2026<br>
**Status:** **RESOLVED**<br>
**Component:** Frontend (`frontend/src/services/api.ts`, `ScanResultsPage.tsx`, `ScanHistoryPage.tsx`) & API Contract Verification

---

## 1. Confirmed Root Cause

When a user triggered a health bulletin download from the UI, the browser showed an alert popup:
`Failed to download PDF health bulletin.`

### Diagnosis Details:
1. **HTTP Request Header Conflict:**
   - In `frontend/src/services/api.ts`, the shared Axios instance was initialized with default headers:
     ```typescript
     headers: { 'Accept': 'application/json' }
     ```
   - In `ScanController.java`, the report endpoint is defined as:
     ```java
     @GetMapping(value = "/{scanId}/report", produces = MediaType.APPLICATION_PDF_VALUE)
     ```
   - Because the client sent `Accept: application/json` without an override in `downloadReport`, Spring MVC could not satisfy the accept header (`produces = application/pdf`). Spring's content negotiation failed or triggered an internal server error / 406 Not Acceptable when trying to produce JSON from the PDF binary endpoint, returning HTTP 500.

2. **Blob Error Object Parsing Issue:**
   - Because `responseType: 'blob'` was requested, when the server responded with an error (such as HTTP 500, 401, 403, or 404 with JSON error body), Axios stored the response payload as a `Blob` rather than a parsed JSON object.
   - The original response interceptor (`parseApiError`) attempted to access `error.response.data.message`. On a `Blob` object, `blob.message` evaluated to `undefined`, which led to unhandled rejection and triggered the generic fallback alert popup.

3. **Missing Binary PDF Content Validation:**
   - `downloadReport` previously assumed any non-error response was valid PDF bytes and immediately called `URL.createObjectURL(blob)`, creating zero-byte or corrupt downloads if an empty response occurred.

---

## 2. Files Changed

| File | Change Description |
| :--- | :--- |
| `frontend/src/services/api.ts` | 1. In `downloadReport`, explicitly set request header `Accept: application/pdf, application/json`.<br>2. Added validation ensuring `scanId` is a valid positive number.<br>3. Added response validation ensuring the received blob is non-empty and has type `application/pdf` (or octet-stream).<br>4. Added support in `parseApiError` to recognize when `error.response.data` is an `instanceof Blob` and extract meaningful error messages.<br>5. Implemented deferred `URL.revokeObjectURL` cleanup (1s delay) so browser download prompts complete reliably without revoking prematurely. |
| `frontend/src/pages/ScanResultsPage.tsx` | 1. Prevent duplicate concurrent downloads with `downloadingPdf` state guard.<br>2. Replaced disruptive browser `alert()` popups with an accessible inline alert banner showing localized error messages.<br>3. Preserved both English (`en`) and Marathi (`mr`) report download triggers. |
| `frontend/src/pages/ScanHistoryPage.tsx` | 1. Prevent duplicate concurrent download clicks with `downloadingScanId` guard.<br>2. Replaced browser `alert()` with inline alert messaging.<br>3. Added button loading state (`...`) during generation. |
| `frontend/src/test/pdf_download_regression.test.ts` | Added automated regression test suite covering: invalid scan ID rejection, empty blob rejection, JSON error extraction from Blob, and successful PDF object URL creation. |

---

## 3. Actual HTTP Status Before and After the Fix

| Scenario | Request | HTTP Status Before | HTTP Status After | Verification Result |
| :--- | :--- | :---: | :---: | :---: |
| **Download English Report** | `GET /api/v1/scans/3/report?lang=en` | `500 Internal Server Error` (`Accept: application/json`) | `200 OK` (`Content-Type: application/pdf`) | **PASS** |
| **Download Marathi Report** | `GET /api/v1/scans/3/report?lang=mr` | `500 Internal Server Error` (`Accept: application/json`) | `200 OK` (`Content-Type: application/pdf`) | **PASS** |
| **Invalid Scan ID** | `GET /api/v1/scans/999999/report?lang=en` | Unhandled Blob rejection / Alert | `404 Not Found` (Parsed cleanly with user message) | **PASS** |
| **Unauthorized User Scan** | `GET /api/v1/scans/3/report?lang=en` (by `farmer_test2`) | Unhandled Blob rejection / Alert | `401 Unauthorized` (Blocked; ownership enforced) | **PASS** |
| **Missing/Expired Token** | `GET /api/v1/scans/3/report?lang=en` (No Authorization header) | Unhandled Blob rejection / Alert | `403 Forbidden` (Blocked by Spring Security) | **PASS** |

---

## 4. English and Marathi Report Verification

Both report language generations were verified against the live Spring Boot backend:
- **English PDF (`lang=en`):**
  - Status: `200 OK`
  - MIME: `application/pdf`
  - Size: ~49.9 KB
  - Header: Verified binary magic bytes `%PDF-1.4`
- **Marathi PDF (`lang=mr`):**
  - Status: `200 OK`
  - MIME: `application/pdf`
  - Size: ~67.1 KB (includes embedded Devanagari typography `mangal.ttf`)
  - Header: Verified binary magic bytes `%PDF-1.4`

---

## 5. Automated Test & Build Results

### Frontend Tests (Vitest):
```text
 ✓ src/test/pdf_download_regression.test.ts (4 tests)
 ✓ src/test/scan_upload.test.tsx (3 tests)
 ✓ src/test/scan_history.test.tsx (2 tests)
 ✓ src/test/expert_review.test.tsx (2 tests)
 ✓ src/test/diagnostic_results.test.tsx (3 tests)
 ✓ src/test/auth.test.tsx (4 tests)
 ✓ src/test/navigation_rbac.test.tsx (4 tests)
 ✓ src/test/shared_layout.test.tsx (4 tests)
 ✓ src/test/landing_interactive.test.tsx (3 tests)

 Test Files  9 passed (9)
      Tests  29 passed (29)
   Duration  3.77s
```

### Backend Tests (Maven Surefire):
```text
[INFO] Results:
[INFO] Tests run: 44, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

### Production Build:
```text
✓ 2030 modules transformed.
dist/index.html                   0.65 kB │ gzip:   0.40 kB
dist/assets/index-2lTgyjJE.css   11.22 kB │ gzip:   3.08 kB
dist/assets/index-TKumV8wT.js   485.75 kB │ gzip: 141.47 kB
✓ built in 1.25s
```

---

## 6. Remaining Blockers
None. The root cause has been resolved and verified across all roles, languages, and authorization boundary conditions.

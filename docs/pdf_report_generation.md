# Phase 8 — Diagnostic PDF Health Bulletin Generation Engine

## 1. Overview and Architecture

The **Diagnostic PDF Health Bulletin Generation Engine** produces professional, print-ready A4 diagnostic advisory bulletins in **English (`en`)** and **Marathi (`mr`)**. The engine is integrated into the Spring Boot enterprise backend as a dedicated service (`PdfReportService`) and exposed via a secured REST endpoint.

The bulletin serves as an authoritative, archival decision-support document for farmers, agricultural extension officers, and agronomists, synthesizing:
1. Dual-classifier diagnostic outputs (XGBoost Softmax vs. Ridge Decision Margin).
2. Model concordance and uncertainty classification (`PREDICTION_ACCEPTED` vs. `REVIEW_REQUIRED`).
3. Visual explainability via Grad-CAM saliency heatmaps with explicit biological interpretability disclaimers.
4. Scientific disease management guidance grounded in ICAR - National Research Centre on Pomegranate (NRCP), Solapur publications.
5. Honest disclosure of lesion severity estimation feasibility (`SEVERITY_UNAVAILABLE`).
6. Human-in-the-loop expert review records when available.

---

## 2. Technology Stack & Dependencies

| Component | Technology | Specification / Version |
| :--- | :--- | :--- |
| **PDF Generation Library** | OpenPDF (LibrePDF fork of iText) | `com.github.librepdf:openpdf:2.0.3` |
| **Typography (Devanagari)** | Microsoft Mangal TrueType Font | Bundled in `backend/src/main/resources/fonts/mangal.ttf` |
| **Typography (Latin / English)** | Helvetica / Mangal Unicode | Built-in OpenPDF Type 1 / TrueType Embedded |
| **Encoding / Subsetting** | TrueType Unicode Identity-H | `BaseFont.IDENTITY_H`, `BaseFont.EMBEDDED` |
| **Backend Framework** | Spring Boot | 3.3.5 / Spring Security 6 / Spring Data JPA |
| **Security & Auth** | Stateless JWT Bearer Authentication | JJWT 0.12.6 with Ownership RBAC Checks |

### Maven Dependency Configuration (`backend/pom.xml`)
```xml
<dependency>
    <groupId>com.github.librepdf</groupId>
    <artifactId>openpdf</artifactId>
    <version>2.0.3</version>
</dependency>
```

---

## 3. Bilingual Unicode and Font Embedding

### Font Strategy
To avoid missing-glyph tofu blocks (`□`) or broken Devanagari conjuncts (*jodakshare*) on diverse operating systems, the backend bundles Microsoft's Devanagari TrueType font files:
- Regular: `backend/src/main/resources/fonts/mangal.ttf`
- Bold: `backend/src/main/resources/fonts/mangalb.ttf`

### TrueType Font Initialization
`PdfReportService` dynamically loads font byte streams from the classpath using:
```java
byte[] fontBytes = getClass().getResourceAsStream("/fonts/mangal.ttf").readAllBytes();
BaseFont bf = BaseFont.createFont("mangal.ttf", BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, fontBytes, null);
```
- **`BaseFont.IDENTITY_H`**: Unicode character mapping supporting Devanagari code points (U+0900 to U+097F).
- **`BaseFont.EMBEDDED`**: Embeds the font subset directly into the PDF binary so recipients can view and print the PDF accurately on any device without external font dependencies.

---

## 4. REST API Endpoint Specification

### Endpoint Signature
```http
GET /api/v1/scans/{scanId}/report?lang={en|mr}
```

### Request Headers
```http
Authorization: Bearer <jwt-token>
Accept: application/pdf
```

### Path & Query Parameters
| Parameter | Type | In | Required | Default | Description |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `scanId` | `Long` | Path | Yes | — | Unique identifier of the scanned sample record. |
| `lang` | `String` | Query | No | `en` | Language code: `en` (English) or `mr` (Marathi). |

### Response Headers
```http
HTTP/1.1 200 OK
Content-Type: application/pdf
Content-Disposition: inline; filename="pomegranate_health_bulletin_{scanId}_{lang}.pdf"
Content-Length: <byte-count>
```

---

## 5. Security, Authorization & Ownership Isolation

The endpoint enforces strict multi-tenant data access control:
1. **Authentication Requirement:** The request must carry a valid stateless JWT in the `Authorization: Bearer ...` header. Unauthenticated requests receive `401 Unauthorized`.
2. **Farmer Isolation:** A user with role `ROLE_FARMER` can **only** generate reports for scans where `scan.user.username` matches the authenticated subject. Unauthorized attempts receive `403 Forbidden`.
3. **Expert / Admin Access:** Users with `ROLE_EXPERT` or `ROLE_ADMIN` are authorized to generate reports for any scan across the platform.
4. **Scan Existence:** If the requested `scanId` does not exist in the database, the server returns `404 Not Found`.
5. **Language Validation:** Only `en` and `mr` are supported. Any unsupported language code returns `400 Bad Request`.
6. **Data Sanitization:** Stack traces, absolute server filesystem paths, internal database identifiers, and sensitive API secrets are never exposed in error responses or PDF metadata.

---

## 6. Report Layout & Visual Design

The generated document adheres to professional agricultural publication standards:
- **Dimensions:** ISO 216 standard A4 (595 x 842 pt) with 36 pt margins.
- **Palette:**
  - Header Banner: Pomegranate Forest Green (`#1E4D2B`)
  - Accent / Borders: Deep Sage (`#2E7D32`) and Earth Green (`#388E3C`)
  - Highlight Boxes: Pale Amber / Soft Gray (`#F9FBE7` / `#F5F5F5`)
  - Text Primary: Charcoal Dark (`#212121`)
  - Warning Banner: Amber Orange (`#E65100` / `#FFF3E0`)
- **Page Numbering:** Managed by `HeaderFooterPageEvent` implementing `PdfPageEventHelper`, printing `Page X of Y` and official timestamp in the footer.

### Structured Report Sections:
1. **Header Banner:**
   - Platform title: *"ICAR-NRCP Guided Pomegranate Crop Health Bulletin"* (English) / *"डाळिंब पीक आरोग्य व रोग निदान पत्रिका"* (Marathi)
   - Report ID, generation timestamp, scan ID, and bilingual language badge.
2. **Submitted Sample:**
   - Embedded original scan image (scaled to max 200x160 pt, preserving aspect ratio).
   - Filename, upload timestamp, and image format.
3. **Diagnostic Summary:**
   - Predicted disease class (in English and Marathi).
   - XGBoost Softmax probability (e.g., `94.2%`).
   - Ridge Classifier decision margin gap (e.g., `+1.8420`).
   - Concordance status: `AGREEMENT` or `DISAGREEMENT`.
   - Decision Engine Policy: `PREDICTION_ACCEPTED` or `REVIEW_REQUIRED`.
4. **Visual Explainability (Grad-CAM):**
   - Embedded Grad-CAM heatmap visualization (if generated).
   - Prominent disclaimer: *“Grad-CAM highlights neural network spatial activation regions; it does not constitute clinical or microbiological confirmation.”*
5. **Disease Advisory (ICAR-NRCP Solapur Grounded):**
   - Symptoms, preventive measures, cultural orchard practices, and monitoring schedules.
   - All localized in authentic Marathi and technical English.
6. **Lesion Severity Assessment:**
   - Honest disclosure of `SEVERITY_UNAVAILABLE`.
   - Explicit disclaimer that automated pixel-level lesion segmentation is unavailable, preventing scientific fabrication.
7. **Expert Agronomist Review (Human-in-the-Loop):**
   - Review status (`APPROVED`, `CORRECTED`, or `REJECTED`), reviewer username, review timestamp, and agronomic field notes.
   - If unreviewed, clearly states: *“No verified expert review has been recorded for this scan.”*
8. **Limitations & Statutory Disclaimers:**
   - Warning that AI predictions are diagnostic decision aids and not autonomous prescriptions.
   - Strict prohibition of unverified pesticide application without field agronomist consultation.
9. **Scientific Source Attributions:**
   - Citations to official ICAR-NRCP Solapur extension bulletins and technical manuals.

---

## 7. Sample API Requests & PowerShell Client Commands

### Scenario A: Download English Report as Farmer
```powershell
# 1. Authenticate to obtain JWT token
$loginBody = @{
    username = "farmer_ramesh"
    password = "FarmerPassword123!"
} | ConvertTo-Json

$authResponse = Invoke-RestMethod -Uri "http://localhost:8080/api/v1/auth/login" `
    -Method Post `
    -ContentType "application/json" `
    -Body $loginBody

$token = $authResponse.token

# 2. Download English Diagnostic PDF Bulletin for Scan #1
$headers = @{
    Authorization = "Bearer $token"
}

$outputFile = "pomegranate_health_bulletin_1_en.pdf"
Invoke-WebRequest -Uri "http://localhost:8080/api/v1/scans/1/report?lang=en" `
    -Headers $headers `
    -OutFile $outputFile

Write-Host "English report successfully saved to $outputFile"
```

### Scenario B: Download Marathi Report as Agronomist
```powershell
# 1. Authenticate as expert agronomist
$loginBody = @{
    username = "expert_patil"
    password = "ExpertPassword123!"
} | ConvertTo-Json

$authResponse = Invoke-RestMethod -Uri "http://localhost:8080/api/v1/auth/login" `
    -Method Post `
    -ContentType "application/json" `
    -Body $loginBody

$token = $authResponse.token

# 2. Download Marathi Diagnostic PDF Bulletin for Scan #1
$headers = @{
    Authorization = "Bearer $token"
}

$outputFile = "pomegranate_health_bulletin_1_mr.pdf"
Invoke-WebRequest -Uri "http://localhost:8080/api/v1/scans/1/report?lang=mr" `
    -Headers $headers `
    -OutFile $outputFile

Write-Host "Marathi report successfully saved to $outputFile"
```

---

## 8. Automated Testing & Verification

### Test Coverage Summary
- **Unit Tests (`PdfReportServiceTest.java` - 7 tests):**
  - `generateEnglishReport_generatesValidPdfHeaderAndStructure`: Validates `%PDF-` signature and standard PDF document structure.
  - `generateMarathiReport_embedsUnicodeDevanagariFont`: Validates embedded Devanagari font rendering without character truncation.
  - `generateReport_withGradCamHeatmap_embedsHeatmap`: Validates dual-image embedding (source image + Grad-CAM overlay).
  - `generateReport_withReviewRequired_displaysAlertBox`: Validates alert banner display on model disagreement.
  - `generateReport_withExpertReview_displaysReviewSection`: Validates display of expert agronomist notes and status.
  - `generateReport_withInvalidLanguage_throwsException`: Validates rejection of unsupported language codes.
  - `generateSampleReportsToDisk`: Writes sample PDFs to `storage/reports/` for offline visual inspection.
- **Integration Tests (`PdfReportControllerIntegrationTest.java` - 6 tests):**
  - `getReport_asFarmerOwner_returnsEnglishPdf`: Status 200, Content-Type `application/pdf`, PDF magic bytes.
  - `getReport_asFarmerOwner_returnsMarathiPdf`: Status 200, Content-Type `application/pdf`, valid Marathi PDF.
  - `getReport_asOtherFarmer_returnsForbidden`: Status 403 Forbidden for cross-tenant access attempt.
  - `getReport_asExpert_allowsAccessToAnyScan`: Status 200 OK for agronomist expert role.
  - `getReport_nonExistentScan_returnsNotFound`: Status 404 Not Found.
  - `getReport_unauthenticated_returnsUnauthorized`: Status 401 Unauthorized.

### Execution Command
```powershell
cd [local project directory]\backend
mvn test -Dtest=PdfReportServiceTest,PdfReportControllerIntegrationTest
```
Result: **13/13 passing tests**, 0 failures, 0 errors.

---

## 9. Known Limitations & Recommendations

1. **Devanagari Text Shaping in Standard OpenPDF:** OpenPDF provides TrueType Unicode font embedding and glyph mapping via `BaseFont.IDENTITY_H`. Complex Devanagari ligatures render accurately with Mangal TTF; for intricate OpenType kerning features, full HarfBuzz shaping can be considered in Phase 10 if necessary.
2. **Ephemeral Generation:** Diagnostic reports are rendered on-demand in-memory and streamed directly over HTTP rather than persistently stored on disk, eliminating file accumulation and privacy exposure risks.
3. **Severity Scope:** Until pixel-level segmentation masks are curated with annotated surface area percentages, severity is strictly reported as `SEVERITY_UNAVAILABLE` to maintain scientific integrity.

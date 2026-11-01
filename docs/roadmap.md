# Prioritized Implementation Roadmap
## Pomegranate Crop Disease Detection and Intelligent Advisory System

### Execution Philosophy
To adhere strictly to the engineering rules:
1. **Never skip or simulate core components:** Every module is built upon executable, testable code.
2. **Deterministic & Leakage-Free:** Features extracted once from clean, non-leaking dataset splits.
3. **Layered Verification:** Each phase must pass automated tests before proceeding to downstream integrations.

---

### Step-by-Step Implementation Roadmap

```text
===================================================================================
PHASE 1: Requirement Analysis & Architectural Foundation [COMPLETED / IN PROGRESS]
-----------------------------------------------------------------------------------
[x] 1.1 Compile IEEE-compliant Software Requirements Specification (SRS)
[x] 1.2 Detail High-Level and Low-Level System Design (HLSD / LLD)
[x] 1.3 Produce complete Database ERD, Schema DDL, and Bilingual Seed Data
[x] 1.4 Establish modular project directory tree and multi-service skeleton
[x] 1.5 Define 10-month execution plan, Gantt chart, and dependency graph
[x] 1.6 Verify local runtime environments (Python 3.14, Java 24, Node.js 24, PostgreSQL 18)

===================================================================================
PHASE 2: Dataset Ingestion, Preprocessing & Deterministic Splitting [COMPLETED]
-----------------------------------------------------------------------------------
[x] 2.1 Pomegranate leaf & fruit disease dataset directory setup & structure validation
[x] 2.2 Corrupt image verification, resolution check & format standardization (JPEG/PNG)
[x] 2.3 Per-class distribution audit and class imbalance compensation plan
[x] 2.4 Deterministic, non-leaking split generation (Train: 70%, Val: 15%, Test: 15%)
[x] 2.5 Training-only data augmentation pipeline (rotation, zoom, horizontal flip)

===================================================================================
PHASE 3: CNN Feature Extraction Engine (MobileNetV2) [COMPLETED]
-----------------------------------------------------------------------------------
[x] 3.1 Instantiate MobileNetV2 pretrained on ImageNet (weights='imagenet', include_top=False)
[x] 3.2 Append Global Average Pooling (GAP) layer yielding exactly 1280-dimensional vectors
[x] 3.3 Implement batch feature extraction with progress tracking and caching (.npy format)
[x] 3.4 Validate reproducibility and embedding dimension integrity (verify shape: [N, 1280])

===================================================================================
PHASE 4: Dual Machine Learning Classifier Implementation [COMPLETED]
-----------------------------------------------------------------------------------
[x] 4.1 Feature standardization (StandardScaler fitted strictly on training partition via Pipeline)
[x] 4.2 Model A: XGBoost Classifier with multiclass softprob objective and shallow trees (max_depth=2)
[x] 4.3 Model B: Ridge Classifier with L2 regularization (alpha=10.0, balanced weights, temperature scaling)
[x] 4.4 Model serialization (saving joblib artifacts, native JSON, label encoder, and config metadata)
[x] 4.5 Strict holdout test evaluation: accuracy, balanced accuracy, macro/weighted F1, confusion matrices
[x] 4.6 Small-dataset caveats and automated test suite verification (24/24 passing tests)

===================================================================================
PHASE 5: Trustworthy AI Modules (Uncertainty, Disagreement Engine, XAI & Severity) [COMPLETED]
-----------------------------------------------------------------------------------
[x] 5.1 Decision Engine & Prediction Policy (PREDICTION_ACCEPTED, REVIEW_REQUIRED, INVALID_INPUT, MODEL_ERROR)
[x] 5.2 Uncertainty metrics: XGBoost predictive entropy and Ridge margin gap with strict probability separation
[x] 5.3 Grad-CAM reconnected to MobileNetV2 final conv layer ('out_relu') with Ridge linear head weights
[x] 5.4 Feature explainers: Ridge linear contributions (W_c * Z_norm) and XGBoost tree importance
[x] 5.5 Severity estimation feasibility: SeverityEstimatorInterface safely returning SEVERITY_UNAVAILABLE
[x] 5.6 Automated regression testing (35/35 tests passing) and functional demonstration script

===================================================================================
PHASE 6: FastAPI AI Microservice & ICAR-NRCP Advisory Engine [COMPLETED]
-----------------------------------------------------------------------------------
[x] 6.1 FastAPI microservice architecture with single-load model lifespan persistence
[x] 6.2 Implementation of 7 REST endpoints (/health, /info, /predict, /explain, /advisory, /reviews)
[x] 6.3 Data-driven bilingual ICAR-NRCP advisory catalog in English and Marathi
[x] 6.4 Security controls: 10 MB upload limit, zero raw image retention, sanitized errors, CORS
[x] 6.5 Review case repository with in-memory development mode fallback
[x] 6.6 Full regression testing suite passing (53/53 tests green)

===================================================================================
PHASE 7: Spring Boot Enterprise Backend Development [COMPLETED]
-----------------------------------------------------------------------------------
[x] 7.1 Spring Boot 3.3.5 enterprise backend setup with Spring Data JPA and Flyway migrations
[x] 7.2 Secure authentication: BCrypt (12 rounds) password hashing, stateless JWT with JJWT 0.12.6
[x] 7.3 Role-Based Access Control (RBAC): ROLE_FARMER, ROLE_EXPERT, ROLE_ADMIN
[x] 7.4 AiServiceClient: Reactive WebClient typed communication with FastAPI (:8000)
[x] 7.5 Scan lifecycle: Upload validation, safe file storage, persistence, and ownership isolation
[x] 7.6 Bilingual agricultural advisory orchestration with ICAR-NRCP verified guidance
[x] 7.7 Agronomist review workflow (/api/v1/reviews) for human-in-the-loop diagnosis
[x] 7.8 Comprehensive automated test suite passing (31/31 Java tests green, 53/53 Python tests green)

===================================================================================
PHASE 8: Diagnostic PDF Health Bulletin Generation Engine [COMPLETED]
-----------------------------------------------------------------------------------
[x] 8.1 OpenPDF 2.0.3 integration with Spring Boot backend
[x] 8.2 Embedded Microsoft Devanagari TrueType font (Mangal) with Unicode Identity-H encoding
[x] 8.3 Bilingual PDF generation service (`PdfReportService`) supporting English (`en`) and Marathi (`mr`)
[x] 8.4 REST API endpoint (`GET /api/v1/scans/{scanId}/report?lang=en|mr`) with streamable responses
[x] 8.5 Strict multi-tenant authorization & ownership isolation (farmers restricted to own scans)
[x] 8.6 Dual-classifier metrics, uncertainty alerts, Grad-CAM visualization & ICAR-NRCP advisory inclusion
[x] 8.7 Honest disclosure of `SEVERITY_UNAVAILABLE` without lesion ratio fabrication
[x] 8.8 Human-in-the-loop expert review integration & statutory chemical disclaimer
[x] 8.9 Comprehensive automated tests (44/44 backend Java tests passing, 53/53 AI tests passing)

===================================================================================
PHASE 9: Farmer-Centric React Web Application [COMPLETED]
-----------------------------------------------------------------------------------
[x] 9.1 React 19 + TypeScript + Vite setup with modern accessible agricultural styling and responsive grid
[x] 9.2 Seamless bilingual internationalization (i18n) toggle (English / Marathi) with Devanagari typography
[x] 9.3 Drag-and-drop & mobile camera image upload component with live validation (JPEG/PNG <= 10 MB)
[x] 9.4 Diagnostic results view: dual model cards (XGBoost Softmax vs. Ridge margin), agreement badge, Grad-CAM viewer
[x] 9.5 Scan history timeline, searchable records, and one-click bilingual PDF health bulletin downloader
[x] 9.6 Agronomist expert review console (/reviews) with determination submission for human-in-the-loop validation
[x] 9.7 Interactive diagnostic showcase with scanner laser beam and live inference simulator
[x] 9.8 Parakram.site inspired visual presentation, product storytelling rhythm, and glassmorphic aesthetics
[x] 9.9 Comprehensive automated test suite (20/20 Vitest tests passing, 44/44 backend Java tests passing, 53/53 AI tests passing)

===================================================================================
PHASE 10: System Integration, Dockerization & Academic Defense
-----------------------------------------------------------------------------------
[ ] 10.1 Docker Compose multi-container configuration (PostgreSQL, FastAPI, Spring Boot, React)
[ ] 10.2 Comprehensive user guide and deployment manual
[ ] 10.3 Complete academic dissertation chapters, IEEE-format research paper, and demonstration script
```

# Pomegranate Crop Disease Detection and Intelligent Advisory System
### Using CNN Feature Extraction (MobileNetV2), XGBoost and Ridge Classifier

[![Project Status](https://img.shields.io/badge/Status-Phase_9_Frontend_Completed-brightgreen.svg)]()
[![Backend](https://img.shields.io/badge/Backend-Spring%20Boot%203.4%2B-blue.svg)]()
[![AI Service](https://img.shields.io/badge/AI_Engine-FastAPI%20%7C%20MobileNetV2%20%7C%20XGBoost%20%7C%20Ridge-orange.svg)]()
[![Frontend](https://img.shields.io/badge/Frontend-React%2019%20%7C%20TypeScript%20%7C%20Vite%20%7C%20Vitest-cyan.svg)]()
[![Database](https://img.shields.io/badge/Database-PostgreSQL%2018-blueviolet.svg)]()

---

## 1. Project Overview
This project delivers a production-grade, scientifically evaluated academic platform for early detection, severity assessment, and bilingual advisory of pomegranate (*Punica granatum L.*) crop diseases.

Unlike basic prototypes that perform end-to-end black-box fine-tuning without transparency, this architecture separates **dense feature representation extraction** (via pretrained MobileNetV2 Global Average Pooling) from **interpretable classification and comparative modeling** (XGBoost vs. Ridge Classifier). The system features **uncertainty quantification**, **Grad-CAM visual explainability**, **lesion-ratio severity estimation**, and **ICAR-NRCP grounded bilingual advisory** in **English** and **Marathi (मराठी)**.

---

## 2. System Architecture

```text
+-----------------------------------------------------------------------------------+
|                           Client Tier (React 18 + Vite)                           |
|       [Farmer Portal]  <--->  [Expert Reviewer]  <--->  [Admin Dashboard]         |
|                     (Bilingual: English & Marathi | Responsive)                   |
+------------------------------------------+----------------------------------------+
                                           | HTTPS / JSON / Multipart
                                           v
+-----------------------------------------------------------------------------------+
|                 Application Orchestration Tier (Spring Boot 3.4+)                 |
|   - Security & JWT Auth Filter     - Scan Management & Audit Trail                |
|   - AI Gateway Client (WebClient)  - OpenPDF Report Generation Engine             |
+------------------------------------------+----------------------------------------+
                                           | Internal HTTP REST (Port 8000)
                                           v
+-----------------------------------------------------------------------------------+
|                     AI Inference Microservice (FastAPI + Python)                  |
|   - Image Quality Guard (Laplacian Blur & Brightness Checks)                      |
|   - MobileNetV2 GAP Feature Extractor (1280-dimensional vectors)                  |
|   - Model A: XGBoost Classifier (Multiclass Softmax Probabilities)                |
|   - Model B: Ridge Classifier (L2 Regularized + Platt Scaling Calibration)        |
|   - Uncertainty & Disagreement Engine (Rejection Threshold tau = 0.75)            |
|   - Explainability (Grad-CAM Saliency Overlay)                                    |
|   - Severity Estimator (Tissue vs Necrosis Area % Ratio)                          |
+-----------------------------------------------------------------------------------+
                                           |
                                           v
+-----------------------------------------------------------------------------------+
|                                 Persistence Tier                                  |
|   - PostgreSQL 18: scans, predictions, severity_results, advisories, audit_logs   |
|   - File System: storage/uploads, storage/heatmaps, storage/reports               |
+-----------------------------------------------------------------------------------+
```

---

## 3. Project Documentation Index
- [Software Requirements Specification (SRS)](docs/SRS.md)
- [System Architecture Specification](docs/architecture.md)
- [High-Level System Design (HLSD)](docs/HLSD.md)
- [Low-Level Design (LLD)](docs/LLD.md)
- [Database Design Specification](docs/database_design.md)
- [Ten-Month Execution Plan](docs/execution_plan.md)
- [Prioritized Implementation Roadmap](docs/roadmap.md)
- [Database Schema DDL](database/schema.sql)
- [Database Seed Data (ICAR-NRCP)](database/seed.sql)
- [Diagnostic PDF Report Generation Engine](docs/pdf_report_generation.md)
- [Frontend Architecture Specification](docs/frontend_architecture.md)

---

## 4. Technology Stack and Prerequisites

| Component | Technology | Version Tested |
| :--- | :--- | :--- |
| **Operating System** | Windows 11 / Linux Ubuntu | Windows 11 (tested) |
| **AI / Machine Learning** | Python, TensorFlow/Keras, scikit-learn, XGBoost | Python 3.14 / 3.11+, TF 2.22, XGBoost 3.4.1, scikit-learn 1.9 |
| **Backend API** | Java, Spring Boot, Spring Security, JPA/Hibernate | Java 24 LTS, Maven 3.9.11, Spring Boot 3.4+ |
| **Frontend Web** | React, Vite, Axios, Lucide Icons, Vanilla/Tailwind CSS | Node.js 24.12+, npm 11.6+ |
| **Relational Database** | PostgreSQL | PostgreSQL 18 (active service) |

---

---

## 5. Implementation Status and Phase Verification

- **Phase 1: Requirements, Architecture & Project Foundation:** Completed & Approved.
- **Phase 2: Dataset Collection, Verification & Reproducible Splitting:** Completed & Tested.
  - Manifests: `fruit_master_manifest.csv`, `fruit_train_manifest.csv`, `fruit_val_manifest.csv`, `fruit_test_manifest.csv`
  - Zero cross-split leakage verified across all partitions.
- **Phase 3: MobileNetV2 CNN Feature Extraction:** Completed & Tested.
  - Model: MobileNetV2 (ImageNet weights, frozen GAP layer producing 1280-d dense embeddings).
  - Saved Features: `train_features.npy` (36, 1280), `val_features.npy` (5, 1280), `test_features.npy` (5, 1280), `train_features_base.npy` (10, 1280).
- **Phase 4: Train and Compare XGBoost vs Ridge Classifier:** Completed & Tested.
  - Model A: XGBoost (`max_depth=2`, `n_estimators=30`, `lr=0.08`, `objective='multi:softprob'`).
  - Model B: Ridge Classifier Pipeline (`StandardScaler` + `RidgeClassifier(alpha=10.0, class_weight='balanced')`).
  - Artifacts: Saved to `ai-service/models/fruit/` (`xgb_model.joblib`, `xgb_model.json`, `ridge_pipeline.joblib`, `label_encoder.json`, `training_config.json`).
  - Holdout Test Benchmark (5 samples, 1 per class):
    - **Ridge Classifier:** Accuracy: 100.0%, Macro-F1: 1.0000, Training time: 0.016s, Latency: 0.418 ms/img.
    - **XGBoost Classifier:** Accuracy: 60.0%, Macro-F1: 0.4667, Training time: 2.025s, Latency: 0.517 ms/img.
    - **Classifier Agreement Rate:** 60.0% (3 agreed, 2 disagreed). Disagreements serve as an empirical signal for Phase 5 uncertainty gating.
  - Reports: `model_comparison.json`, `model_comparison.md`, `test_predictions.csv`, `xgb_confusion_matrix.png`, `ridge_confusion_matrix.png`.
- **Phase 5: Uncertainty, Model Disagreement, Explainability & Severity Feasibility:** Completed & Tested.
  - Decision Engine: Implemented in `ai-service/src/prediction/decision_engine.py` with 4 explicit outcomes (`PREDICTION_ACCEPTED`, `REVIEW_REQUIRED`, `INVALID_INPUT`, `MODEL_ERROR`).
  - Uncertainty Metrics: XGBoost predictive entropy ($H(P)$ in bits) and Ridge margin gap with strict isolation (Ridge margins are never reported as calibrated probabilities).
  - Explainable AI: MobileNetV2 `out_relu` Grad-CAM heatmap generator (`ai-service/src/explainability/gradcam.py`) and Ridge/XGBoost feature attributions with biological caveats.
  - Severity Feasibility: Implemented `SeverityEstimatorInterface` safely yielding `SEVERITY_UNAVAILABLE` until pixel-level lesion mask ground truth is curated, preventing data fabrication.
  - Unified Inference Service: `PomegranatePredictor` in `ai-service/src/prediction/inference_service.py`.
  - Demonstration: Verified all 4 decision scenarios via `ai-service/scripts/demonstrate_inference.py`.
  - Automated Test Suite: **35/35 passing tests** across Phase 2, 3, 4, and 5 (`pytest ai-service/tests/ -v`).

- **Phase 6: FastAPI AI Microservice & ICAR-NRCP Advisory Engine:** Completed & Tested.
  - Endpoints: 7 REST endpoints exposed (`/health`, `/api/v1/info`, `/api/v1/predict`, `/api/v1/explain`, `/api/v1/advisory/{disease}`, `/api/v1/advisory`, `/api/v1/reviews`).
  - Architecture: Lifespan single-load persistence for MobileNetV2, XGBoost, Ridge, and Advisory Catalog (~60 ms per request).
  - Bilingual Advisory: Grounded in official ICAR-NRCP Solapur extension publications in English and Marathi.
  - Test Suite: **18/18 passing tests** in `test_api_endpoints.py`, full Python suite **53/53 passed**.
- **Phase 7: Spring Boot Enterprise Backend Development:** Completed & Tested.
  - Architecture: Spring Boot 3.3.5 enterprise backend, Spring Security 6, JJWT 0.12.6, Spring Data JPA, Flyway migrations (`V1__init_schema.sql`, `V2__seed_data.sql`).
  - Integration: `AiServiceClient` via reactive `WebClient` communicating with FastAPI (`:8000`) with bounded timeouts and fail-safe handling (HTTP 503/504).
  - Security & Roles: BCrypt 12 rounds password hashing, stateless JWT Bearer token authentication, Role-Based Access Control (`ROLE_FARMER`, `ROLE_EXPERT`, `ROLE_ADMIN`), user ownership isolation.
  - Human-in-the-Loop Reviews: `/api/v1/reviews` agronomist review workflow allowing expert corrections and notes.
  - Automated Tests: **31/31 Java tests passing** (`mvn test` in `backend/`), full Python regression suite **53/53 tests passing**.

- **Phase 8: Diagnostic PDF Health Bulletin Generation Engine:** Completed & Tested.
  - PDF Generation Service: Built `PdfReportService` using OpenPDF 2.0.3 with A4 layout and dynamic page numbering event listener.
  - Bilingual Typography: Embedded Microsoft TrueType Devanagari font (`mangal.ttf`) with `BaseFont.IDENTITY_H` encoding for authentic Marathi rendering.
  - Report Content: Synthesizes dual-classifier metrics (XGBoost Softmax vs. Ridge margin), uncertainty alerts, Grad-CAM heatmap visualization, ICAR-NRCP advisory, honest `SEVERITY_UNAVAILABLE` disclosure, and agronomist review notes.
  - API Endpoint: Exposed `GET /api/v1/scans/{scanId}/report?lang=en|mr` with strict multi-tenant ownership enforcement (farmers isolated to own scans; agronomists/admins access all).
- **Phase 9: Farmer-Centric React Web Application:** Completed & Tested.
  - Client Architecture: Built responsive React 19 + TypeScript 5.8 + Vite Single Page Application in `frontend/` communicating strictly via Spring Boot API Gateway (`:8080`).
  - Bilingual i18n Engine: Seamless English and Marathi (मराठी) toggling with authentic Devanagari typography (`Noto Sans Devanagari`) and ICAR-NRCP agricultural vocabulary.
  - Diagnostic Interface: Drag-and-drop image upload with live client-side validation (JPEG/PNG, <= 10 MB limit) and real-time preview.
  - Dual-Classifier Results: Distinct cards for XGBoost softprob probability (e.g. `94.2%`) and Ridge hyperplane distance (`margin_gap`, e.g. `+1.84`), strictly preventing margin-to-probability misrepresentation.
  - Explainability & Honest Disclosure: MobileNetV2 `out_relu` Grad-CAM heatmap viewer with biological caveats and transparent `SEVERITY_UNAVAILABLE` reporting.
  - ICAR-NRCP Advisory Library: Searchable agricultural encyclopedia with Organic, Chemical, and Cultural management practices plus statutory chemical disclaimers.
  - Agronomist Review Console: Review queue for `ROLE_EXPERT` / `ROLE_ADMIN` with case inspection, determination recording (`APPROVED`, `CORRECTED`, `REJECTED`), and field note synchronization.
  - Bilingual PDF Downloader: Native blob stream handling for instant A4 health bulletin downloads in English and Marathi.
  - Interactive Simulator & Showcase: Inspired by the presentation and product storytelling of Parakram.site, featuring an animated laser scanning line, sample class switcher, and real-time inference simulator.
  - Automated Tests: **20/20 Vitest unit & integration tests passing** across 7 test suites (`auth`, `navigation_rbac`, `scan_upload`, `diagnostic_results`, `expert_review`, `scan_history`, `landing_interactive`). Total project passing tests: **117**.

### Operational Commands

#### 1. Start the FastAPI Python AI Microservice (Port 8000)
```powershell
# Navigate to project root
cd [local project directory]

# Start FastAPI service
python -m uvicorn "ai-service.src.api.app:app" --host 127.0.0.1 --port 8000 --reload
```
Interactive Swagger documentation: `http://127.0.0.1:8000/docs`

#### 2. Start the Spring Boot Enterprise Backend (Port 8080)
```powershell
# Navigate to backend directory
cd [local project directory]\backend

# Run with active profile (requires PostgreSQL running locally or in-memory test profile)
mvn spring-boot:run
```
Backend Health Probe: `http://localhost:8080/api/v1/health`<br>
Backend Capabilities: `http://localhost:8080/api/v1/capabilities`

#### 3. Start the Farmer-Centric React Web Application (Port 5173)
```powershell
# Navigate to frontend directory
cd [local project directory]\frontend

# Install dependencies (first time only)
npm install

# Start Vite development server
npm run dev
```
Farmer Portal URL: `http://localhost:5173/`

#### 4. Download a Diagnostic PDF Health Bulletin (PowerShell)
```powershell
# Authenticate and obtain JWT
$loginRes = Invoke-RestMethod -Uri "http://localhost:8080/api/v1/auth/login" `
    -Method Post -ContentType "application/json" `
    -Body '{"username":"farmer_ramesh","password":"FarmerPassword123!"}'

# Download English Report
Invoke-WebRequest -Uri "http://localhost:8080/api/v1/scans/1/report?lang=en" `
    -Headers @{ Authorization = "Bearer $($loginRes.token)" } `
    -OutFile "storage/reports/pomegranate_health_bulletin_1_en.pdf"

# Download Marathi Report (मराठी)
Invoke-WebRequest -Uri "http://localhost:8080/api/v1/scans/1/report?lang=mr" `
    -Headers @{ Authorization = "Bearer $($loginRes.token)" } `
    -OutFile "storage/reports/pomegranate_health_bulletin_1_mr.pdf"
```

#### 5. Run Automated Tests Across All Three Stacks (117 Total Tests)

**Run React Frontend Vitest Suite (20 tests):**
```powershell
cd [local project directory]\frontend
npm test
```

**Run Spring Boot Java Test Suite (44 tests):**
```powershell
cd [local project directory]\backend
mvn test
```

**Run Python AI Microservice Test Suite (53 tests):**
```powershell
cd [local project directory]
pytest ai-service/tests/ -v
```

---

## 6. Next Step: Phase 10
The final milestone is **Phase 10: System Integration, Dockerization & Academic Defense**:
- Multi-container Docker Compose deployment (`postgres`, `fastapi`, `spring-boot`, `react-web`).
- Production reverse-proxy and SSL/TLS configuration.
- Comprehensive deployment manual and academic dissertation documentation.

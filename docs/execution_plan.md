# Ten-Month Academic Execution Plan & Milestones
## Pomegranate Crop Disease Detection and Intelligent Advisory System

### 1. Master Milestone Timeline (10 Months)

| Month | Phase | Subtasks & Focus Areas | Deliverables | Milestone Gate |
| :---: | :--- | :--- | :--- | :--- |
| **M1** | **Phase 1: Requirements & Architecture** | Stakeholder requirements, SRS compilation, high-level & low-level architecture, database schema, environment setup. | SRS document, HLSD/LLD diagrams, initialized git repo, database DDL scripts. | **M1 Approved:** Architecture & SRS baseline established. |
| **M2** | **Phase 2: Dataset Acquisition & Cleaning** | Sourcing pomegranate leaf & fruit images, deduplication, corrupt file checks, train/val/test deterministic splits (70/15/15). | Verified dataset repository, cleaning logs, split manifest files, class distribution report. | **M2 Approved:** Leakage-free, balanced dataset ready. |
| **M3** | **Phase 3: CNN Feature Extraction (MobileNetV2)** | Pretrained MobileNetV2 pipeline, GAP layer extraction, batch caching, 1280-d embedding serialization (`.npy`/`.h5`). | Preprocessing scripts, feature extractor module, cached embeddings for Train/Val/Test. | **M3 Approved:** Verified 1280-d feature vectors generated. |
| **M4** | **Phase 4: ML Classifiers (XGBoost & Ridge)** | Training XGBoost with multiclass softmax, training Ridge Classifier with L2 tuning, calibration using Platt scaling. | Serialized model files (`xgb_model.json`, `ridge_model.joblib`), calibration curves. | **M4 Approved:** Both classifiers achieving $\ge 90\%$ test accuracy. |
| **M5** | **Phase 5: Comparative Evaluation & Ablation** | Side-by-side evaluation using identical test splits: Accuracy, Precision, Recall, F1, Latency, Confusion Matrix. | Model comparison matrix, ablation study report, error analysis charts. | **M5 Approved:** Fair benchmark report documented. |
| **M6** | **Phase 6: Uncertainty, XAI & Severity** | Uncertainty gating ($\tau_{\text{conf}}$, entropy, agreement check), Grad-CAM heatmap generator, lesion surface % segmentation. | Uncertainty module, Grad-CAM visualization engine, severity segmentation script. | **M6 Approved:** Trustworthy AI modules tested. |
| **M7** | **Phase 7: Knowledge Base & AI Microservice** | ICAR-NRCP advisory mapping, FastAPI REST endpoints (`/predict`, `/explain`, `/severity`), automated test suite. | Running FastAPI service with Swagger documentation, integration test reports. | **M7 Approved:** AI API verified and dockerized. |
| **M8** | **Phase 8: Spring Boot Backend & Security** | JWT authentication, user management, scan history CRUD, AI gateway WebClient with fallback, OpenPDF report engine. | Executable Spring Boot JAR, passing JUnit test suite, Swagger API docs. | **M8 Approved:** Robust orchestration backend functional. |
| **M9** | **Phase 9: Frontend Dashboard & i18n** | React 18 UI with camera/upload interface, dual English/Marathi localization, heatmap visualizer, scan timeline. | Interactive React web application, responsive mobile view, user acceptance tests. | **M9 Approved:** End-to-end user experience verified. |
| **M10** | **Phase 10: Final Deployment & Defense Prep** | Docker Compose orchestration, comprehensive project documentation, IEEE-format research paper, live viva demo script. | Final engineering report, project code package, demonstration video, slides. | **M10 Final:** Capstone project submission & viva voce defense. |

---

### 2. Dependency Flow Graph

```mermaid
graph TD
    P1[Phase 1: SRS & Architecture Design] --> P2[Phase 2: Dataset Pipeline & Clean Splits]
    P2 --> P3[Phase 3: MobileNetV2 1280-d Feature Extraction]
    P3 --> P4A[Phase 4A: XGBoost Model Training & Tuning]
    P3 --> P4B[Phase 4B: Ridge Classifier Training & Calibration]
    P4A & P4B --> P5[Phase 5: Fair Comparative Evaluation & Benchmarks]
    P5 --> P6A[Phase 6A: Uncertainty Quantification & OOD Rejection]
    P3 --> P6B[Phase 6B: Grad-CAM Explainable AI Heatmaps]
    P2 --> P6C[Phase 6C: Lesion-Ratio Severity Segmentation]
    P6A & P6B & P6C --> P7[Phase 7: FastAPI AI Microservice & ICAR Advisory]
    P1 --> P8A[Phase 8A: PostgreSQL Database & DDL Setup]
    P7 & P8A --> P8B[Phase 8B: Spring Boot Business Logic & PDF Engine]
    P8B --> P9[Phase 9: React Bilingual Web Dashboard]
    P9 --> P10[Phase 10: System Integration, Docker & Final Academic Defense]
```

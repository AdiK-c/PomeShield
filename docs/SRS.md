# Software Requirements Specification (SRS)
## Pomegranate Crop Disease Detection and Intelligent Advisory System Using CNN Feature Extraction, XGBoost and Ridge Classifier

**Document Version:** 1.0.0<br>
**Project Category:** Final Year Engineering Capstone Project / Applied AI in Agriculture<br>
**Author / Engineering Team:** Senior Engineering & Research Team<br>
**Date:** October 2026<br>
**Status:** Approved Baseline<br>

---

### 1. Introduction

#### 1.1 Purpose
This document specifies the software requirements for the **"Pomegranate Crop Disease Detection and Intelligent Advisory System Using CNN Feature Extraction, XGBoost and Ridge Classifier"**. The primary objective is to deliver an end-to-end, scientifically validated, and farmer-accessible digital diagnostic and management platform for pomegranate (*Punica granatum L.*) cultivation.

#### 1.2 Scope and System Boundaries
The software encompasses:
- Organ-specific diagnosis for pomegranate **leaves** and **fruits** using image inputs.
- Feature extraction utilizing a pretrained Convolutional Neural Network (**MobileNetV2** global pooling layer, 1280-dimensional feature representations).
- Dual machine-learning classification and fair empirical comparison between **XGBoost** (Gradient Boosted Trees) and **Ridge Classifier** (L2-regularized linear classification).
- Uncertainty quantification and out-of-distribution (OOD) rejection mechanism to prevent erroneous predictions on poor-quality or non-pomegranate images.
- Explainable AI (XAI) using feature attribution/Grad-CAM heatmaps to visually ground the diagnostic reasoning.
- Objective disease severity estimation via image segmentation (affected surface percentage).
- Evidence-backed agricultural advisory delivery in both **English** and **Marathi (मराठी)**.
- Historical scan tracking, temporal observation comparison, and automated PDF health report generation.
- Role-based multi-tier system with Spring Boot backend, FastAPI AI engine, and React web dashboard.

**Out of Scope for Initial Release:**
- Automated pesticide spraying robotics or autonomous drone telemetry.
- Direct prescription of restricted/prohibited agricultural chemicals without expert confirmation.
- Real-time video stream continuous frame inference (single/batch high-resolution still images supported).

#### 1.3 Definitions, Acronyms, and Abbreviations
- **CNN:** Convolutional Neural Network.
- **MobileNetV2:** Mobile-optimized convolutional neural network architecture with inverted residual blocks.
- **GAP:** Global Average Pooling.
- **XGBoost:** Extreme Gradient Boosting.
- **Ridge Classifier:** Classifier based on Ridge regression with L2 regularization.
- **Grad-CAM:** Gradient-weighted Class Activation Mapping.
- **OOD:** Out of Distribution.
- **ECE:** Expected Calibration Error.
- **REST:** Representational State Transfer.
- **JWT:** JSON Web Token.
- **SRS:** Software Requirements Specification.
- **HLSD / LLD:** High-Level / Low-Level System Design.
- **ICAR-NRCP:** Indian Council of Agricultural Research - National Research Centre on Pomegranate (Solapur, Maharashtra).

---

### 2. Overall Description

#### 2.1 Product Perspective
The system operates as a distributed 3-tier architecture:
1. **Frontend Presentation Tier:** React.js Single Page Application (SPA), responsive on desktop and mobile web, localized in English and Marathi.
2. **Business & Enterprise Orchestration Tier:** Java Spring Boot 3.x REST API handling authentication (JWT), scan audit trail, report generation, user management, and AI gateway forwarding.
3. **AI Inference & Diagnostic Tier:** Python FastAPI microservice executing preprocessing, MobileNetV2 embedding extraction, XGBoost and Ridge inference, uncertainty evaluation, Grad-CAM visualization, and severity calculation.
4. **Data & Storage Tier:** Relational database (PostgreSQL 18 / MySQL 8) storing transactional and metadata records, accompanied by secure filesystem storage for uploaded imagery and generated artifacts.

#### 2.2 User Characteristics
1. **Farmer / Cultivator (End User):**
   - Technical proficiency: Basic to moderate smartphone/web user.
   - Primary need: Instant, clear, localized diagnosis in simple language (Marathi/English) with clear action steps.
2. **Agricultural Expert / Extension Officer / Agronomist:**
   - Technical proficiency: High agronomic domain knowledge.
   - Primary need: Review uncertain or borderline scans, examine heatmaps and severity metrics, and annotate ground-truth verifications.
3. **System Administrator:**
   - Technical proficiency: Systems engineering.
   - Primary need: Monitor service health, manage model versions, review audit logs, and maintain user access controls.

#### 2.3 Operating Environment
- **Host OS:** Windows 10/11, Ubuntu 22.04 LTS+, or containerized Linux (Docker).
- **Client OS / Browser:** Modern evergreen browsers (Google Chrome 110+, Mozilla Firefox 110+, Safari 16+, Microsoft Edge) on mobile or desktop.
- **Python Runtime:** Python 3.10 - 3.14 with TensorFlow/Keras, scikit-learn, XGBoost.
- **Java Runtime:** OpenJDK / Oracle JDK 17 to 24 with Maven 3.9+.
- **Database:** PostgreSQL 15+ or MySQL 8.0+.

---

### 3. Functional Requirements (FR)

| Req ID | Category | Description | Priority |
| :--- | :--- | :--- | :--- |
| **FR-01** | User Auth | System shall authenticate users via JWT with BCrypt password hashing and role-based authorization (FARMER, EXPERT, ADMIN). | Mandatory |
| **FR-02** | Image Ingestion | System shall accept image uploads (`JPEG`, `PNG`, `WEBP`) up to 10 MB, validating MIME types and image integrity. | Mandatory |
| **FR-03** | Quality & OOD Check | System shall evaluate image blur, brightness, and color variance before inference, rejecting degenerate or non-crop inputs. | Mandatory |
| **FR-04** | Organ Classification | System shall route inference to Leaf or Fruit specialized pipelines based on user selection or organ detection. | Mandatory |
| **FR-05** | CNN Feature Extraction | System shall pass preprocessed images through pretrained MobileNetV2 (ImageNet weights) to extract 1280-d GAP embeddings. | Mandatory |
| **FR-06** | Dual ML Inference | System shall concurrently evaluate the 1280-d feature vector using trained XGBoost and Ridge Classifier models. | Mandatory |
| **FR-07** | Uncertainty Evaluation | System shall quantify confidence, classifier agreement, and probability dispersion; predictions below threshold $\tau$ shall be flagged as `UNCERTAIN`. | Mandatory |
| **FR-08** | Explainability (XAI) | System shall generate visual attribution heatmaps (Grad-CAM or embedding perturbation) showing the regions influencing the diagnosis. | Mandatory |
| **FR-09** | Severity Estimation | System shall compute affected lesion surface percentage against healthy green/fruit surface pixels using color-space segmentation. | Mandatory |
| **FR-10** | Bilingual Advisory | System shall retrieve validated agronomic management guidelines in English and Marathi based on diagnosed disease and severity level. | Mandatory |
| **FR-11** | Scan History Tracking | System shall persist scan records, images, prediction scores, and plot identifiers for longitudinal health monitoring. | Mandatory |
| **FR-12** | Temporal Comparison | System shall allow users to compare two past scans of the same plot/plant side-by-side with date and severity delta. | High |
| **FR-13** | PDF Report Generation | System shall compile a downloadable, branded PDF health bulletin containing diagnostic findings, heatmaps, and advisory. | Mandatory |
| **FR-14** | Expert Review Workflow | Agricultural experts shall have a queue to inspect flagged/uncertain scans, approve or correct diagnoses, and leave notes. | High |
| **FR-15** | Admin Model Metrics | Admin dashboard shall display comparative model evaluation metrics (Accuracy, F1, Latency, Confusion Matrix) and audit logs. | High |

---

### 4. Non-Functional Requirements (NFR)

| Req ID | Attribute | Specification |
| :--- | :--- | :--- |
| **NFR-01** | **Accuracy & Reliability** | Both classifiers must achieve $\ge 90\%$ test accuracy on benchmark pomegranate datasets; zero fabricated predictions. |
| **NFR-02** | **Latency** | End-to-end inference latency (Upload $\rightarrow$ Feature Extraction $\rightarrow$ Dual Classification $\rightarrow$ Advisory) shall be $< 2.5$ seconds on standard CPU. |
| **NFR-03** | **Security** | OWASP Top 10 compliance: zero plain-text passwords, SQL injection protection via Hibernate ORM/parameterized queries, sanitized file uploads. |
| **NFR-04** | **Usability** | Accessible UI following WCAG 2.1 AA guidelines; 1-click language toggle between English and Marathi; mobile-first responsiveness. |
| **NFR-05** | **Reproducibility** | Complete deterministic dataset splitting (Train/Val/Test 70/15/15) with fixed seeds (`seed=42`) and serialized model artifacts. |
| **NFR-06** | **Maintainability** | Clean microservices separation: Spring Boot manages business logic; FastAPI manages AI; communication via strict OpenAPI contracts. |
| **NFR-07** | **Scalability** | Stateless AI inference workers capable of horizontal replication via Uvicorn/Gunicorn workers. |
| **NFR-08** | **Auditability** | All predictions, expert overrides, and administrative actions must be logged in an immutable `audit_logs` table. |

---

### 5. Project Risks and Mitigation Matrix

| Risk ID | Description | Impact | Probability | Mitigation Strategy |
| :--- | :--- | :--- | :--- | :--- |
| **R-01** | Limited public pomegranate dataset size causing overfitting. | High | Medium | Use MobileNetV2 pretrained feature representations (GAP transfer learning) + rigorous data augmentation (rotation, color jitter) on train split only. |
| **R-02** | Misdiagnosis of bacterial blight leading to improper orchard management. | High | Low | Uncertainty rejection layer flags borderline cases ($\text{confidence} < 0.75$ or classifier disagreement) for human expert review. |
| **R-03** | Raw Ridge Classifier scores not being calibrated probabilities. | Medium | High | Apply Platt scaling / Sigmoid calibration on Ridge decision function outputs to obtain valid probabilistic estimates. |
| **R-04** | Disparity between leaf and fruit symptoms causing model confusion. | High | Medium | Enforce strict organ separation into separate specialized classifier heads (Leaf Model vs. Fruit Model). |
| **R-05** | Farmer reluctance due to language or technical complexity. | Medium | Medium | Provide intuitive Marathi localization, audio visual cues, and plain-language agronomic guidelines vetted by ICAR-NRCP publications. |

# System Architecture Specification
## Pomegranate Crop Disease Detection and Intelligent Advisory System

### 1. High-Level Architectural Pattern
The application follows a decoupled, resilient **3-Tier Microservices-Oriented Architecture** designed for high modularity, independent scalability of AI workloads, and enterprise security compliance.

```mermaid
graph TB
    subgraph Client_Layer ["Client Tier (Presentation)"]
        FARMER["Farmer Web & Mobile Client<br/>(React 18 + Vite + Tailwind/Vanilla CSS)"]
        EXPERT["Expert Reviewer Portal<br/>(Bilingual: English / Marathi)"]
        ADMIN["System Admin Console"]
    end

    subgraph Gateway_Auth_Layer ["Enterprise Application Tier (Spring Boot 3.4+)"]
        API_GW["REST API Gateway & Security Filter<br/>(Spring Security + JWT)"]
        USER_SVC["User & Auth Service<br/>(BCrypt, Roles: FARMER, EXPERT, ADMIN)"]
        SCAN_SVC["Scan Management Service<br/>(Image Ingestion & Storage Controller)"]
        AI_CLIENT["AI Microservice Client<br/>(Spring WebClient / RestTemplate with Circuit Breaker)"]
        ADVISORY_SVC["Advisory Management Service"]
        REPORT_SVC["PDF Health Bulletin Generator<br/>(OpenPDF / iText)"]
        AUDIT_SVC["Audit & Compliance Service"]
    end

    subgraph AI_Engine_Layer ["AI Inference & Intelligence Tier (FastAPI Python 3.14)"]
        AI_API["FastAPI Inference Router<br/>(/api/v1/predict, /api/v1/explain, /api/v1/severity)"]
        PREPROC["Input Image Validation & Quality Guard<br/>(Corrupt check, Laplacian Blur, 224x224 Norm)"]
        FEAT_EXT["Pretrained MobileNetV2 Extractor<br/>(ImageNet weights, 1280-d GAP embeddings)"]
        CLF_XGB["Model A: XGBoost Classifier<br/>(Calibrated Multiclass Softmax)"]
        CLF_RDG["Model B: Ridge Classifier<br/>(L2-regularized + Platt Calibrated Probabilities)"]
        UNCERTAIN["Uncertainty & Disagreement Engine<br/>(Entropy, Agreement check, OOD rejection)"]
        XAI_CAM["Explainability Module<br/>(Grad-CAM / Feature Activation Saliency)"]
        SEVERITY["Disease Severity Estimator<br/>(HSV/Otsu Lesion Area Ratio Segmentation)"]
        KNOWLEDGE["Bilingual Knowledge Base<br/>(ICAR-NRCP Curated Recommendations)"]
    end

    subgraph Persistence_Layer ["Data & Storage Tier"]
        DB[(Relational DB: PostgreSQL 18 / MySQL 8<br/>Tables: users, scans, predictions, advisories, reviews, audit_logs)]
        FS[("Secure File Storage<br/>(Original Scans, Preprocessed Media, Grad-CAM Heatmaps, PDF Reports)")]
    end

    %% Inter-service connections
    FARMER -->|HTTPS / JSON / Multipart| API_GW
    EXPERT -->|HTTPS / JSON| API_GW
    ADMIN -->|HTTPS / JSON| API_GW

    API_GW --> USER_SVC
    API_GW --> SCAN_SVC
    API_GW --> ADVISORY_SVC
    API_GW --> REPORT_SVC
    API_GW --> AUDIT_SVC

    SCAN_SVC -->|Stores Images| FS
    SCAN_SVC -->|Internal HTTP POST Multipart| AI_CLIENT
    AI_CLIENT -->|HTTP REST API :8000| AI_API

    AI_API --> PREPROC
    PREPROC --> FEAT_EXT
    FEAT_EXT --> CLF_XGB
    FEAT_EXT --> CLF_RDG
    CLF_XGB & CLF_RDG --> UNCERTAIN
    UNCERTAIN --> XAI_CAM
    UNCERTAIN --> SEVERITY
    SEVERITY --> KNOWLEDGE

    USER_SVC & SCAN_SVC & ADVISORY_SVC & AUDIT_SVC -->|JDBC / Hibernate JPA| DB
    REPORT_SVC -->|Reads Scan & Prediction| DB
    REPORT_SVC -->|Saves PDF Bulletin| FS
```

---

### 2. Component Responsibilities

#### 2.1 Presentation Tier (Frontend)
- **Framework:** React 18+ with Vite tooling.
- **Styling:** Responsive modern CSS (glassmorphic cards, accessible green/earth-tone palette, high contrast for outdoor sunlight readability).
- **Internationalization (i18n):** Native support for **English** and **Marathi (मराठी)** with instant toggle.
- **Client Features:**
  - Drag-and-drop or camera image capture.
  - Interactive prediction view displaying both XGBoost and Ridge outcomes, agreement status, confidence bar, and warning banners.
  - Heatmap visualizer toggling between raw image and Grad-CAM overlay.
  - Longitudinal timeline viewer for farm plots.
  - One-click PDF download of crop health bulletins.

#### 2.2 Enterprise Application Tier (Java Spring Boot)
- **Framework:** Spring Boot 3.4+ (Java 24 LTS runtime).
- **Security:** Stateless authentication using JWT (JSON Web Tokens) with standard SHA-256 signatures, BCrypt password hashing ($12$ rounds), and strict RBAC.
- **File Management:** Validates MIME headers, assigns UUIDs, securely saves to isolated storage directories, and strips EXIF GPS metadata if privacy mode is enabled.
- **AI Gateway Integration:** Dispatches requests to the Python AI microservice with timeout controls (5s connect timeout, 30s read timeout) and graceful fallback handling if the AI service is restarting or unavailable.
- **PDF Generation Engine:** Renders comprehensive diagnostic certificates using OpenPDF, including visual heatmaps, severity badges, and ICAR-NRCP advisory recommendations.

#### 2.3 AI Inference & Intelligence Tier (Python FastAPI)
- **Framework:** FastAPI with Uvicorn ASGI server.
- **Pretrained Backbone:** MobileNetV2 initialized with ImageNet weights, truncated at the Global Average Pooling layer yielding a fixed $1 \times 1280$ dimensional dense representation vector.
- **Primary Classifiers:**
  - **XGBoost:** Multiclass tree ensemble with soft-probability outputs.
  - **Ridge Classifier:** Fast L2-regularized linear decision boundary fitted on normalized embeddings, calibrated using Platt Sigmoid scaling.
- **Uncertainty & Safety Guard:** Evaluates prediction variance, class probability entropy, and classifier agreement. Flags anomalies as `UNCERTAIN` or `OUT_OF_DISTRIBUTION`.
- **Explainability (XAI):** Generates convolutional layer gradient activation maps (Grad-CAM) mapped onto the input resolution to verify that decision logic focuses on lesions rather than background soil, fingers, or leaves.
- **Severity Estimation:** HSV color-space and adaptive thresholding segmenting the diseased lesion area against the pomegranate tissue boundary to compute the empirical percentage of damaged crop surface.

#### 2.4 Data & Storage Tier
- **Database:** PostgreSQL 18 (with connection pooling via HikariCP).
- **Storage:** Local isolated filesystem structure (`storage/uploads/`, `storage/heatmaps/`, `storage/reports/`) with sanitized filenames and permission boundaries.

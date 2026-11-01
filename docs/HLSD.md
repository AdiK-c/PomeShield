# High-Level System Design (HLSD)
## Pomegranate Crop Disease Detection and Intelligent Advisory System

### 1. Data Flow Diagrams (DFD)

#### 1.1 DFD Level 0 (Context Level)
The Context Diagram establishes the operational boundary between external entities and the Pomegranate Health System.

```mermaid
graph LR
    Farmer([Farmer / Cultivator]) -->|1. Uploads Crop Image & Plot ID| System[(Pomegranate Diagnostic & Advisory Platform)]
    System -->|2. Returns Dual ML Prediction, Heatmap, Severity & Advisory| Farmer

    Expert([Agricultural Expert / Agronomist]) -->|3. Reviews Flagged Scans & Overrides Diagnosis| System
    System -->|4. Feeds Validated Cases for Dataset Curation| Expert

    Admin([System Administrator]) -->|5. Manages Users, Audits Logs & Inspects Model Metrics| System
    System -->|6. Yields Performance Dashboards & Health Alerts| Admin
```

#### 1.2 DFD Level 1 (Process Decomposition)

```mermaid
graph TD
    User([User: Farmer/Expert]) -->|Submit Credentials| P1[1.0 Authentication & Session Management]
    P1 -->|Issue JWT Token| User

    User -->|Submit Crop Photo + Organ Selection| P2[2.0 Ingestion & Sanitization]
    P2 -->|Save Raw File| Store1[(File Storage /uploads)]
    P2 -->|Record Scan Metadata| DB[(PostgreSQL Database)]

    P2 -->|Forward Image Buffer| P3[3.0 AI Inference Pipeline]

    subgraph AI_Subprocesses ["3.0 AI Microservice Pipeline"]
        P3A[3.1 Blur/Lighting Quality Gate]
        P3B[3.2 MobileNetV2 GAP 1280-d Feature Extraction]
        P3C[3.3 XGBoost & Ridge Inference]
        P3D[3.4 Uncertainty & Disagreement Guard]
        P3E[3.5 Grad-CAM Heatmap Generation]
        P3F[3.6 Lesion-Ratio Severity Segmentation]

        P3A --> P3B --> P3C --> P3D --> P3E --> P3F
    end

    P3 --> Store2[(File Storage /heatmaps)]
    P3 --> P4[4.0 Advisory Retrieval & Synthesis]
    DB -->|Query Disease Knowledge Base| P4

    P4 -->|Consolidated Diagnostic Result| P5[5.0 Response Dispatcher & Persistence]
    P5 -->|Update Scan & Prediction Records| DB
    P5 -->|Render Diagnostic Dashboard| User

    User -->|Request Health Report| P6[6.0 PDF Bulletin Generator]
    DB -->|Read Scan & Advisory Details| P6
    Store1 & Store2 -->|Fetch Visuals| P6
    P6 -->|Stream PDF File| User
```

---

### 2. Sequence Diagrams

#### 2.1 End-to-End Image Prediction and Advisory Workflow

```mermaid
sequenceDiagram
    autonumber
    actor Farmer as Farmer / User
    participant Frontend as React Web App
    participant SpringBoot as Spring Boot API (Port 8080)
    participant FileStorage as Local Disk Storage
    participant DB as PostgreSQL Database
    participant FastAPI as Python AI Service (Port 8000)

    Farmer->>Frontend: Selects Image, Organ (Leaf/Fruit), Plot "Plot-B"
    Frontend->>SpringBoot: POST /api/v1/scans/analyze (Multipart FormData + JWT)

    SpringBoot->>SpringBoot: Validate JWT & User Authority
    SpringBoot->>SpringBoot: Validate File Header (JPEG/PNG, size <= 10MB)
    SpringBoot->>FileStorage: Persist image to /storage/uploads/{uuid}.jpg
    SpringBoot->>DB: INSERT INTO scans (user_id, image_path, organ, plot_id, status='PROCESSING')

    SpringBoot->>FastAPI: POST /api/v1/ai/predict (file_bytes, organ)

    FastAPI->>FastAPI: Image Quality Gate (Laplacian blur variance > 100)
    FastAPI->>FastAPI: Resize to 224x224 & Normalize [-1, 1]
    FastAPI->>FastAPI: MobileNetV2 Forward Pass -> Extract 1280-d Feature Vector
    FastAPI->>FastAPI: XGBoost Predict -> Class & Softmax Probabilities
    FastAPI->>FastAPI: Ridge Classifier Predict -> Class & Platt-Calibrated Probabilities
    FastAPI->>FastAPI: Evaluate Agreement & Threshold (Tau = 0.75)
    FastAPI->>FastAPI: Compute Grad-CAM Convolutional Heatmap
    FastAPI->>FastAPI: Compute Lesion Severity Area % (Color-space segmentation)
    FastAPI->>FastAPI: Lookup ICAR-NRCP Advisory (English & Marathi)
    FastAPI-->>SpringBoot: Return 200 OK JSON (predictions, heatmap_b64, severity, advisory, uncertainty_flag)

    SpringBoot->>FileStorage: Save Heatmap image to /storage/heatmaps/{uuid}_cam.jpg
    SpringBoot->>DB: INSERT INTO predictions (scan_id, xgb_class, xgb_conf, ridge_class, ridge_conf, agreed, is_uncertain)
    SpringBoot->>DB: INSERT INTO severity_results (scan_id, affected_percentage, severity_grade)
    SpringBoot->>DB: UPDATE scans SET status='COMPLETED'

    SpringBoot-->>Frontend: 200 OK JSON (ScanDTO with diagnosis, advisory, visual URLs)
    Frontend-->>Farmer: Render Farmer Dashboard (Disease Card, Severity Meter, Heatmap Toggle, Marathi/English Advisory)
```

#### 2.2 Scan Comparison and PDF Report Generation Workflow

```mermaid
sequenceDiagram
    autonumber
    actor Farmer as Farmer / Agronomist
    participant Frontend as React Web App
    participant SpringBoot as Spring Boot API
    participant DB as PostgreSQL Database
    participant Storage as File Storage
    participant PDFEngine as OpenPDF Engine

    Farmer->>Frontend: Selects "Compare Scans" (Scan #101 vs Scan #108)
    Frontend->>SpringBoot: GET /api/v1/scans/compare?scanA=101&scanB=108
    SpringBoot->>DB: SELECT * FROM scans JOIN predictions JOIN severity_results WHERE id IN (101, 108)
    SpringBoot-->>Frontend: Return Comparative Observation JSON (dates, delta_severity, disease_status)
    Frontend-->>Farmer: Render Side-by-Side Visual Comparison & Progression Timeline

    Farmer->>Frontend: Clicks "Download Health Bulletin (PDF)"
    Frontend->>SpringBoot: GET /api/v1/reports/scan/108/pdf?lang=mr
    SpringBoot->>DB: Fetch Scan, Prediction, Severity, and Marathi Advisory
    SpringBoot->>Storage: Load Original Image & Grad-CAM Heatmap
    SpringBoot->>PDFEngine: Assemble Layout (Branded Header, Crop Details, Images, Advisory Table)
    PDFEngine-->>SpringBoot: Return Raw PDF ByteStream
    SpringBoot-->>Frontend: 200 OK (Content-Type: application/pdf)
    Frontend-->>Farmer: Triggers Browser PDF Download ("Pomegranate_Health_Report_108.pdf")
```

---

### 3. Error Handling and Fault Tolerance Strategy

| Failure Scenario | Detection Mechanism | Remediation / Fallback Response |
| :--- | :--- | :--- |
| **Corrupt / Non-crop Image Upload** | Preprocessing Laplacian variance & color histogram check in AI service. | AI service returns HTTP 422 with `UNREADABLE_IMAGE`. User receives friendly advisory asking for a clear, well-lit close-up photo. |
| **AI Service Down / Unreachable** | Spring Boot WebClient timeout / connection refused handler. | Spring Boot logs error, returns HTTP 503 with status message: `AI Service temporarily unavailable. Scan saved; will process asynchronously.` |
| **Model Disagreement (XGBoost $\ne$ Ridge)** | Uncertainty module compares `xgb_class` vs `ridge_class`. | Flag set `is_uncertain=true`, confidence marked `BORDERLINE`, scan routed to Agricultural Expert queue, user advised to seek physical inspection. |
| **Database Connectivity Interruption** | HikariCP pool connection failure. | Spring Boot global `@ControllerAdvice` returns 500 with user-safe message, logs transaction rollback without leaking stack trace. |

# Spring Boot Enterprise Backend Specification
## Pomegranate Crop Disease Detection and Intelligent Advisory System (Phase 7)

---

### 1. Architectural Overview

The Spring Boot enterprise backend (`backend/`) acts as the secure, authenticated operational core and API gateway for the Pomegranate Crop Disease Diagnostic Platform.

```mermaid
graph TD
    Client[Web Frontend / Mobile App] -->|HTTPS REST JSON & Multipart| SB[Spring Boot 3.3.5 Backend :8080]
    SB -->|Flyway Migrations & JPA| DB[(PostgreSQL 15+ :5432)]
    SB -->|Encrypted Bearer JWT| Security[Spring Security 6 Stateless Filter]
    SB -->|Reactive WebClient / HTTP| AI[FastAPI Python AI Microservice :8000]
    AI -->|MobileNetV2 + XGBoost + Ridge| Models[Model Artifacts]
    AI -->|Bilingual ICAR-NRCP Catalog| Advisory[Advisory Engine]
```

### 2. Separation of Responsibilities

| Responsibility Layer | System Component | Primary Functions |
| :--- | :--- | :--- |
| **Presentation / Client** | Web Frontend / Farmer App | User interface, camera capture, bilingual display (`en`, `mr`), advisory presentation. |
| **Enterprise Backend** | Spring Boot 3.3.5 | Authentication, JWT token lifecycle, role-based authorization, scan record persistence, scan history ownership, agronomist review workflow, audit logging, request rate/size limiting. |
| **AI Inference Microservice** | Python FastAPI | Computer vision decoding, MobileNetV2 GAP 1280-d feature extraction, XGBoost probabilities, Ridge decision margins, uncertainty policy gating, Grad-CAM XAI. |
| **Relational Persistence** | PostgreSQL 15+ / H2 Test | Persistent storage of user accounts, scan submissions, dual-classifier prediction results, severity grades, expert review audit trail, and ICAR-NRCP advisory knowledge. |

---

### 3. Package Structure

```text
backend/src/main/java/com/pomegranate/backend/
├── PomegranateBackendApplication.java    # Application entrypoint
├── client/
│   └── ai/
│       ├── AiServiceClient.java          # Typed HTTP client interface
│       ├── DefaultAiServiceClient.java   # WebClient implementation
│       └── dto/                          # Typed FastAPI response models
├── config/
│   ├── AppConfig.java
│   └── WebConfig.java
├── controller/
│   ├── AuthController.java               # /api/v1/auth (register, login, me)
│   ├── HealthController.java             # /api/v1/health, /api/v1/capabilities
│   ├── ScanController.java               # /api/v1/scans (upload, history, details, delete)
│   ├── AdvisoryController.java           # /api/v1/advisory (bilingual catalog)
│   └── ReviewController.java             # /api/v1/reviews (expert triage & corrections)
├── dto/
│   ├── request/                          # Validated request payloads
│   └── response/                         # Client-facing response structures
├── entity/
│   ├── User.java, Role.java              # Farmer, Expert, Admin entities
│   ├── Scan.java, ScanStatus.java        # Image scan submissions
│   ├── Prediction.java                   # Model inference snapshots
│   ├── SeverityResult.java               # Surface necrosis measurement
│   ├── Advisory.java                     # Grounded ICAR-NRCP advice
│   ├── ExpertReview.java                 # Human-in-the-loop validation
│   └── AuditLog.java                     # Regulatory audit trail
├── exception/
│   ├── GlobalExceptionHandler.java       # Centralized sanitization
│   └── AiServiceException.java           # Controlled fallback when AI is down
├── repository/                           # Spring Data JPA repositories
├── security/
│   ├── JwtTokenProvider.java             # JJWT 0.12.6 signature & validation
│   ├── JwtAuthenticationFilter.java      # Stateless Bearer token filter
│   ├── CustomUserDetailsService.java     # User principal loader
│   └── SecurityConfig.java               # CORS, CSRF, URL authorization
└── service/
    ├── AuthService.java                  # BCrypt hashing & authentication
    ├── ScanService.java                  # Scan orchestration & ownership checks
    ├── AdvisoryService.java              # Bilingual guidance provider
    ├── ReviewService.java                # Agronomist verification workflow
    └── FileStorageService.java           # Safe local disk file storage
```

---

### 4. Database Schema & Flyway Migrations

Database tables are automatically managed via Flyway versioned migrations located in `backend/src/main/resources/db/migration/`:
- **`V1__init_schema.sql`**: Table creation for `users`, `scans`, `predictions`, `severity_results`, `advisories`, `expert_reviews`, `model_evaluations`, and `audit_logs` with indexes, foreign keys, and cascading delete constraints.
- **`V2__seed_data.sql`**: Seed data including initial test users (hashed with BCrypt 12 rounds for password `Pomegranate@2026`) and bilingual advisories for all 5 disease classes grounded in official ICAR-NRCP Solapur bulletins.

---

### 5. API Endpoint Specifications

#### 5.1 Health & Capabilities Probe
- `GET /api/v1/health`: Checks Spring Boot backend liveness and probes AI microservice `/health`.
- `GET /api/v1/capabilities`: Discloses supported image types, maximum upload size (10 MB), model metadata, and small-data limitations.

#### 5.2 Authentication
- `POST /api/v1/auth/register`: Validates user inputs, hashes passwords using BCrypt, generates JWT Bearer token.
- `POST /api/v1/auth/login`: Authenticates username/email + password, issues 24-hour signed JWT token.
- `GET /api/v1/auth/me`: Returns current authenticated user profile.

#### 5.3 Scan Operations
- `POST /api/v1/scans`: Multipart image upload. Forwards image to FastAPI `/api/v1/predict`, saves image safely, persists scan, prediction, and severity records.
- `GET /api/v1/scans`: Returns authenticated farmer's past scans with pagination. Enforces strict user ownership isolation.
- `GET /api/v1/scans/{scanId}`: Returns detailed scan record. Rejects unauthorized access by other farmers.
- `DELETE /api/v1/scans/{scanId}`: Soft/hard delete enforcing ownership.

#### 5.4 Agricultural Advisory
- `GET /api/v1/advisory`: Returns catalog classes, languages (`en`, `mr`), and trusted source.
- `GET /api/v1/advisory/{diseaseClass}?lang=en|mr`: Returns verified agronomic symptoms, preventive measures, cultural management, and expert consultation guidelines.

#### 5.5 Agronomist Review Workflow
- `GET /api/v1/reviews`: Lists review cases. Restricted to `ROLE_EXPERT` and `ROLE_ADMIN`.
- `GET /api/v1/reviews/{reviewId}`: Detailed review case view.
- `PATCH /api/v1/reviews/{reviewId}`: Allows expert to update review status (`APPROVED`, `CORRECTED`, `REJECTED`), record verified disease class, and submit field notes.

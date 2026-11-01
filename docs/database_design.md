# Database Design Specification
## Pomegranate Crop Disease Detection and Intelligent Advisory System

### 1. Entity-Relationship (ER) Diagram

```mermaid
erDiagram
    USERS ||--o{ SCANS : creates
    USERS ||--o{ EXPERT_REVIEWS : reviews
    USERS ||--o{ AUDIT_LOGS : triggers

    SCANS ||--|| PREDICTIONS : produces
    SCANS ||--o| SEVERITY_RESULTS : measures
    SCANS ||--o{ EXPERT_REVIEWS : receives

    ADVISORIES ||--o{ PREDICTIONS : references
    MODEL_EVALUATIONS ||--o{ PREDICTIONS : benchmarks

    USERS {
        BIGSERIAL id PK
        VARCHAR username UK
        VARCHAR email UK
        VARCHAR password_hash
        VARCHAR full_name
        VARCHAR phone_number
        VARCHAR preferred_language
        VARCHAR role
        BOOLEAN is_active
        TIMESTAMP created_at
        TIMESTAMP updated_at
    }

    SCANS {
        BIGSERIAL id PK
        BIGINT user_id FK
        VARCHAR image_path
        VARCHAR organ_type
        VARCHAR plot_identifier
        VARCHAR status
        DOUBLE_PRECISION latitude
        DOUBLE_PRECISION longitude
        TIMESTAMP scanned_at
    }

    PREDICTIONS {
        BIGSERIAL id PK
        BIGINT scan_id FK, UK
        VARCHAR xgb_predicted_class
        DOUBLE_PRECISION xgb_confidence
        VARCHAR ridge_predicted_class
        DOUBLE_PRECISION ridge_confidence
        VARCHAR final_diagnosis
        BOOLEAN classifiers_agreed
        BOOLEAN is_uncertain
        VARCHAR uncertainty_reason
        VARCHAR heatmap_path
        TIMESTAMP evaluated_at
    }

    SEVERITY_RESULTS {
        BIGSERIAL id PK
        BIGINT scan_id FK, UK
        DOUBLE_PRECISION affected_percentage
        VARCHAR severity_grade
        TEXT notes
        TIMESTAMP calculated_at
    }

    ADVISORIES {
        BIGSERIAL id PK
        VARCHAR disease_key
        VARCHAR organ_type
        VARCHAR language_code
        VARCHAR disease_common_name
        VARCHAR causal_organism
        TEXT symptoms
        TEXT preventive_measures
        TEXT cultural_practices
        TEXT management_guidance
        VARCHAR trusted_source
        VARCHAR source_url
        DATE last_reviewed_date
    }

    EXPERT_REVIEWS {
        BIGSERIAL id PK
        BIGINT scan_id FK
        BIGINT expert_user_id FK
        VARCHAR verified_disease_class
        VARCHAR review_status
        TEXT expert_comments
        TIMESTAMP reviewed_at
    }

    MODEL_EVALUATIONS {
        BIGSERIAL id PK
        VARCHAR model_name
        VARCHAR backbone_network
        VARCHAR dataset_split
        DOUBLE_PRECISION test_accuracy
        DOUBLE_PRECISION macro_precision
        DOUBLE_PRECISION macro_recall
        DOUBLE_PRECISION macro_f1
        DOUBLE_PRECISION inference_latency_ms
        BIGINT model_size_bytes
        JSONB per_class_metrics
        JSONB confusion_matrix
        TIMESTAMP evaluated_at
    }

    AUDIT_LOGS {
        BIGSERIAL id PK
        BIGINT user_id FK
        VARCHAR action_type
        VARCHAR resource_type
        BIGINT resource_id
        VARCHAR ip_address
        TEXT details
        TIMESTAMP created_at
    }
```

---

### 2. Table Specifications and DDL Constraints

1. **`users` Table:**
   - Stores credential hashes (BCrypt 12 rounds), contact info, preferred language (`en` or `mr`), and role (`ROLE_FARMER`, `ROLE_EXPERT`, `ROLE_ADMIN`).
2. **`scans` Table:**
   - Tracks image submissions. Includes optional GPS latitude/longitude (with explicit user opt-in for privacy), plot identifier (e.g., "North Orchard Row 4"), and execution state (`PENDING`, `PROCESSING`, `COMPLETED`, `FAILED`).
3. **`predictions` Table:**
   - Stores the independent inference results of both XGBoost and Ridge Classifier, calibrated confidence scores, agreement flag, uncertainty status, and Grad-CAM image references.
4. **`severity_results` Table:**
   - Records the surface necrosis percentage computed by the computer vision module and maps it into standard grades (`HEALTHY`, `MILD`, `MODERATE`, `SEVERE`).
5. **`advisories` Table:**
   - Curated agronomic knowledge repository indexed by `disease_key` and `language_code` (`en`, `mr`), containing verified ICAR-NRCP guidance.
6. **`expert_reviews` Table:**
   - Supports human-in-the-loop validation, enabling agronomists to audit uncertain predictions, submit ground truth corrections, and refine training datasets.
7. **`model_evaluations` Table:**
   - Preserves benchmark evaluation metrics and confusion matrices across model runs, preventing data fabrication and facilitating academic comparison.
8. **`audit_logs` Table:**
   - Immutable security log of all sensitive user and system operations.

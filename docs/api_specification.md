# FastAPI AI Microservice API Specification
## Pomegranate Crop Disease Detection and Intelligent Advisory System (Phase 6)

---

### 1. Service Overview

The Pomegranate AI Microservice provides high-throughput, low-latency computer vision diagnostics, explainability heatmaps, decision policy gating, and bilingual ICAR-NRCP agricultural advisory.

- **Base URL:** `http://localhost:8000`
- **Interactive Swagger Documentation:** `http://localhost:8000/docs`
- **Interactive ReDoc Documentation:** `http://localhost:8000/redoc`
- **Current Version:** `v1.0.0`
- **Protocol:** HTTP/1.1 REST with JSON & Multipart Form Data

---

### 2. Endpoint Index

| Method | Endpoint Path | Summary | Key Security / Query Controls |
| :--- | :--- | :--- | :--- |
| `GET` | `/health` | Service liveness & model readiness probe | Returns 503 if models fail to load |
| `GET` | `/api/v1/info` | API capabilities, model metadata & limitations | Public metadata |
| `POST` | `/api/v1/predict` | Dual-model prediction with uncertainty gating | Multipart file upload (max 10 MB) |
| `POST` | `/api/v1/explain` | Grad-CAM visual heatmap & feature contributions | Multipart file upload (max 10 MB) |
| `GET` | `/api/v1/advisory/{disease}` | Bilingual ICAR-NRCP advisory by disease | Query param: `lang=en` or `lang=mr` |
| `GET` | `/api/v1/advisory` | Catalog list of supported disease classes | Returns supported languages |
| `GET` | `/api/v1/reviews` | Read-only queue of cases flagged for human review | Query param: `limit=50` |

---

### 3. Detailed Endpoint Contracts

#### 3.1 `GET /health`
**Description:** Health check distinguishing liveness from AI model readiness.

**Response `200 OK`:**
```json
{
  "status": "HEALTHY",
  "model_loading_status": "LOADED",
  "model_versions": {
    "xgboost": "3.4.1",
    "scikit_learn": "1.9.0",
    "tensorflow": "2.22.0-rc0",
    "mobilenet_backbone": "MobileNetV2 (ImageNet weights, 1280-d GAP)"
  },
  "supported_input_types": ["image/jpeg", "image/png", "image/webp"],
  "supported_disease_classes": [
    "alternaria",
    "anthracnose",
    "bacterial_blight",
    "cercospora",
    "healthy"
  ],
  "advisory_content_available": true,
  "database_connected": false,
  "timestamp": "2026-10-27T18:53:09Z"
}
```

---

#### 3.2 `GET /api/v1/info`
**Description:** Comprehensive service parameters, input limits, and explicit small-data caveats.

**Response `200 OK`:**
```json
{
  "service_name": "Pomegranate Crop Disease Diagnostic & Advisory AI Microservice",
  "version": "1.0.0",
  "supported_classes": [
    {"index": 0, "name": "alternaria"},
    {"index": 1, "name": "anthracnose"},
    {"index": 2, "name": "bacterial_blight"},
    {"index": 3, "name": "cercospora"},
    {"index": 4, "name": "healthy"}
  ],
  "accepted_image_types": ["image/jpeg", "image/png", "image/webp"],
  "max_upload_size_mb": 10,
  "model_metadata": {
    "backbone": "MobileNetV2",
    "feature_dimension": 1280,
    "input_resolution": [224, 224, 3],
    "model_a": "XGBoost Classifier (multi:softprob, max_depth=2, n_estimators=30)",
    "model_b": "Ridge Classifier Pipeline (StandardScaler + RidgeClassifier, alpha=10.0)"
  },
  "available_explanation_methods": [
    "gradcam_mobilenetv2_out_relu",
    "ridge_linear_attributions",
    "xgboost_feature_importance"
  ],
  "explicit_limitations": [
    "Evaluated on small-scale real-farm dataset (20 ground-truth images across 5 classes).",
    "All uncertainty thresholds are provisional.",
    "Ridge decision scores are linear margins, not calibrated probabilities.",
    "Disease severity estimation is unavailable until verified pixel masks are curated."
  ]
}
```

---

#### 3.3 `POST /api/v1/predict`
**Request:**
- Content-Type: `multipart/form-data`
- Body:
  - `file`: Image binary buffer (JPEG, PNG, or WebP). Max 10 MB.
- Query Parameter:
  - `lang`: `en` (default) or `mr` (Marathi).

**Response `200 OK`:**
```json
{
  "request_id": "c1f72a6b-871d-4589-9a27-6f8902dbe76e",
  "status": "SUCCESS",
  "predictions": {
    "xgboost": {
      "class_name": "cercospora",
      "probabilities": {
        "alternaria": 0.052,
        "anthracnose": 0.071,
        "bacterial_blight": 0.043,
        "cercospora": 0.789,
        "healthy": 0.045
      },
      "max_probability": 0.789,
      "entropy_bits": 1.152
    },
    "ridge": {
      "class_name": "cercospora",
      "decision_scores": {
        "alternaria": 0.12,
        "anthracnose": 0.31,
        "bacterial_blight": -0.22,
        "cercospora": 1.15,
        "healthy": -0.45
      },
      "margin_gap": 0.84,
      "heuristic_scores": {
        "alternaria": 0.161,
        "anthracnose": 0.177,
        "bacterial_blight": 0.136,
        "cercospora": 0.276,
        "healthy": 0.121
      },
      "note": "Linear margin scores; heuristic scores are uncalibrated softmax (T=2.0)"
    }
  },
  "decision": {
    "models_agreed": true,
    "decision_status": "PREDICTION_ACCEPTED",
    "final_class": "cercospora",
    "review_required": false,
    "rejection_reasons": []
  },
  "severity": {
    "status": "SEVERITY_UNAVAILABLE",
    "affected_area_percentage": null,
    "severity_grade": null,
    "reason": "Disease 'cercospora' detected, but current dataset lacks verified pixel-level lesion annotations or clinical severity percentages."
  },
  "explainability": {
    "status": "AVAILABLE",
    "target_class": "cercospora",
    "heatmap_shape": [224, 224],
    "top_contributing_features": [
      {"feature_index": 482, "contribution": 0.142, "weight": 0.089, "normalized_activation": 1.595}
    ]
  },
  "advisory": {
    "status": "AVAILABLE",
    "disease_id": "cercospora",
    "common_name": "Cercospora Leaf & Fruit Spot",
    "symptoms": "Circular to sub-circular brown necrotic spots with grayish-white centers...",
    "source_organization": "ICAR - National Research Centre on Pomegranate, Solapur"
  },
  "warnings": [
    "CRITICAL CAVEAT: Metrics reflect preliminary exploratory models on a small dataset (20 images).",
    "SAFETY MANDATE: Model predictions provide computer vision assistance and do NOT constitute an automatic chemical or pesticide prescription. Always consult an authorized ICAR-NRCP or state agricultural officer before applying chemical treatments."
  ],
  "latency_ms": 68.45
}
```

---

#### 3.4 `POST /api/v1/explain`
**Request:**
- Content-Type: `multipart/form-data`
- Body: `file` (image binary)
- Query Parameter: `target_class` (optional string)

**Response `200 OK`:**
```json
{
  "request_id": "84d7a8e2-075b-410a-bce2-901d8e123456",
  "explanation_method": "Grad-CAM (MobileNetV2 out_relu + Ridge Linear Head)",
  "explanation_status": "SUCCESS",
  "target_class": "cercospora",
  "image_dimensions": [224, 224],
  "gradcam_heatmap_shape": [224, 224],
  "gradcam_heatmap_base64": "iVBORw0KGgoAAAANSUhEUgAAAOAAAADgCAYAAAA...",
  "diagnostics": {
    "min_activation": 0.0,
    "max_activation": 2.845,
    "mean_intensity": 0.312,
    "std_intensity": 0.245
  },
  "important_limitations": [
    "Grad-CAM computes spatial saliency from MobileNetV2 'out_relu' (7x7 resolution).",
    "Highlights macroscopic regions of neural network focus, NOT individual microscopic pathogens.",
    "Linear feature attributions identify statistical model reliance, NOT causal disease symptoms."
  ]
}
```

---

#### 3.5 `GET /api/v1/advisory/{disease_class}`
**Request:**
- Path Parameter: `disease_class` (e.g., `bacterial_blight`, `cercospora`, `anthracnose`, `alternaria`, `healthy`)
- Query Parameter: `lang=en` or `lang=mr`

**Response `200 OK` (Marathi Example):**
```json
{
  "disease_id": "bacterial_blight",
  "language": "mr",
  "common_name": "बॅक्टेरियल ब्लाइट / तेल्या रोग",
  "causal_organism": "Xanthomonas axonopodis pv. punicae",
  "symptoms": "पानांवर लहान, पाणावलेले, गडद तपकिरी ते काळे तेलकट ठिपके दिसतात...",
  "conditions_favoring": "सततचा पाऊस, हवेतील जास्त आर्द्रता (>८०%), २८° ते ३५° से. दरम्यान तापमान...",
  "preventive_measures": "प्रमाणित आणि रोगमुक्त उती-संवर्धित कलमांची लागवड करा...",
  "cultural_practices": "बागेतील रोगट फांद्या, पाने व फळे गोळा करून बागेबाहेर नेऊन जाळून नष्ट करा...",
  "monitoring_guidance": "पालवी फुटण्याच्या आणि फळ वाढीच्या अवस्थेत आठवड्यातून एकदा झाडांची पाहणी करा.",
  "when_to_consult_expert": "फळांवर भेगा पडू लागल्यास किंवा बागेत ५% पेक्षा जास्त झाडांवर कॅन्कर दिसल्यास त्वरित संपर्क साधा.",
  "source": {
    "title": "Integrated Management of Bacterial Blight of Pomegranate",
    "organization": "ICAR - National Research Centre on Pomegranate, Solapur",
    "url": "https://nrcpomegranate.icar.gov.in",
    "publication_date": "2023-06-15",
    "access_date": "2026-10-27"
  },
  "review_status": "verified",
  "last_reviewed_date": "2026-06-15",
  "disclaimer": "सूचना: ही कृषी सल्लागार माहिती भा.कृ.अनु.प. - राष्ट्रीय डाळिंब संशोधन केंद्र (सोलापूर) च्या प्रकाशित मार्गदर्शनावर आधारित आहे..."
}
```

---

#### 3.6 `GET /api/v1/reviews`
**Description:** Read-only access to cases flagged for expert agronomist review.

**Response `200 OK`:**
```json
{
  "persistence_available": false,
  "mode": "DEVELOPMENT_IN_MEMORY",
  "message": "Database persistence unavailable (DB_PASSWORD environment variable not set). Running in in-memory development mode.",
  "total_count": 1,
  "reviews": [
    {
      "request_id": "d82e174b-5134-4b5c-b17a-8f9024c00001",
      "xgb_predicted_class": "cercospora",
      "ridge_predicted_class": "anthracnose",
      "models_agreed": false,
      "reason_for_review": "Model Disagreement: XGBoost predicted 'cercospora' but Ridge predicted 'anthracnose'.",
      "creation_time": "2026-10-27T18:54:12Z",
      "review_status": "PENDING_EXPERT_REVIEW",
      "expert_confirmed_label": null,
      "reviewer_notes": null
    }
  ]
}
```

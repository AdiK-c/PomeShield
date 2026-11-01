# PomeShield — Local-Only Leaf Model Integration Smoke Test Report

**Execution Date:** October 29, 2026<br>
**Auditor / Engineer:** Senior Production ML Engineer<br>
**Status:** SMOKE TEST COMPLETED — CANDIDATE ISOLATED & STAGED (NOT ACTIVATED IN PRODUCTION)<br>
**Target Candidate Artifacts:**<br>
- `ai-service/models/leaf/candidate/leaf_ridge_pipeline.joblib` (SHA-256: `29b9bb725a9880f58e70c93647339b109274dec5269f6aff472cc6ea26f37cf6`)<br>
- `ai-service/models/leaf/candidate/leaf_xgb_model.joblib` (SHA-256: `c346e8b168e6e527311ebf76f352dedad1cd1c87562daef479d4c77690ef59b3`)<br>
- `ai-service/models/leaf/candidate/leaf_label_encoder.json` (SHA-256: `0e2eccfa071287d6c76baad934bd134f904d3af7a6b2f595e6956db6a4033024`)<br>

---

## 1. Executive Summary

A comprehensive, local-only end-to-end integration smoke test was conducted for the staged experimental candidate leaf model.
The test strictly adhered to all safety constraints:
1. **Zero Production Mutation:** Existing fruit models in `ai-service/models/fruit/` and their stable backups were completely unmodified. Checksums before and after the smoke test matched bit-for-bit.
2. **Default Route Safety:** Standard scans without an explicit local experimental flag default to the verified 5-class fruit model for `organ=FRUIT`. If `organ=LEAF` is supplied without `experimental=true` (or `ENABLE_EXPERIMENTAL_LEAF_TRACK=true`), it routes safely to the expert review queue without executing candidate weights.
3. **End-to-End Diagnostic Fidelity:** All 10 smoke test scenarios (covering positive classifications, ensemble disagreement gating, unsupported disease abstention, invalid/malformed input rejection, bilingual Marathi/English advisories, uncalibrated score transparency, and fruit isolation) passed with **Exit Code `0`**.
4. **Full Regression Pass:** All existing test suites across the stack (AI service, Spring Boot backend, and Frontend Vitest) passed with **Exit Code `0`**.

---

## 2. Experimental Route Architecture & Isolation Mechanism

The candidate leaf model is staged in `ai-service/models/leaf/candidate/` and isolated behind a strict two-tier safety gate:

```
Incoming Request -> POST /api/v1/predict?organ=LEAF
                           │
             ┌─────────────┴─────────────┐
             │ Is Experimental Enabled?  │
             │ (Query: experimental=true │
             │  OR env var == "true")    │
             └─────────────┬─────────────┘
                    No     │     Yes
         ┌─────────────────┘     └─────────────────┐
         ▼                                         ▼
[Safe Staged Fallback Queue]              [Execute Candidate Leaf Pipeline]
- Models NOT invoked                      - MobileNetV2 GAP (1280-d) extraction
- Status: REVIEW_REQUIRED                 - Dual-model Ridge & XGBoost inference
- Final Class: "uncertain"                - Agreement Policy Check:
- ReviewRecord persisted to DB               • If Agree -> Status: PREDICTION_ACCEPTED
- Advisory: Verified ICAR-NRCP leaf          • If Disagree -> Status: REVIEW_REQUIRED
                                          - Uncalibrated score transparency enforced
```

### Exact Commands Executed During Smoke Test:
- **Python Smoke Test Suite:** `python scripts/smoke_test_leaf_integration.py` (Exit Code: `0`)
- **Direct Curl Smoke Test (Example):**
  ```bash
  curl -X POST "http://localhost:8000/api/v1/predict?organ=LEAF&lang=en&experimental=true" \
    -F "file=@data/leaf_dataset/aphid_infestation/Shate_Anar (1).JPG"
  ```

---

## 3. End-to-End Smoke Test Scenarios & Results

All 10 scenarios were verified against local image fixtures with recorded provenance:

| # | Test Scenario | Image Fixture / Input | Expected Result | Actual Result | Status Code | Exit / Result |
| :---: | :--- | :--- | :--- | :--- | :---: | :---: |
| **1** | Healthy Leaf Diagnostic | `data/leaf_dataset/healthy_leaf/Salem_Anar (1).JPG` | `PREDICTION_ACCEPTED`, `healthy_leaf`, `models_agreed: true` | `PREDICTION_ACCEPTED`, `healthy_leaf`, `models_agreed: true`, `review_required: false` | 200 | **PASS** |
| **2** | Aphid Infestation Diagnostic | `data/leaf_dataset/aphid_infestation/Shate_Anar (1).JPG` | `PREDICTION_ACCEPTED`, `aphid_infestation`, `models_agreed: true` | `PREDICTION_ACCEPTED`, `aphid_infestation`, `models_agreed: true`, `review_required: false` | 200 | **PASS** |
| **3** | Bee Damage Diagnostic | `data/leaf_dataset/leaf_cutting_bee_damage/Borande_Anar (1).jpg` | `PREDICTION_ACCEPTED`, `leaf_cutting_bee_damage`, `models_agreed: true` | `PREDICTION_ACCEPTED`, `leaf_cutting_bee_damage`, `models_agreed: true`, `review_required: false` | 200 | **PASS** |
| **4** | Disagreement Policy Gating | `data/leaf_dataset/aphid_infestation/Shate_Anar (68).JPG` (XGB=healthy, Ridge=aphid) | `REVIEW_REQUIRED`, `uncertain`, `models_agreed: false` | `REVIEW_REQUIRED`, `uncertain`, `models_agreed: false`, review record persisted | 200 | **PASS** |
| **5** | Unsupported Foliar Spot Routing | `alternaria_leaf`, `anthracnose_leaf`, `bacterial_blight_leaf`, `cercospora_leaf` | Rejected from auto route, advisory mandates lab consultation | Rejected by taxonomy validator; bilingual advisories return lab consultation mandate | 200 | **PASS** |
| **6a** | Empty Image Upload | 0-byte buffer (`empty.jpg`) | HTTP 400 Bad Request | HTTP 400 Bad Request ("Uploaded file is empty") | 400 | **PASS** |
| **6b** | Corrupted Image Buffer | Non-image bytes (`b"NOT_AN_IMAGE_DATA_XYZ"`) | HTTP 400 Bad Request | HTTP 400 Bad Request ("Unable to decode image buffer") | 400 | **PASS** |
| **6c** | Unsupported Extension | Document file (`test.pdf`) | HTTP 400 Bad Request | HTTP 400 Bad Request ("Unsupported file extension") | 400 | **PASS** |
| **6d** | Oversized Image Upload | 11 MB synthetic buffer | HTTP 413 Payload Too Large | HTTP 413 Payload Too Large ("File size exceeds maximum allowed limit") | 413 | **PASS** |
| **7** | Bilingual Advisories (EN & MR) | All 3 leaf classes in `ai-service/data/advisory/` | Complete advisory entries in English & Marathi | Complete ICAR-NRCP guidance verified in both English and Marathi | 200 | **PASS** |
| **8** | Score Transparency Disclosures | Diagnostic prediction payload | Scores labeled uncalibrated; explicit warnings included | `score_type: "uncalibrated_tree_heuristic"`, `score_type: "linear_decision_margin"`, warning present | 200 | **PASS** |
| **9** | Production Fruit Preservation | Default `organ=FRUIT` synthetic fruit image | Outputs fruit class from 5-class fruit model | Outputs `bacterial_blight` from 5-class fruit model; fruit pipeline intact | 200 | **PASS** |
| **10**| Default Non-Experimental Route | `organ=LEAF` without `experimental=true` | Safe fallback to review queue; candidate model not invoked | `status: "SUCCESS"`, `decision_status: "REVIEW_REQUIRED"`, candidate models untouched | 200 | **PASS** |

---

## 4. Model Checksum Comparison (Pre vs Post Smoke Test)

SHA-256 checksums were verified before and after the smoke test:

### 4.1 Production Fruit Model Artifacts (Pre vs Post)
| Artifact Name | Baseline SHA-256 Checksum | Post-Test SHA-256 Checksum | Status |
| :--- | :---: | :---: | :---: |
| `label_encoder.json` | `31c0dbb4c342136ef1f33c9c69c1e2769b794392cfebc9128c13f9ed90afe9bf` | `31c0dbb4c342136ef1f33c9c69c1e2769b794392cfebc9128c13f9ed90afe9bf` | **IDENTICAL** |
| `ridge_pipeline.joblib` | `dcc985d8f21e03145dbfc5958f622dbc30abdb8c9fcd466dddc132509b0fc324` | `dcc985d8f21e03145dbfc5958f622dbc30abdb8c9fcd466dddc132509b0fc324` | **IDENTICAL** |
| `xgb_model.joblib` | `c9a9adc8d72232b8e0a3ee8c3407ffc2822ccd872becca6af9997147420368cc` | `c9a9adc8d72232b8e0a3ee8c3407ffc2822ccd872becca6af9997147420368cc` | **IDENTICAL** |
| `xgb_model.json` | `f25b8957a746c35f0320373b59dfa5398fa8db5bf0a6998052bec05fc4b1187c` | `f25b8957a746c35f0320373b59dfa5398fa8db5bf0a6998052bec05fc4b1187c` | **IDENTICAL** |
| `training_config.json` | `49156053d9fba3b49d2ec8f9c6c3aa0d7edd6d24d9f2fe7b7ef8a7c9f816a1ca` | `49156053d9fba3b49d2ec8f9c6c3aa0d7edd6d24d9f2fe7b7ef8a7c9f816a1ca` | **IDENTICAL** |
| `kaggle_training_report.json` | `622b780ee15494ad40294d0676de246f5dc7503ebbfc5323a4d083e2accefc9a` | `622b780ee15494ad40294d0676de246f5dc7503ebbfc5323a4d083e2accefc9a` | **IDENTICAL** |

### 4.2 Candidate Leaf Model Artifacts (Staged Only)
| Artifact Name | Staged SHA-256 Checksum | Verified State |
| :--- | :---: | :---: |
| `leaf_ridge_pipeline.joblib` | `29b9bb725a9880f58e70c93647339b109274dec5269f6aff472cc6ea26f37cf6` | Valid Scikit-Learn Pipeline |
| `leaf_xgb_model.joblib` | `c346e8b168e6e527311ebf76f352dedad1cd1c87562daef479d4c77690ef59b3` | Valid XGBoost Classifier |
| `leaf_label_encoder.json` | `0e2eccfa071287d6c76baad934bd134f904d3af7a6b2f595e6956db6a4033024` | 3 Leaf Classes Encoded |

---

## 5. Review-Routing Verification

When tested on specimen `Shate_Anar (68).JPG`:
- **Ridge Prediction:** `aphid_infestation` (linear decision margin: $+0.8424$)
- **XGBoost Prediction:** `healthy_leaf` (tree probability heuristic: $0.6145$)
- **Policy Engine Response:**
  ```json
  {
    "decision": {
      "models_agreed": false,
      "decision_status": "REVIEW_REQUIRED",
      "final_class": "uncertain",
      "review_required": true,
      "rejection_reasons": [
        "Candidate ensemble disagreement: XGBoost predicted 'healthy_leaf', Ridge predicted 'aphid_infestation'."
      ]
    }
  }
  ```
- **Review Database Record:** A `ReviewRecord` was created and persisted to `ReviewRepository` under request ID, containing the conflicting predictions and flagging it for human agronomist review.

---

## 6. Full-Stack Regression Test Results

Following the smoke test, all regression suites were executed:

| Test Suite | Framework / Tool | Tests Run | Passed | Failed | Errors | Skipped | Exact Exit Code |
| :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| **AI Service** | Pytest 9.1.1 (Python 3.14) | 64 | 64 | 0 | 0 | 0 | **`0`** |
| **Backend API** | Maven Surefire (Java 24) | 48 | 48 | 0 | 0 | 0 | **`0`** |
| **Frontend Web** | Vitest 5.0.5 / React Testing Lib | 35 | 35 | 0 | 0 | 0 | **`0`** |
| **Integration Smoke Test** | `smoke_test_leaf_integration.py` | 10 | 10 | 0 | 0 | 0 | **`0`** |
| **Total** | — | **157** | **157** | **0** | **0** | **0** | **`0`** |

---

## 7. How to Disable the Experimental Flag & Restore Configuration

The experimental candidate track is completely disabled by default. If it was enabled via local environment variables for manual testing, restore local configuration as follows:

### Step 1: Ensure Environment Variable is Unset or False
In PowerShell:
```powershell
$env:ENABLE_EXPERIMENTAL_LEAF_TRACK="false"
# Or remove the variable completely:
Remove-Item Env:\ENABLE_EXPERIMENTAL_LEAF_TRACK
```

### Step 2: Verification of Safe State
When `ENABLE_EXPERIMENTAL_LEAF_TRACK` is unset or `false`:
- Any scan request to `POST /api/v1/predict?organ=LEAF` without the explicit `experimental=true` query parameter will immediately route to `REVIEW_REQUIRED` with the notice:
  `"Leaf assessment track active. Automated leaf model staged pending user approval; routed to expert agronomist review."`
- Standard farmer scans (`organ=FRUIT`) execute only the untouched 5-class production fruit model.

---

## 8. Limitations & Known Feature Boundaries

1. **Studio Background Limitation:** Candidate models were trained and tested on isolated leaf images captured on uniform studio backdrops. They are **not** validated for cluttered orchard backgrounds with tree branches, soil, or intense sun glint.
2. **Organ Differentiation:** The model assumes the uploaded image is an excised leaf when `organ=LEAF` is selected. It does not perform automated plant organ segmentation.
3. **No Automated Foliar Spot Disease Detection:** Pathological foliar spots (`alternaria_leaf`, `anthracnose_leaf`, `bacterial_blight_leaf`, `cercospora_leaf`) cannot be diagnosed automatically and mandate expert physical examination.

---

## 9. Next Steps

- **Candidate Status:** Safely staged in `ai-service/models/leaf/candidate/`.
- **Production Status:** 100% untouched and active on production fruit models.
- **Action:** Awaiting explicit review and authorization before any external deployment or public user exposure.

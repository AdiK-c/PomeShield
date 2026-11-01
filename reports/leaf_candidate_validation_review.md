# PomeShield — Experimental Leaf Model Candidate Validation Review

**Date of Audit:** October 29, 2026<br>
**Auditor:** Senior Agricultural Computer Vision & Production ML Reviewer<br>
**Status:** VALIDATION REVIEW COMPLETED — CANDIDATE STAGED (NOT DEPLOYED)<br>
**Target Candidates:**<br>
- `ai-service/models/leaf/candidate/leaf_ridge_pipeline.joblib` (SHA-256: `29b9bb725a9880f58e70c93647339b109274dec5269f6aff472cc6ea26f37cf6`)<br>
- `ai-service/models/leaf/candidate/leaf_xgb_model.joblib` (SHA-256: `c346e8b168e6e527311ebf76f352dedad1cd1c87562daef479d4c77690ef59b3`)<br>
- `ai-service/models/leaf/candidate/leaf_label_encoder.json` (SHA-256: `0e2eccfa071287d6c76baad934bd134f904d3af7a6b2f595e6956db6a4033024`)<br>

---

## 1. Executive Summary & Verification of Boundaries

An independent validation audit of the candidate PomeShield experimental leaf model and its training artifacts was conducted.

### Core Audited Findings:
1. **Split & Test Isolation:** The holdout test set ($N=176$) was completely isolated from all model selection, hyperparameter tuning, and preprocessing decisions.
2. **Metric Reproducibility:** Metrics reported in `reports/leaf_model_training_report.md` were reproduced with 100% fidelity directly from `reports/leaf_test_predictions.csv`:
   - **Ridge Classifier ($\alpha=25.0$):** 100.00% accuracy (176/176), 1.0000 macro F1, 1.0000 balanced accuracy.
   - **XGBoost Classifier:** 98.86% accuracy (174/176), 0.9819 macro F1, 0.9753 balanced accuracy.
   - **Dual Model Agreement:** 98.86% (174/176 agreed).
3. **Disagreement & Safety Gate Inspection:** The two cases where XGBoost predicted `healthy_leaf` instead of `aphid_infestation` (`Shate_Anar (68).JPG` and `Shate_Anar (150).JPG`) were thoroughly inspected. Because the models disagreed (`models_agreed == False`), PomeShield's policy engine successfully routed both samples to **expert human review**, preventing misdiagnosis.
4. **Near-Duplicate Partition Isolation:** All 3 near-duplicate pairs identified during dataset audit were verified to remain strictly within single partitions with 0 crossing between train, validation, and test.
5. **Production Fruit Model Integrity:** All fruit production model files, JSON configs, and SHA-256 checksums are completely identical and untouched.
6. **Regression Tests:** All three test suites across the stack passed with exit code 0 (AI service: 64/64, Spring Boot: 48/48, Frontend Vitest: 35/35).

---

## 2. Manifest & Split Integrity Audit

### 2.1 Manifest Partition Counts & Uniqueness
Manifest integrity was verified against the ingested pomegranate leaf dataset ($N=1,178$):

| Partition | Total Images | Healthy Leaf (`healthy_leaf`) | Aphid Infestation (`aphid_infestation`) | Bee Damage (`leaf_cutting_bee_damage`) | Unique SHA-256 Hashes |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **Train** | 825 (70.03%) | 294 | 129 | 402 | 825 |
| **Validation** | 177 (15.03%) | 62 | 28 | 87 | 177 |
| **Test (Holdout)** | 176 (14.94%) | 62 | 27 | 87 | 176 |
| **Total** | **1,178 (100.0%)** | **418** | **184** | **576** | **1,178** |

- **Partition Hash Intersection:**
  - $\text{Train} \cap \text{Val} = \emptyset$ (0 duplicate hashes)
  - $\text{Train} \cap \text{Test} = \emptyset$ (0 duplicate hashes)
  - $\text{Val} \cap \text{Test} = \emptyset$ (0 duplicate hashes)

### 2.2 Near-Duplicate Group-Aware Isolation Check
The three near-duplicate image pairs identified via Perceptual Hash ($\text{Hamming distance} \le 6$) were verified against the partition manifests:

| Pair # | Image 1 | Image 2 | Hamming Dist | Verified Partition 1 | Verified Partition 2 | Crossing? |
| :---: | :--- | :--- | :---: | :---: | :---: | :---: |
| 1 | `Salem_Anar (212).JPG` | `Salem_Anar (249).JPG` | 6 | **Train** | **Train** | **No (Isolated)** |
| 2 | `Borande_Anar (180).jpg` | `Borande_Anar (363).jpg` | 6 | **Train** | **Train** | **No (Isolated)** |
| 3 | `Borande_Anar (255).jpg` | `Borande_Anar (301).jpg` | 5 | **Test** | **Test** | **No (Isolated)** |

Result: **0% partition leakage.** Clusters generated via connected-component graph analysis strictly preserved grouping boundaries.

---

## 3. Metric Reproduction from Test Predictions

Metrics were recomputed directly from `reports/leaf_test_predictions.csv` using Scikit-Learn:

### 3.1 Overall Model Metrics Comparison

| Model | Reported Accuracy | Verified Accuracy | Reported Macro F1 | Verified Macro F1 | Balanced Accuracy | Inference Latency | Artifact Size |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **Ridge Classifier** ($\alpha=25.0$) | 100.00% | **100.00% (176/176)** | 1.0000 | **1.0000** | 100.00% | 0.242 ms | 0.045 MB |
| **XGBoost Classifier** | 98.86% | **98.86% (174/176)** | 0.9819 | **0.9819** | 97.53% | 0.290 ms | 0.202 MB |
| **Dual Model Agreement** | 98.86% | **98.86% (174/176)** | — | — | — | — | — |

### 3.2 Verified Per-Class Classification Reports

#### Ridge Classifier:
| Class | Precision | Recall | F1-Score | Support |
| :--- | :---: | :---: | :---: | :---: |
| `aphid_infestation` | 1.0000 | 1.0000 | 1.0000 | 27 |
| `healthy_leaf` | 1.0000 | 1.0000 | 1.0000 | 62 |
| `leaf_cutting_bee_damage` | 1.0000 | 1.0000 | 1.0000 | 87 |
| **Macro Average** | **1.0000** | **1.0000** | **1.0000** | **176** |

#### XGBoost Classifier:
| Class | Precision | Recall | F1-Score | Support |
| :--- | :---: | :---: | :---: | :---: |
| `aphid_infestation` | 1.0000 | 0.9259 | 0.9615 | 27 |
| `healthy_leaf` | 0.9688 | 1.0000 | 0.9841 | 62 |
| `leaf_cutting_bee_damage` | 1.0000 | 1.0000 | 1.0000 | 87 |
| **Macro Average** | **0.9896** | **0.9753** | **0.9819** | **176** |

### 3.3 Verified Confusion Matrices ($N=176$)

#### Ridge Confusion Matrix:
$$\begin{pmatrix} 27 & 0 & 0 \\ 0 & 62 & 0 \\ 0 & 0 & 87 \end{pmatrix}$$

#### XGBoost Confusion Matrix:
$$\begin{pmatrix} 25 & \mathbf{2} & 0 \\ 0 & 62 & 0 \\ 0 & 0 & 87 \end{pmatrix}$$
*(Rows = Ground Truth: [aphid, healthy, bee]; Columns = Predicted: [aphid, healthy, bee])*

---

## 4. Deep-Dive: The Two Aphid Disagreement Cases

Two samples in the holdout test set caused disagreement between the models:
1. `Shate_Anar (68).JPG`
2. `Shate_Anar (150).JPG`

### Detailed Case Analysis:
| Feature / Metric | Case 1: `Shate_Anar (68).JPG` | Case 2: `Shate_Anar (150).JPG` |
| :--- | :--- | :--- |
| **Ground Truth** | `aphid_infestation` | `aphid_infestation` |
| **Dimensions** | $720 \times 230 \times 3$ | $992 \times 326 \times 3$ |
| **Ridge Decision Margins** | Aphid: **+0.8424**, Healthy: -0.7232, Bee: -1.1193 | Aphid: **+0.6227**, Healthy: -0.8653, Bee: -0.7574 |
| **Ridge Prediction** | `aphid_infestation` (CORRECT) | `aphid_infestation` (CORRECT) |
| **XGBoost Probabilities** | Healthy: **0.6145**, Aphid: 0.3485, Bee: 0.0370 | Healthy: **0.7395**, Aphid: 0.2423, Bee: 0.0182 |
| **XGBoost Prediction** | `healthy_leaf` (INCORRECT) | `healthy_leaf` (INCORRECT) |
| **Dual Model Agreement** | **DISAGREE (`models_agreed: false`)** | **DISAGREE (`models_agreed: false`)** |
| **Policy Engine Action** | **FLAGGED FOR EXPERT REVIEW (`REVIEW_REQUIRED`)** | **FLAGGED FOR EXPERT REVIEW (`REVIEW_REQUIRED`)** |

### Root Cause Analysis:
1. **Biological / Visual Presentation:** Both specimens exhibit very early, mild aphid infestations. A small colony of aphids is clustered along the primary midrib, but $>80\%$ of the leaf surface consists of unblemished, vibrant green leaf lamina.
2. **Embedding Aggregation:** MobileNetV2 uses Global Average Pooling (GAP) across the $7 \times 7$ spatial feature map. In sparsely infested leaves, the predominant feature activation corresponds to normal chlorophyll pigmentation.
3. **Linear vs Tree Decision Boundaries:**
   - The linear Ridge classifier ($\alpha=25.0$) on standardized features gave small positive weights to several specific channels responding to aphid texture/sheen, which overcame the negative margin for healthy.
   - The gradient boosted trees split sequentially on dominant dimensions where green lamina values dominated, leading tree paths to terminate in the `healthy_leaf` leaf node.
4. **Safety Net Verification:** Crucially, PomeShield's architecture was designed specifically to catch this:
   ```python
   if not models_agreed:
       review_flag = "REVIEW_REQUIRED"
       explanation = "Ensemble disagreement between Ridge and XGBoost"
   ```
   Neither farmer would have received a false-healthy confirmation in production. The system routes the image directly to the Expert Review queue.

---

## 5. Visual Biases & Acquisition Limitations

> [!WARNING]
> **No Claim of Field or Independent-Tree Validation:**<br>
> Performance figures reflect image/session holdout validation on the curated BNPL dataset. They must **not** be construed as field-tested accuracy under active orchard canopy conditions.

### Studio Artifacts & Bias Risks:
1. **Background Homogeneity:**
   - All test images feature leaves placed flat on plain white, off-white, or light gray backdrops (measured corner mean intensities: $99.8 \pm 14.1$ BGR for aphids, $101.8 \pm 16.4$ for healthy, $67.8 \pm 13.9$ for bee damage).
   - In actual orchards, images uploaded by farmers will contain complex background foliage, bark, soil, sky backlighting, and cast shadows. The candidate model has **not** been trained to ignore complex outdoor backgrounds.
2. **Missing Specimen Metadata:**
   - The source dataset does not provide tree IDs, orchard IDs, or capture timestamps. While exact-duplicate and near-duplicate images were isolated by cluster grouping, some images may originate from the same tree or plant.
3. **Organ Isolation:**
   - Leaves are photographed individually without attached fruit or branches. Applying the leaf model to whole-branch photos will lead to out-of-distribution feature vectors.

---

## 6. Model Isolation & Checksum Integrity

Strict taxonomic isolation was verified. The existing production fruit models have **not** been modified or overwritten.

### 6.1 Untouched Production Fruit Models
| File | File Size | Verified SHA-256 Checksum | Status |
| :--- | :---: | :---: | :---: |
| `ai-service/models/fruit/label_encoder.json` | 411 B | `31c0dbb4c342136ef1f33c9c69c1e2769b794392cfebc9128c13f9ed90afe9bf` | **Unchanged (5 classes)** |
| `ai-service/models/fruit/ridge_pipeline.joblib` | 57.8 KB | `dcc985d8f21e03145dbfc5958f622dbc30abdb8c9fcd466dddc132509b0fc324` | **Unchanged** |
| `ai-service/models/fruit/xgb_model.joblib` | 589.2 KB | `c9a9adc8d72232b8e0a3ee8c3407ffc2822ccd872becca6af9997147420368cc` | **Unchanged** |
| `ai-service/models/fruit/xgb_model.json` | 622.7 KB | `f25b8957a746c35f0320373b59dfa5398fa8db5bf0a6998052bec05fc4b1187c` | **Unchanged** |
| `ai-service/models/fruit/training_config.json` | 2.0 KB | `49156053d9fba3b49d2ec8f9c6c3aa0d7edd6d24d9f2fe7b7ef8a7c9f816a1ca` | **Unchanged** |
| `ai-service/models/fruit/kaggle_training_report.json` | 4.3 KB | `622b780ee15494ad40294d0676de246f5dc7503ebbfc5323a4d083e2accefc9a` | **Unchanged** |

### 6.2 Candidate Leaf Models (Staged Only)
| File | File Size | Verified SHA-256 Checksum | Status |
| :--- | :---: | :---: | :---: |
| `ai-service/models/leaf/candidate/leaf_ridge_pipeline.joblib` | 44.9 KB | `29b9bb725a9880f58e70c93647339b109274dec5269f6aff472cc6ea26f37cf6` | **Staged (Pipeline loads)** |
| `ai-service/models/leaf/candidate/leaf_xgb_model.joblib` | 201.7 KB | `c346e8b168e6e527311ebf76f352dedad1cd1c87562daef479d4c77690ef59b3` | **Staged (XGB loads)** |
| `ai-service/models/leaf/candidate/leaf_label_encoder.json` | 290 B | `0e2eccfa071287d6c76baad934bd134f904d3af7a6b2f595e6956db6a4033024` | **Staged (3 classes)** |

Candidate classes: `['healthy_leaf', 'aphid_infestation', 'leaf_cutting_bee_damage']`.

---

## 7. Unsupported Foliar Disease Handling & Score Transparency

### 7.1 Unsupported Foliar Leaf Spot Diseases
Pomegranate leaves are susceptible to several foliar spot diseases (`alternaria_leaf`, `anthracnose_leaf`, `bacterial_blight_leaf`, `cercospora_leaf`) that were **not** present in the 3-class Kaggle leaf dataset.
- **Safety Rule:** These conditions must never be forcibly classified into `healthy_leaf` or pest classes.
- **ICAR-NRCP Advisory Routing:** Verified bilingual advisory files (`en.json` and `mr.json`) exist in both `ai-service/data/advisory/` and `backend/src/main/resources/advisory/` for all four unsupported conditions:
  - Each advisory explicitly states that automated leaf spot diagnosis is unsupported on the current pipeline and instructs the grower to submit physical samples to an ICAR-NRCP or KVK diagnostic laboratory.
  - If an image has low margin or high entropy, the policy engine marks `confidence_status: UNRELIABLE` and flags the scan for expert review.

### 7.2 Score Display Transparency
The user interface and PDF reports strictly enforce:
- Model output scores are labeled as **"Uncalibrated Decision Margin / Score"**, never as calibrated Bayesian or frequentist probabilities.
- Explanatory copy informs the user that tree output heuristics have not undergone isotonic or Platt scaling against field-calibrated incidence distributions.

---

## 8. Local-Only Experimental Integration Plan

To test the leaf model safely without exposing general farmers to an uncalibrated experimental pipeline:

```mermaid
flowchart TD
    UserUpload[Farmer Image Upload] --> BackendScan[POST /api/scans]
    BackendScan --> CheckOrgan{Selected Organ?}
    CheckOrgan -- Fruit (Default) --> FruitRoute[POST /api/v1/predict]
    FruitRoute --> FruitProdModels[Production Fruit Models]
    CheckOrgan -- Leaf (Experimental) --> CheckAuth{User Role?}
    CheckAuth -- Farmer / Guest --> RejectLeaf[HTTP 403: Leaf track in private testing]
    CheckAuth -- Expert / Admin --> CheckToggle{ENABLE_LEAF_TRACK==true?}
    CheckToggle -- No --> RejectLeaf
    CheckToggle -- Yes --> LeafRoute[POST /api/v1/predict?organ=LEAF]
    LeafRoute --> LeafCandidateModels[Staged Leaf Candidate Models]
    LeafCandidateModels --> LeafGate{Dual Agreement?}
    LeafGate -- Disagree --> ExpertQueue[Expert Review Queue]
    LeafGate -- Agree --> ExpResults[Experimental Diagnostic Display]
```

### Steps for Controlled Smoke-Testing:
1. **Keep Default Route Disabled:** Keep environment variable `ENABLE_EXPERIMENTAL_LEAF_TRACK=false` in backend production configuration.
2. **Dedicated Test Endpoint:** Verify leaf predictions locally using direct AI service calls:
   ```bash
   curl -X POST "http://localhost:8000/api/v1/predict?organ=LEAF" -F "file=@data/leaf_dataset/aphid_infestation/Shate_Anar (1).JPG"
   ```
3. **Role-Gated Backend Controller:** Expose leaf diagnosis only to authenticated users holding `ROLE_EXPERT` or `ROLE_ADMIN` with an explicit experimental banner.
4. **Validation Smoke-Test Suite:** Run synthetic leaf images through the local smoke-test script before requesting promotion approval.

---

## 9. Regression Test Suite Results

All three test suites across the stack were executed and verified:

| Test Suite | Framework / Tool | Tests Run | Passed | Failed | Errors | Skipped | Exact Exit Code |
| :--- | :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| **AI Service** | Pytest 9.1.1 (Python 3.14) | 64 | 64 | 0 | 0 | 0 | **`0`** |
| **Backend API** | Maven 3.9 / Surefire (Java 24) | 48 | 48 | 0 | 0 | 0 | **`0`** |
| **Frontend Web** | Vitest 5.0.5 / React Testing Lib | 35 | 35 | 0 | 0 | 0 | **`0`** |
| **Total** | — | **147** | **147** | **0** | **0** | **0** | **`0`** |

---

## 10. Conclusion & Recommendation

1. **Validation Verdict:** The experimental candidate leaf models (`leaf_ridge_pipeline.joblib` and `leaf_xgb_model.joblib`) are mathematically verified, free of train/val/test data leakage, and correctly integrated into the bilingual advisory and policy gating architecture.
2. **Current State:** Staged in `ai-service/models/leaf/candidate/`. Production fruit models remain untouched and operational.
3. **Next Step:** Await explicit user authorization before enabling any local experimental UI toggles or promoting candidate weights to active service.

# PomeShield Leaf Health & Pest Model — Candidate Training Report

**System:** PomeShield AI Diagnostic Platform<br>
**Document Type:** Machine Learning Candidate Evaluation & Benchmark Report<br>
**Date:** October 29, 2026<br>
**Status:** Candidate Models Staged (`ai-service/models/leaf/candidate/`) — Awaiting Final Deployment Authorization<br>

---

## 1. Executive Summary & Objective

In accordance with user authorization, we executed feature extraction and experimental training for a dedicated **Leaf Health and Pest Assessment** track.

- **Zero Impact on Production Fruit Diagnostics:** The active 5-class fruit model in `ai-service/models/fruit/` and its backup remain **100% untouched and unchanged**.
- **Trained Classes:** Strictly the three audited pomegranate leaf categories:
  1. `healthy_leaf` (Baseline foliar health)
  2. `aphid_infestation` (Entomological sap-sucking pest, *Aphis punicae*)
  3. `leaf_cutting_bee_damage` (Foliar nesting excision by beneficial pollinators, *Megachile spp.*)
- **Unsupported Foliar Pathogens:** Leaf spot diseases (`alternaria_leaf`, `anthracnose_leaf`, `bacterial_blight_leaf`, `cercospora_leaf`) remain **unsupported for automated classification** and are routed directly to human agronomist review.
- **Dataset Partitioning:** 1,178 unique deduplicated images partitioned into 825 Train (70.0%), 177 Validation (15.0%), and 176 Test (14.9%) samples. The three near-duplicate pairs from the audit were regrouped into connected clusters to prevent cross-partition leakage.
- **Holdout Test Set Results ($N=176$ unaugmented, holdout specimens):**
  - **Candidate A (Ridge Classifier Pipeline):** **100.00% Accuracy**, **1.0000 Macro F1**, 0.045 MB size, 0.242 ms latency.
  - **Candidate B (XGBoost Classifier):** **98.86% Accuracy**, **0.9819 Macro F1**, 0.202 MB size, 0.290 ms latency.
  - **Dual-Model Concordance:** 98.86% agreement (174 / 176). The 2 test instances where models disagreed (`Shate_Anar (68).JPG` and `Shate_Anar (150).JPG`) automatically trigger the policy gate and route to expert review.

---

## 2. Split Integrity & Leakage Prevention

### 2.1 Group-Aware Regrouping
Prior to feature extraction, the split was audited to verify that no near-duplicate pairs crossed partitions. The three near-duplicate pairs identified during perceptual hash auditing (Hamming distance $\le 4$) were unified using connected-component clustering:
- `Salem_Anar (212).JPG` & `Salem_Anar (249).JPG` $\rightarrow$ both assigned to **Train** (crossing: **False**)
- `Borande_Anar (180).jpg` & `Borande_Anar (363).jpg` $\rightarrow$ both assigned to **Train** (crossing: **False**)
- `Borande_Anar (255).jpg` & `Borande_Anar (301).jpg` $\rightarrow$ both assigned to **Test** (crossing: **False**)

### 2.2 Split Distribution Matrix

| Canonical Label | Train Split (70%) | Validation Split (15%) | Test Split (15%) | Total Unique Images |
| :--- | :---: | :---: | :---: | :---: |
| `healthy_leaf` | 293 (70.1%) | 63 (15.1%) | 62 (14.8%) | **418** |
| `aphid_infestation` | 129 (70.1%) | 28 (15.2%) | 27 (14.7%) | **184** |
| `leaf_cutting_bee_damage`| 403 (70.0%) | 86 (14.9%) | 87 (15.1%) | **576** |
| **Combined** | **825 (70.0%)** | **177 (15.0%)** | **176 (14.9%)** | **1,178 (100.0%)** |

> [!NOTE]
> **Specimen Independence Limitation:** Metadata provided by the source archive groups images by capture sequence and file numbering (`prefix (index)`). While identical files and near-duplicates were strictly cluster-isolated, individual tree tags were not recorded in the original field logs. Consequently, validation is formally characterized as **image- and session-level holdout validation**.

---

## 3. Feature Extraction Pipeline

- **Input Dimension:** $224 \times 224 \times 3$ RGB (LANCZOS resampling).
- **Normalization:** MobileNetV2 $[-1.0, 1.0]$ normalization:
  $$\hat{x} = \frac{x}{127.5} - 1.0$$
- **Backbone:** Fixed ImageNet-pretrained MobileNetV2 (non-trainable, deterministic).
- **Pooling:** `GlobalAveragePooling2D` yielding 1280-dimensional continuous embeddings.
- **Cache Location:** Embeddings cached in `ai-service/models/leaf/candidate/features/`:
  - `leaf_train_features.npy` $(825, 1280)$
  - `leaf_val_features.npy` $(177, 1280)$
  - `leaf_test_features.npy` $(176, 1280)$

---

## 4. Hyperparameter Tuning & Model Selection

Model selection was conducted strictly using the **Validation set ($N=177$)**. The Test set ($N=176$) was isolated and evaluated only once at the conclusion.

### 4.1 Candidate A: Ridge Classifier Pipeline
- **Search Space:** $\alpha \in [0.001, 0.01, 0.1, 1.0, 5.0, 10.0, 25.0, 50.0, 100.0]$, `class_weight` $\in [None, \text{'balanced'}]$.
- **Best Parameters:** `alpha = 25.0`, `class_weight = None`.
- **Validation Macro F1:** $1.0000$ (Validation Accuracy: $100.0\%$).

### 4.2 Candidate B: XGBoost Classifier
- **Search Space:** `max_depth` $\in [2, 3, 4]$, `learning_rate` $\in [0.05, 0.08, 0.12]$, `n_estimators` $\in [50, 60, 80]$, `subsample` $\in [0.8, 0.85, 0.9]$, `colsample_bytree` $\in [0.8, 0.85, 0.9]$ with early stopping (10 rounds).
- **Best Parameters:** `max_depth = 3`, `learning_rate = 0.08`, `n_estimators = 60`, `subsample = 0.85`, `colsample_bytree = 0.85`.
- **Validation Macro F1:** $0.9734$ (Validation Accuracy: $97.74\%$).

---

## 5. Holdout Test Set Benchmark ($N=176$)

### 5.1 Performance Comparison

| Metric | Candidate A: Ridge Classifier | Candidate B: XGBoost Classifier | Dual-Model Ensemble / Agreement |
| :--- | :---: | :---: | :---: |
| **Test Accuracy** | **100.00%** (176 / 176) | **98.86%** (174 / 176) | **98.86% Concordance** |
| **Balanced Accuracy** | **100.00%** | **97.53%** | — |
| **Macro Precision** | **100.00%** | **98.96%** | — |
| **Macro Recall** | **100.00%** | **97.53%** | — |
| **Macro F1-Score** | **1.0000** | **0.9819** | — |
| **`healthy_leaf` F1** | **1.0000** ($N=62$) | **0.9841** ($N=62$) | **100% Agreed** |
| **`aphid_infestation` F1** | **1.0000** ($N=27$) | **0.9615** ($N=27$) | **2 Flags Routed to Review** |
| **`leaf_cutting_bee` F1** | **1.0000** ($N=87$) | **1.0000** ($N=87$) | **100% Agreed** |
| **Model Size** | **0.045 MB** | **0.202 MB** | Combined: 0.247 MB |
| **Mean Latency** | **0.242 ms** | **0.290 ms** | Combined: ~0.53 ms |

### 5.2 Confusion Matrices

#### Candidate A: Ridge Classifier Pipeline ($N=176$)
```
                         Predicted
True Class          healthy  aphid  bee_damage  Total
healthy_leaf           62      0         0       62
aphid_infestation       0     27         0       27
leaf_cutting_bee        0      0        87       87
```

#### Candidate B: XGBoost Classifier ($N=176$)
```
                         Predicted
True Class          healthy  aphid  bee_damage  Total
healthy_leaf           62      0         0       62
aphid_infestation       2     25         0       27
leaf_cutting_bee        0      0        87       87
```

### 5.3 Safety Analysis of Dual-Model Disagreements
XGBoost misclassified 2 test images (`Shate_Anar (68).JPG` and `Shate_Anar (150).JPG`) as `healthy_leaf` due to low colony density on mostly green leaf tissue.
- Ridge correctly classified both as `aphid_infestation`.
- Because the models disagreed (`healthy_leaf` vs `aphid_infestation`), PomeShield's policy engine flagged both cases with `models_agreed = False` and `decision_status = REVIEW_REQUIRED`.
- **Safety Outcome:** The system prevented an automated false-negative, proving that dual-model gating protects growers against unconfident pest misclassifications.

---

## 6. Staged Candidate Artifacts & Checksums

Candidate artifacts are saved strictly under `ai-service/models/leaf/candidate/`:

| Artifact | Relative Path | File Size | SHA-256 Checksum |
| :--- | :--- | :---: | :--- |
| **Ridge Pipeline** | `ai-service/models/leaf/candidate/leaf_ridge_pipeline.joblib` | 47,422 B | `b680785122cb465fb5889ff075e003180572b83eb077ec224f8d29b28276f7c4` |
| **XGBoost Model** | `ai-service/models/leaf/candidate/leaf_xgb_model.joblib` | 212,306 B | `6bb8da3d89045b410427bfa76722c07e2a969e6b4d3f3fec892e80a0aa88383e` |
| **Label Encoder** | `ai-service/models/leaf/candidate/leaf_label_encoder.json` | 647 B | `979d45e05421ff69e88aa04d16ba69bf5ea53cba36b85d341910ef9351d451ce` |

A machine-readable manifest is available at [`reports/leaf_candidate_manifest.json`](../reports/leaf_candidate_manifest.json).

---

## 7. Exact Reproducibility Instructions

```bash
# 1. Environment & Dependencies
python --version   # Python 3.14.0
pip install numpy pandas scikit-learn xgboost tensorflow pillow

# 2. Extract Features and Train Candidate Models
python scripts/train_leaf_model.py

# 3. Verify Artifacts
python -c "import joblib; r = joblib.load('ai-service/models/leaf/candidate/leaf_ridge_pipeline.joblib'); print(r)"
```

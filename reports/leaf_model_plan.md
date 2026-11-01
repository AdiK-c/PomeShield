# PomeShield Leaf Health & Pest Detection — Model Implementation Plan

**System:** PomeShield AI Diagnostic Platform<br>
**Document Type:** Technical Architecture & Model Training Plan<br>
**Date:** October 29, 2026<br>
**Status:** Staged & Awaiting User Approval (Do NOT Train/Deploy Without Explicit Authorization)<br>

---

## 1. Objective & Architectural Boundaries

PomeShield is expanding to support a dedicated **Leaf Health and Pest Assessment** track. To guarantee zero regression on the existing fruit pathology model, the leaf diagnostic workflow is architecturally decoupled:

```
                          ┌───────────────────────────┐
                          │   Client Image Upload     │
                          └─────────────┬─────────────┘
                                        │
                         Organ Dispatch Routing
                                        │
                   ┌────────────────────┴────────────────────┐
                   ▼                                         ▼
         ┌───────────────────┐                     ┌───────────────────┐
         │ Organ == "FRUIT"  │                     │  Organ == "LEAF"  │
         └─────────┬─────────┘                     └─────────┬─────────┘
                   │                                         │
        Existing Fruit Track                      Proposed Leaf Track
     (Models: fruit/xgb_model.joblib            (Models: leaf/leaf_xgb_model.joblib
             fruit/ridge_pipeline.joblib                 leaf/leaf_ridge_pipeline.joblib
             5 Fruit Classes)                            3 Leaf Classes)
                   │                                         │
                   ▼                                         ▼
         Fruit Diagnosis                           Leaf & Pest Diagnosis
    (bacterial_blight, cercospora,              (healthy_leaf, aphid_infestation,
     anthracnose, alternaria, healthy)           leaf_cutting_bee_damage)
```

### Critical Invariants
1. **Preserve Fruit Model:** The existing 5-class fruit model artifacts in `ai-service/models/fruit/` remain 100% untouched.
2. **Distinct Taxonomic Spaces:** The leaf model never outputs fruit classes, and the fruit model never outputs leaf classes.
3. **Unsupported Foliar Pathogens:** Leaf spot diseases (`alternaria_leaf`, `anthracnose_leaf`, `bacterial_blight_leaf`, `cercospora_leaf`) cannot be reliably identified by this pest dataset. They are formally registered as `UNSUPPORTED_FOR_AUTOMATED_DIAGNOSIS` and automatically routed to human agronomist review.
4. **No Silent Mapping:** A leaf scan will never be silently mapped to a fruit disease.

---

## 2. Leaf Label Taxonomy & Staging Directory

### 2.1 Artifact Storage Location
All leaf model artifacts will be isolated under:
`ai-service/models/leaf/`
- `leaf_label_encoder.json`
- `leaf_xgb_model.joblib`
- `leaf_ridge_pipeline.joblib`
- `leaf_metrics.json`

### 2.2 Canonical Label Mapping

```json
{
  "classes": [
    "healthy_leaf",
    "aphid_infestation",
    "leaf_cutting_bee_damage"
  ],
  "label_to_id": {
    "healthy_leaf": 0,
    "aphid_infestation": 1,
    "leaf_cutting_bee_damage": 2
  },
  "id_to_label": {
    "0": "healthy_leaf",
    "1": "aphid_infestation",
    "2": "leaf_cutting_bee_damage"
  },
  "category_types": {
    "healthy_leaf": "VEGETATIVE_HEALTH",
    "aphid_infestation": "ENTOMOLOGICAL_PEST",
    "leaf_cutting_bee_damage": "MECHANICAL_BENEFICIAL_INSECT_ACTIVITY"
  },
  "unsupported_leaf_diseases_routed_to_review": [
    "alternaria_leaf",
    "anthracnose_leaf",
    "bacterial_blight_leaf",
    "cercospora_leaf"
  ]
}
```

---

## 3. Preprocessing & Feature Extraction Pipeline

1. **Input Resolution:** $224 \times 224 \times 3$ RGB (LANCZOS interpolation).
2. **Normalization:** MobileNetV2 standard normalization $[-1.0, 1.0]$ via `tf.keras.applications.mobilenet_v2.preprocess_input`.
3. **Backbone:** Fixed ImageNet-pretrained MobileNetV2 (non-trainable convolutional layers, outputting a 1280-dimensional feature vector via `GlobalAveragePooling2D`).
4. **Dual Classifiers:**
   - **Model A (XGBoost):**
     - Hyperparameters: `objective='multi:softprob'`, `num_class=3`, `n_estimators=40`, `max_depth=3`, `learning_rate=0.08`, `subsample=0.8`, `colsample_bytree=0.8`.
     - Output: Class probabilities via softmax.
   - **Model B (Ridge Classifier Pipeline):**
     - Architecture: `StandardScaler(with_mean=True, with_std=True)` followed by `RidgeClassifier(alpha=10.0, class_weight='balanced')`.
     - Output: Linear margin scores; uncalibrated temperature-scaled softmax ($T=2.0$) for comparison.

---

## 4. Decision Policy & Uncertainty Gating

The leaf decision engine will inherit PomeShield's dual-model policy:
1. **Agreement Gating:** Prediction is accepted only if Model A (XGBoost) and Model B (Ridge) agree on the top predicted class.
2. **Confidence Threshold:** XGBoost top-class probability $\ge 0.70$.
3. **Shannon Entropy Bound:** Normalized Shannon entropy $\le 1.10$ bits (for 3 classes, maximum entropy is $\log_2(3) \approx 1.58$ bits).
4. **Margin Gap Bound:** Ridge decision margin between top-1 and top-2 $\ge 0.15$.
5. **Rejection / Expert Review Trigger:**
   - If models disagree $\rightarrow$ `REVIEW_REQUIRED` (queued in Expert Review table).
   - If confidence $< 0.70$ or entropy exceeds bound $\rightarrow$ `REVIEW_REQUIRED`.
   - If user reports or system flags symptoms resembling unsupported foliar diseases (`alternaria_leaf`, `anthracnose_leaf`, `bacterial_blight_leaf`, `cercospora_leaf`) $\rightarrow$ Immediate routing to expert review with explanatory notice.
6. **Calibration Transparency:** Ridge margins and XGBoost scores will be displayed clearly as model decision scores, not overconfident posterior probabilities.

---

## 5. Dataset Split & Verification Manifests

The deduplicated leaf dataset consists of 1,178 unique images partitioned strictly by specimen group:
- **Train Split (70%):** 825 images (`reports/leaf_train_manifest.csv`)
  - `healthy_leaf`: 293
  - `aphid_infestation`: 129
  - `leaf_cutting_bee_damage`: 403
- **Validation Split (15%):** 177 images (`reports/leaf_val_manifest.csv`)
  - `healthy_leaf`: 63
  - `aphid_infestation`: 28
  - `leaf_cutting_bee_damage`: 86
- **Test Split (15%):** 176 images (`reports/leaf_test_manifest.csv`)
  - `healthy_leaf`: 62
  - `aphid_infestation`: 27
  - `leaf_cutting_bee_damage`: 87

---

## 6. Execution Plan & Next Steps (Upon Approval)

1. **Step 1 — Feature Extraction Script:** Generate 1280-d MobileNetV2 GAP embeddings for the 1,178 leaf images and save as `leaf_features_train.npy`, `leaf_features_val.npy`, `leaf_features_test.npy`.
2. **Step 2 — Model Training:** Fit XGBoost and Ridge on `train`, evaluate on `val` and `test`, and compute accuracy, macro F1, precision, recall, and confusion matrix.
3. **Step 3 — Artifact Serialization:** Save to `ai-service/models/leaf/`.
4. **Step 4 — Inference Service Integration:** Add `PomegranateLeafPredictor` alongside `PomegranatePredictor`, exposing `organ` routing in `POST /api/v1/predict?organ=LEAF` and `POST /api/v1/predict?organ=FRUIT`.
5. **Step 5 — Backend & UI Integration:** Update Spring Boot and React frontend to display organ-aware diagnostic cards and ICAR-NRCP leaf advisories.

> [!IMPORTANT]
> **Stop Condition Adherence:** No training or deployment of the leaf model will be initiated until the user reviews and explicitly approves this audit and implementation plan.

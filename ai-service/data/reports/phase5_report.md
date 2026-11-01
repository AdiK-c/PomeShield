# Phase 5 Technical Report: Uncertainty, Model Disagreement, Explainability & Severity Feasibility
## Pomegranate Crop Disease Detection and Intelligent Advisory System

---

### 1. Executive Summary

Phase 5 introduces trustworthiness, interpretability, and fault tolerance to the AI pipeline. Rather than outputting unvetted predictions, the system couples **Model A (XGBoost)** and **Model B (Ridge Classifier Pipeline)** through an automated **Prediction Policy & Decision Engine**, generates **Grad-CAM visual activation heatmaps**, provides **linear margin feature attributions**, and establishes an **honest severity estimation contract** that withholds severity calculations until ground-truth annotations are available.

```text
==================================================================================
PHASE 5 VERIFICATION SNAPSHOT:
----------------------------------------------------------------------------------
[x] Decision Engine & Prediction Policy:  Implemented (ai-service/src/prediction/decision_engine.py)
[x] Unified Inference Service:            Implemented (ai-service/src/prediction/inference_service.py)
[x] Grad-CAM CNN Feature Explainer:       Implemented (ai-service/src/explainability/gradcam.py)
[x] Ridge/XGBoost Feature Importance:     Implemented (ai-service/src/explainability/feature_importance.py)
[x] Severity Feasibility Architecture:    Implemented (ai-service/src/severity/severity_interface.py)
[x] Demonstration Script:                 Verified (ai-service/scripts/demonstrate_inference.py)
[x] Automated Test Suite:                 35 / 35 PASSED (100% Green across Phases 2-5)
==================================================================================
```

---

### 2. Prediction Policy & Decision Engine

The `DecisionEngine` evaluates both models against input validity, classifier agreement, and quantitative uncertainty metrics.

#### 2.1 Decision Status Outcomes
- **`PREDICTION_ACCEPTED`:** Models agree, top confidence $P_{\max} \ge 0.70$, predictive entropy $H(P) \le 1.50$ bits, and Ridge margin gap $\ge 0.10$.
- **`REVIEW_REQUIRED`:** Models disagree, or confidence/entropy/margins fail safety criteria. The scan is safely routed to an agricultural extension officer.
- **`INVALID_INPUT`:** Input image is corrupt, unreadable, non-finite, or completely uniform/blank.
- **`MODEL_ERROR`:** Output vectors contain NaN/Inf or violate probability axioms ($\sum p_i \ne 1.0$).

#### 2.2 Demonstration Scenario Results
Demonstrated on holdout samples via [`ai-service/scripts/demonstrate_inference.py`](../../../ai-service/scripts/demonstrate_inference.py):

| Scenario | Sample Image | True Class | XGBoost Prediction | Ridge Prediction | Agreement | Decision Status | Triggered Policy / Diagnostic Note |
| :--- | :--- | :--- | :--- | :--- | :---: | :---: | :--- |
| **1. High-Confidence Agreement** | `IMG_20230813_152055_1.jpg` | **cercospora** | cercospora (78.9%) | cercospora (score: 1.15) | `True` | **`PREDICTION_ACCEPTED`** | All criteria met; final class = `cercospora`. Grad-CAM generated. |
| **2. Marginal-Confidence Agreement**| `IMG_20230813_151714_1.jpg` | **alternaria** | alternaria (68.4%) | alternaria (score: 1.12) | `True` | **`REVIEW_REQUIRED`** | XGBoost confidence 68.4% is below 70.0% threshold; entropy 1.533 > 1.50 bits. |
| **3. Model Disagreement** | `IMG_20230813_151558.jpg` | **anthracnose** | *cercospora* (65.4%)| anthracnose (score: 0.98) | `False` | **`REVIEW_REQUIRED`** | Models diverged; withheld to prevent misinforming farmer. |
| **4. Invalid Input Guard** | Synthetic Blank Array | N/A | None | None | `False` | **`INVALID_INPUT`** | Array standard deviation $< 1.0$ (blank image guard triggered). |

---

### 3. Separation of Probability Distributions and Decision Margins

In strict compliance with statistical guidelines:
- **XGBoost Softmax Probabilities:** Bounded in $[0.0, 1.0]$, summing to $1.0000 \pm 10^{-4}$. Predictive entropy is computed as $H(P) = -\sum p_i \log_2(p_i)$.
- **Ridge Decision Scores:** Linear margins from the fitted analytical hyperplane $d_c(z) = \tilde{z} W_c^* + b_c$.
- **Heuristic Mapping:** When normalized margins are rendered for exploratory visualization, they are explicitly designated:<br>
  `"Uncalibrated temperature-scaled softmax (T=2.0); NOT a true probability."`
- The system **never blends** or averages incompatible scores into a fabricated single probability.

---

### 4. Explainable AI: Grad-CAM and Feature Contributions

#### 4.1 Grad-CAM Reconnection to MobileNetV2
- **Layer Targeted:** `out_relu` (the final convolutional activation tensor, shape $7 \times 7 \times 1280$).
- **Analytical Gradient Formulation:** Because the downstream classifier and scaler form a linear mapping $S_c(z) = \sum_d W_{c, d} \left(\frac{z_d - \mu_d}{\sigma_d}\right) + b_c$, the channel weights are computed analytically as $\alpha_d^c = \frac{W_{c, d}}{\sigma_d}$.
- **Map Resolution:** Rectified $7 \times 7$ activations are bilinearly upsampled to $224 \times 224$, min-max normalized to $[0, 1]$, and blended with a `JET` colormap over the original image at $\alpha = 0.40$.
- **Output Artifact:** Successfully verified and exported to [`ai-service/data/reports/demonstration_gradcam.png`](../../../ai-service/data/reports/demonstration_gradcam.png).

#### 4.2 Linear Feature Contributions (Ridge)
Decomposes the total margin $S_c = b_c + \sum_d W_{c, d} \cdot \tilde{z}_d$ into top-5 positive and top-5 negative contributing feature dimensions.

> [!WARNING]
> **Biological Limitation Notice:**<br>
> Feature dimensions ($0$–$1279$) represent abstract continuous channels in the ImageNet-pretrained latent space. They do **NOT** map one-to-one to individual botanical symptoms (e.g., chlorotic halos or fruit cracking). High feature activation indicates statistical alignment with the decision hyperplane, not causal pathology.

---

### 5. Severity Estimation Feasibility Assessment

1. **Active Dataset Inspection:**<br>
   The active fruit dataset contains 20 real-farm images with categorical disease labels. It contains **zero pixel-level lesion masks**, zero polygon boundary annotations, and zero clinical severity stage scores.
2. **Scientific Fabrication Prohibition:**<br>
   Classifier confidence represents model certainty in class identity, **NOT** the percentage of diseased tissue. Inferring severity percentage from classification probabilities without mask ground truth is scientifically invalid.
3. **Architecture Implementation:**<br>
   Implemented [`ai-service/src/severity/severity_interface.py`](../../../ai-service/src/severity/severity_interface.py):
   - Returns `SEVERITY_UNAVAILABLE` for disease classes with complete diagnostic rationale.
   - Returns `SEVERITY_ESTIMATED` with `0.0%` affected area for verified Healthy fruit.
   - Bundles the formal specification of required annotations ($M_{\text{tissue}}$, $M_{\text{lesion}}$, ICAR-NRCP clinical scale) for future data curation.

---

### 6. Automated Testing Regression Suite (35 / 35 Tests Passing)

```powershell
python -m pytest ai-service/tests/ -v
```

```text
============================= test session starts =============================
platform win32 -- Python 3.14.0, pytest-9.1.1, pluggy-1.6.0 -- C:\Python314\python.exe
cachedir: .pytest_cache
rootdir: .

ai-service/tests/test_dataset_pipeline.py::test_manifest_files_exist PASSED [  2%]
ai-service/tests/test_dataset_pipeline.py::test_manifest_image_paths_exist_on_disk PASSED [  5%]
ai-service/tests/test_dataset_pipeline.py::test_zero_data_leakage_across_splits PASSED [  8%]
ai-service/tests/test_dataset_pipeline.py::test_preprocessed_images_shape_and_color_mode PASSED [ 11%]
ai-service/tests/test_dataset_pipeline.py::test_validation_and_test_unaugmented PASSED [ 14%]
ai-service/tests/test_dataset_pipeline.py::test_quality_reports_generated PASSED [ 17%]
ai-service/tests/test_feature_extraction.py::test_feature_files_and_metadata_exist PASSED [ 20%]
ai-service/tests/test_feature_extraction.py::test_feature_matrix_shapes_and_2d PASSED [ 22%]
ai-service/tests/test_feature_extraction.py::test_finite_values_no_nans_or_infs PASSED [ 25%]
ai-service/tests/test_feature_extraction.py::test_metadata_row_count_equals_feature_row_count PASSED [ 28%]
ai-service/tests/test_feature_extraction.py::test_labels_and_classes_conform_to_taxonomy PASSED [ 31%]
ai-service/tests/test_feature_extraction.py::test_zero_leakage_across_feature_partitions PASSED [ 34%]
ai-service/tests/test_feature_extraction.py::test_validation_and_test_unaugmented PASSED [ 37%]
ai-service/tests/test_feature_extraction.py::test_feature_extraction_determinism PASSED [ 40%]
ai-service/tests/test_model_training.py::test_feature_metadata_alignment PASSED [ 42%]
ai-service/tests/test_model_training.py::test_consistent_label_encoding_across_models PASSED [ 45%]
ai-service/tests/test_model_training.py::test_model_fit_on_valid_small_fixture PASSED [ 48%]
ai-service/tests/test_model_training.py::test_prediction_output_shape_and_valid_class_labels PASSED [ 51%]
ai-service/tests/test_model_training.py::test_metric_computation_against_known_fixture PASSED [ 54%]
ai-service/tests/test_model_training.py::test_saved_and_reloaded_models_produce_same_predictions PASSED [ 57%]
ai-service/tests/test_model_training.py::test_no_training_on_validation_or_test_rows PASSED [ 60%]
ai-service/tests/test_model_training.py::test_no_duplicate_original_image_hashes_crossing_splits PASSED [ 62%]
ai-service/tests/test_model_training.py::test_error_handling_on_missing_files_or_dependencies PASSED [ 65%]
ai-service/tests/test_model_training.py::test_reports_generation_and_small_dataset_caveats PASSED [ 68%]
ai-service/tests/test_prediction_engine.py::test_model_agreement_and_disagreement PASSED [ 71%]
ai-service/tests/test_prediction_engine.py::test_invalid_images_and_malformed_arrays PASSED [ 74%]
ai-service/tests/test_prediction_engine.py::test_non_finite_scores_and_invalid_probabilities PASSED [ 77%]
ai-service/tests/test_prediction_engine.py::test_correct_separation_of_probabilities_and_margins PASSED [ 80%]
ai-service/tests/test_prediction_engine.py::test_abstention_behavior PASSED [ 82%]
ai-service/tests/test_prediction_engine.py::test_threshold_configuration_consistency PASSED [ 85%]
ai-service/tests/test_prediction_engine.py::test_prediction_schema_completeness PASSED [ 88%]
ai-service/tests/test_prediction_engine.py::test_inference_determinism PASSED [ 91%]
ai-service/tests/test_prediction_engine.py::test_missing_model_files_handling PASSED [ 94%]
ai-service/tests/test_prediction_engine.py::test_severity_unavailable_when_annotations_absent PASSED [ 97%]
ai-service/tests/test_prediction_engine.py::test_explainability_outputs_finite_and_shaped PASSED [100%]

====================== 35 passed, 49 warnings in 25.25s =======================
```

---

### 7. Verification and Demonstration Commands

```powershell
# 1. Run inference demonstration across all four decision scenarios
python ai-service/scripts/demonstrate_inference.py

# 2. Run Phase 5 specific tests (11 tests)
pytest ai-service/tests/test_prediction_engine.py -v

# 3. Run full multi-phase regression test suite (35 tests)
pytest ai-service/tests/ -v
```

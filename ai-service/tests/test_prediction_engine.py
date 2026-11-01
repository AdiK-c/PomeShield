"""
test_prediction_engine.py
-------------------------
Automated quality checks for Phase 5:
Uncertainty Quantification, Model Disagreement, Explainability & Severity Feasibility.

Validates:
1. Model agreement vs. disagreement policy behavior.
2. Invalid images and malformed input array guards.
3. Non-finite scores and invalid probability distributions handling.
4. Correct separation of XGBoost probabilities and Ridge decision margins.
5. Abstention behavior under low confidence, high entropy, or narrow margin gaps.
6. Threshold configuration changing decisions consistently.
7. Prediction schema completeness and safety advisory mandate.
8. Determinism: identical image yields identical predictions and scores.
9. Missing model files or invalid directory error handling.
10. Severity estimator returning SEVERITY_UNAVAILABLE when annotations are absent.
11. Explainability outputs (Ridge linear contributions, XGBoost tree gain, Grad-CAM heatmaps)
    being finite, bounded, and correctly shaped.
"""

import os
import json
import pytest
from pathlib import Path

import numpy as np
import pandas as pd
from PIL import Image

import joblib
import sys

BASE_DIR = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(BASE_DIR))
MANIFESTS_DIR = BASE_DIR / "data" / "manifests"
MODELS_DIR = BASE_DIR / "models" / "fruit"

from src.prediction.decision_engine import (
    DecisionEngine,
    ThresholdPolicy,
    DecisionStatus,
    DecisionResult
)
from src.prediction.inference_service import PomegranatePredictor
from src.severity.severity_interface import (
    SeverityStatus,
    DefaultSeverityEstimator,
    SeverityResult
)
from src.explainability.feature_importance import (
    RidgeFeatureExplainer,
    XGBoostFeatureExplainer
)
from src.explainability.gradcam import GradCAMExplainer

CLASSES = ['alternaria', 'anthracnose', 'bacterial_blight', 'cercospora', 'healthy']


# ---------------------------------------------------------------------------
# 1. Model Agreement and Disagreement Tests
# ---------------------------------------------------------------------------
def test_model_agreement_and_disagreement():
    engine = DecisionEngine(ThresholdPolicy(min_xgb_confidence=0.50, require_agreement=True))

    # Case A: Agreement
    probs_agree = np.array([0.80, 0.05, 0.05, 0.05, 0.05])
    scores_agree = np.array([2.5, 0.1, -0.5, 0.2, -1.0])
    res_agree = engine.evaluate(
        xgb_predicted_class="alternaria",
        xgb_probabilities=probs_agree,
        ridge_predicted_class="alternaria",
        ridge_decision_scores=scores_agree,
        classes=CLASSES
    )
    assert res_agree.models_agreed is True
    assert res_agree.decision_status == DecisionStatus.PREDICTION_ACCEPTED.value
    assert res_agree.final_class == "alternaria"

    # Case B: Disagreement
    scores_disagree = np.array([0.1, 2.5, -0.5, 0.2, -1.0])  # Ridge top is anthracnose
    res_disagree = engine.evaluate(
        xgb_predicted_class="alternaria",
        xgb_probabilities=probs_agree,
        ridge_predicted_class="anthracnose",
        ridge_decision_scores=scores_disagree,
        classes=CLASSES
    )
    assert res_disagree.models_agreed is False
    assert res_disagree.decision_status == DecisionStatus.REVIEW_REQUIRED.value
    assert res_disagree.accepted is False
    assert res_disagree.final_class is None
    assert any("Model Disagreement" in r for r in res_disagree.rejection_reasons)


# ---------------------------------------------------------------------------
# 2. Invalid Images and Malformed Arrays
# ---------------------------------------------------------------------------
def test_invalid_images_and_malformed_arrays():
    predictor = PomegranatePredictor(base_dir=BASE_DIR, enable_gradcam=False)

    # Non-existent file
    res_missing = predictor.predict("non_existent_image_path_12345.jpg")
    assert res_missing["decision"]["decision_status"] == DecisionStatus.INVALID_INPUT.value
    assert res_missing["decision"]["accepted"] is False

    # Completely uniform / blank array (std < 1.0)
    blank_arr = np.ones((224, 224, 3), dtype=np.uint8) * 128
    res_blank = predictor.predict(blank_arr)
    assert res_blank["decision"]["decision_status"] == DecisionStatus.INVALID_INPUT.value
    assert any("blank" in r for r in res_blank["decision"]["rejection_reasons"])

    # 1D malformed array
    malformed_1d = np.array([1, 2, 3], dtype=np.float32)
    res_1d = predictor.predict(malformed_1d)
    assert res_1d["decision"]["decision_status"] == DecisionStatus.INVALID_INPUT.value


# ---------------------------------------------------------------------------
# 3. Non-Finite Scores and Invalid Probability Distributions
# ---------------------------------------------------------------------------
def test_non_finite_scores_and_invalid_probabilities():
    engine = DecisionEngine()

    # Probabilities contain NaN
    probs_nan = np.array([np.nan, 0.2, 0.2, 0.2, 0.4])
    scores = np.array([1.0, 0.0, 0.0, 0.0, 0.0])
    res_nan = engine.evaluate("healthy", probs_nan, "healthy", scores, CLASSES)
    assert res_nan.decision_status == DecisionStatus.MODEL_ERROR.value
    assert any("Non-finite" in r for r in res_nan.rejection_reasons)

    # Probabilities do not sum to 1.0
    probs_bad_sum = np.array([0.2, 0.2, 0.2, 0.2, 0.1])  # Sums to 0.9
    res_bad_sum = engine.evaluate("healthy", probs_bad_sum, "healthy", scores, CLASSES)
    assert res_bad_sum.decision_status == DecisionStatus.MODEL_ERROR.value
    assert any("sum" in r for r in res_bad_sum.rejection_reasons)

    # Ridge margins contain Inf
    probs_ok = np.array([0.6, 0.1, 0.1, 0.1, 0.1])
    scores_inf = np.array([np.inf, 1.0, 0.0, -1.0, 0.5])
    res_inf = engine.evaluate("alternaria", probs_ok, "alternaria", scores_inf, CLASSES)
    assert res_inf.decision_status == DecisionStatus.MODEL_ERROR.value


# ---------------------------------------------------------------------------
# 4. Correct Separation of XGBoost Probabilities and Ridge Margins
# ---------------------------------------------------------------------------
def test_correct_separation_of_probabilities_and_margins():
    engine = DecisionEngine()
    probs = np.array([0.75, 0.10, 0.05, 0.05, 0.05])
    # Ridge margins are unbounded linear values (can be negative or > 1)
    margins = np.array([3.45, -1.20, 0.85, -0.40, -2.10])

    res = engine.evaluate("alternaria", probs, "alternaria", margins, CLASSES)
    diag = res.diagnostics

    assert "xgb_probabilities_by_class" in diag
    assert "ridge_decision_scores_by_class" in diag

    # Verify XGBoost probabilities are strictly in [0, 1]
    xgb_vals = list(diag["xgb_probabilities_by_class"].values())
    assert all(0.0 <= p <= 1.0 for p in xgb_vals)
    assert pytest.approx(sum(xgb_vals), abs=1e-3) == 1.0

    # Verify Ridge scores are NOT called probabilities and contain raw negative values
    ridge_vals = list(diag["ridge_decision_scores_by_class"].values())
    assert any(m < 0.0 for m in ridge_vals)
    assert any(m > 1.0 for m in ridge_vals)
    assert "ridge_heuristic_note" in diag
    assert "NOT a true probability" in diag["ridge_heuristic_note"]


# ---------------------------------------------------------------------------
# 5. Abstention Behavior Under Uncertainty
# ---------------------------------------------------------------------------
def test_abstention_behavior():
    policy = ThresholdPolicy(min_xgb_confidence=0.75, max_entropy=1.20, min_ridge_margin_gap=0.20)
    engine = DecisionEngine(policy)

    # Low confidence case (conf = 0.60 < 0.75)
    probs_low_conf = np.array([0.60, 0.20, 0.10, 0.05, 0.05])
    scores = np.array([2.0, 1.0, 0.5, 0.0, -1.0])
    res_low = engine.evaluate("alternaria", probs_low_conf, "alternaria", scores, CLASSES)
    assert res_low.decision_status == DecisionStatus.REVIEW_REQUIRED.value
    assert any("Low XGBoost Confidence" in r for r in res_low.rejection_reasons)

    # High entropy case (uniform distribution over 5 classes, entropy = log2(5) ~= 2.32 bits > 1.20)
    probs_uniform = np.array([0.20, 0.20, 0.20, 0.20, 0.20])
    res_entropy = engine.evaluate("alternaria", probs_uniform, "alternaria", scores, CLASSES)
    assert res_entropy.decision_status == DecisionStatus.REVIEW_REQUIRED.value
    assert any("High Predictive Entropy" in r for r in res_entropy.rejection_reasons)

    # Narrow margin gap case (top score 1.05, runner up 1.00 -> gap 0.05 < 0.20)
    probs_high = np.array([0.90, 0.03, 0.03, 0.02, 0.02])
    scores_narrow = np.array([1.05, 1.00, 0.2, 0.1, -0.5])
    res_narrow = engine.evaluate("alternaria", probs_high, "alternaria", scores_narrow, CLASSES)
    assert res_narrow.decision_status == DecisionStatus.REVIEW_REQUIRED.value
    assert any("Narrow Ridge Margin Gap" in r for r in res_narrow.rejection_reasons)


# ---------------------------------------------------------------------------
# 6. Threshold Configuration Changes Decision Consistently
# ---------------------------------------------------------------------------
def test_threshold_configuration_consistency():
    probs = np.array([0.68, 0.12, 0.10, 0.05, 0.05])
    scores = np.array([2.0, 1.0, 0.2, 0.1, -0.5])

    # Lenient policy: min_xgb_confidence = 0.60 -> Accepted
    lenient_policy = ThresholdPolicy(min_xgb_confidence=0.60, max_entropy=2.0)
    engine_lenient = DecisionEngine(lenient_policy)
    res_lenient = engine_lenient.evaluate("alternaria", probs, "alternaria", scores, CLASSES)
    assert res_lenient.decision_status == DecisionStatus.PREDICTION_ACCEPTED.value

    # Strict policy: min_xgb_confidence = 0.80 -> Rejected
    strict_policy = ThresholdPolicy(min_xgb_confidence=0.80, max_entropy=2.0)
    engine_strict = DecisionEngine(strict_policy)
    res_strict = engine_strict.evaluate("alternaria", probs, "alternaria", scores, CLASSES)
    assert res_strict.decision_status == DecisionStatus.REVIEW_REQUIRED.value

    # Relax agreement requirement
    scores_disagree = np.array([1.0, 2.0, 0.2, 0.1, -0.5])  # Ridge picks anthracnose
    disagree_strict = DecisionEngine(ThresholdPolicy(require_agreement=True, min_xgb_confidence=0.5, max_entropy=2.0))
    assert disagree_strict.evaluate("alternaria", probs, "anthracnose", scores_disagree, CLASSES).accepted is False

    disagree_lenient = DecisionEngine(ThresholdPolicy(require_agreement=False, min_xgb_confidence=0.5, max_entropy=2.0))
    assert disagree_lenient.evaluate("alternaria", probs, "anthracnose", scores_disagree, CLASSES).accepted is True


# ---------------------------------------------------------------------------
# 7. Prediction Schema Completeness and Safety Mandate
# ---------------------------------------------------------------------------
def test_prediction_schema_completeness():
    predictor = PomegranatePredictor(base_dir=BASE_DIR, enable_gradcam=False)
    manifest = pd.read_csv(MANIFESTS_DIR / "fruit_test_manifest.csv")
    sample_path = manifest.iloc[0]['file_path']

    res = predictor.predict(sample_path)

    # Core top-level keys
    assert "decision" in res
    assert "severity" in res
    assert "explainability" in res
    assert "latency_ms" in res

    dec = res["decision"]
    assert "decision_status" in dec
    assert "accepted" in dec
    assert "models_agreed" in dec
    assert "final_class" in dec
    assert "xgb_prediction" in dec
    assert "xgb_confidence" in dec
    assert "xgb_entropy_bits" in dec
    assert "ridge_prediction" in dec
    assert "ridge_top_score" in dec
    assert "ridge_margin_gap" in dec
    assert "safety_advisory_warning" in dec
    assert "thresholds_applied" in dec
    assert "SAFETY MANDATE" in dec["safety_advisory_warning"]


# ---------------------------------------------------------------------------
# 8. Deterministic Behavior With Fixed Artifacts
# ---------------------------------------------------------------------------
def test_inference_determinism():
    predictor = PomegranatePredictor(base_dir=BASE_DIR, enable_gradcam=False)
    manifest = pd.read_csv(MANIFESTS_DIR / "fruit_test_manifest.csv")
    sample_path = manifest.iloc[0]['file_path']

    res1 = predictor.predict(sample_path)
    res2 = predictor.predict(sample_path)

    assert res1["decision"]["decision_status"] == res2["decision"]["decision_status"]
    assert res1["decision"]["xgb_confidence"] == res2["decision"]["xgb_confidence"]
    assert res1["decision"]["ridge_top_score"] == res2["decision"]["ridge_top_score"]
    assert res1["decision"]["models_agreed"] == res2["decision"]["models_agreed"]


# ---------------------------------------------------------------------------
# 9. Missing Model Files Error Handling
# ---------------------------------------------------------------------------
def test_missing_model_files_handling():
    with pytest.raises(FileNotFoundError):
        PomegranatePredictor(base_dir=Path("non_existent_project_directory_xyz"))


# ---------------------------------------------------------------------------
# 10. Severity Unavailable Behavior
# ---------------------------------------------------------------------------
def test_severity_unavailable_when_annotations_absent():
    estimator = DefaultSeverityEstimator()
    dummy_img = np.ones((224, 224, 3), dtype=np.uint8) * 100

    # Disease class: must return SEVERITY_UNAVAILABLE
    res_disease = estimator.estimate_severity(dummy_img, "bacterial_blight")
    assert res_disease.status == SeverityStatus.SEVERITY_UNAVAILABLE.value
    assert res_disease.is_estimated is False
    assert res_disease.affected_area_percentage is None
    assert len(res_disease.required_annotations) >= 3

    # Healthy class: 0% affected area by definition
    res_healthy = estimator.estimate_severity(dummy_img, "healthy")
    assert res_healthy.status == SeverityStatus.SEVERITY_ESTIMATED.value
    assert res_healthy.affected_area_percentage == 0.0


# ---------------------------------------------------------------------------
# 11. Explainability Outputs Bounded, Finite, and Correctly Shaped
# ---------------------------------------------------------------------------
def test_explainability_outputs_finite_and_shaped():
    predictor = PomegranatePredictor(base_dir=BASE_DIR, enable_gradcam=True)
    manifest = pd.read_csv(MANIFESTS_DIR / "fruit_test_manifest.csv")
    sample_path = manifest.iloc[0]['file_path']

    res = predictor.predict(sample_path, include_gradcam=True)
    exp = res["explainability"]

    # Ridge linear feature contributions
    ridge_exp = exp["ridge_linear_contributions"]
    assert "top_positive_features" in ridge_exp
    assert "top_negative_features" in ridge_exp
    assert len(ridge_exp["top_positive_features"]) == 5
    assert "biological_limitation_warning" in ridge_exp

    # XGBoost feature importance
    xgb_exp = exp["xgb_feature_importance"]
    assert "top_sample_features" in xgb_exp

    # Grad-CAM Heatmap
    gradcam_info = exp["gradcam"]
    assert gradcam_info is not None
    assert gradcam_info["heatmap_shape"] == [224, 224]
    assert gradcam_info["is_valid"] is True
    assert np.isfinite(gradcam_info["diagnostics"]["mean_intensity"])

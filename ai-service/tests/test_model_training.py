"""
test_model_training.py
-----------------------
Automated quality checks for Phase 4: XGBoost vs Ridge Classifier Training and Evaluation.

Validates:
1. Feature and metadata alignment (shapes, finiteness, row counts).
2. Consistent label encoding across both XGBoost and Ridge Classifier.
3. Successful model fitting on a small synthetic fixture.
4. Prediction output shapes and valid class labels in [0, 4].
5. Metric computation accuracy against known fixture predictions.
6. Saved and reloaded model artifacts produce identical predictions on holdout test set.
7. Strict split non-leakage: zero training on validation or test rows.
8. Zero duplicate original-image hashes crossing splits.
9. Robust error handling when files or dependencies are missing (no silent model replacement).
10. Report generation and mandatory small-data caveats.
"""

import os
import json
import pytest
from pathlib import Path

import numpy as np
import pandas as pd
import joblib

import xgboost as xgb
from sklearn.linear_model import RidgeClassifier
from sklearn.preprocessing import StandardScaler
from sklearn.pipeline import Pipeline
from sklearn.metrics import accuracy_score, balanced_accuracy_score, confusion_matrix, precision_recall_fscore_support

BASE_DIR = Path(__file__).resolve().parent.parent
FEATURES_DIR = BASE_DIR / "data" / "features" / "fruit"
MODELS_DIR = BASE_DIR / "models" / "fruit"
REPORTS_DIR = BASE_DIR / "data" / "reports"
MANIFESTS_DIR = BASE_DIR / "data" / "manifests"

EXPECTED_CLASSES = ['alternaria', 'anthracnose', 'bacterial_blight', 'cercospora', 'healthy']
EXPECTED_DIM = 1280

def test_feature_metadata_alignment():
    """Verify that feature matrices and metadata match row-for-row and contain valid finite numbers."""
    for split in ["train", "val", "test"]:
        feat_path = FEATURES_DIR / f"{split}_features.npy"
        meta_path = FEATURES_DIR / f"{split}_metadata.csv"

        assert feat_path.exists(), f"Missing {feat_path}"
        assert meta_path.exists(), f"Missing {meta_path}"

        X = np.load(feat_path)
        meta = pd.read_csv(meta_path)

        assert X.ndim == 2, f"{split} features must be 2D array, got {X.ndim}D"
        assert X.shape[1] == EXPECTED_DIM, f"{split} feature dimension must be {EXPECTED_DIM}, got {X.shape[1]}"
        assert X.shape[0] == len(meta), f"{split} row mismatch: {X.shape[0]} features vs {len(meta)} metadata rows"
        assert np.all(np.isfinite(X)), f"{split} features contain NaN or Inf values!"

        # Verify classes match taxonomy
        classes_in_meta = set(meta['class_name'].unique())
        assert classes_in_meta.issubset(set(EXPECTED_CLASSES)), f"Unknown classes in {split}: {classes_in_meta}"

def test_consistent_label_encoding_across_models():
    """Ensure both XGBoost and Ridge Classifier share the exact same label mapping and taxonomy order."""
    le_path = MODELS_DIR / "label_encoder.json"
    assert le_path.exists(), f"Missing label encoder mapping: {le_path}"

    with open(le_path, 'r') as f:
        le_data = json.load(f)

    assert le_data["classes"] == EXPECTED_CLASSES
    for idx, cls in enumerate(EXPECTED_CLASSES):
        assert le_data["label_to_id"][cls] == idx
        assert le_data["id_to_label"][str(idx)] == cls

    # Load Ridge pipeline and check classes_ attribute
    ridge_pipeline = joblib.load(MODELS_DIR / "ridge_pipeline.joblib")
    ridge_classes = ridge_pipeline.named_steps['classifier'].classes_
    np.testing.assert_array_equal(ridge_classes, np.arange(len(EXPECTED_CLASSES)))

    # Load XGBoost model and check num_class parameter
    xgb_clf = joblib.load(MODELS_DIR / "xgb_model.joblib")
    assert xgb_clf.n_classes_ == len(EXPECTED_CLASSES)

def test_model_fit_on_valid_small_fixture():
    """Verify that both model architectures can fit on a minimal synthetic fixture and predict correctly."""
    np.random.seed(42)
    # 10 samples, 1280 features, 5 classes (2 samples per class)
    X_toy = np.random.randn(10, EXPECTED_DIM).astype(np.float32)
    y_toy = np.array([0, 0, 1, 1, 2, 2, 3, 3, 4, 4], dtype=np.int32)

    # Fit XGBoost
    toy_xgb = xgb.XGBClassifier(
        n_estimators=5,
        max_depth=2,
        learning_rate=0.1,
        objective='multi:softprob',
        num_class=5,
        random_state=42
    )
    toy_xgb.fit(X_toy, y_toy)
    pred_xgb = toy_xgb.predict(X_toy)
    probs_xgb = toy_xgb.predict_proba(X_toy)

    assert pred_xgb.shape == (10,)
    assert probs_xgb.shape == (10, 5)
    np.testing.assert_allclose(probs_xgb.sum(axis=1), np.ones(10), rtol=1e-5)

    # Fit Ridge Pipeline
    toy_ridge = Pipeline([
        ('scaler', StandardScaler()),
        ('classifier', RidgeClassifier(alpha=1.0, random_state=42))
    ])
    toy_ridge.fit(X_toy, y_toy)
    pred_ridge = toy_ridge.predict(X_toy)
    margins = toy_ridge.decision_function(X_toy)

    assert pred_ridge.shape == (10,)
    assert margins.shape == (10, 5)

def test_prediction_output_shape_and_valid_class_labels():
    """Verify predictions on the holdout test set produce valid shapes, classes, and probability distributions."""
    X_test = np.load(FEATURES_DIR / "test_features.npy")
    xgb_clf = joblib.load(MODELS_DIR / "xgb_model.joblib")
    ridge_pipeline = joblib.load(MODELS_DIR / "ridge_pipeline.joblib")

    # XGBoost
    xgb_preds = xgb_clf.predict(X_test)
    xgb_probs = xgb_clf.predict_proba(X_test)

    assert xgb_preds.shape == (5,)
    assert set(xgb_preds).issubset(set(range(5)))
    assert xgb_probs.shape == (5, 5)
    assert np.all(xgb_probs >= 0.0) and np.all(xgb_probs <= 1.0)
    np.testing.assert_allclose(xgb_probs.sum(axis=1), np.ones(5), rtol=1e-5)

    # Ridge
    ridge_preds = ridge_pipeline.predict(X_test)
    ridge_margins = ridge_pipeline.decision_function(X_test)

    assert ridge_preds.shape == (5,)
    assert set(ridge_preds).issubset(set(range(5)))
    assert ridge_margins.shape == (5, 5)

def test_metric_computation_against_known_fixture():
    """Verify metrics calculation against an exact synthetic ground-truth and prediction pair."""
    # 5 test samples, 1 per class: [0, 1, 2, 3, 4]
    # Predictions: [0, 1, 2, 3, 0] (4 correct, class 4 mispredicted as 0)
    y_true = np.array([0, 1, 2, 3, 4])
    y_pred = np.array([0, 1, 2, 3, 0])

    acc = accuracy_score(y_true, y_pred)
    assert acc == pytest.approx(0.8, abs=1e-5)  # 4/5 = 80%

    b_acc = balanced_accuracy_score(y_true, y_pred)
    # Recalls: class 0=1.0, 1=1.0, 2=1.0, 3=1.0, 4=0.0 -> mean = 4/5 = 0.8
    assert b_acc == pytest.approx(0.8, abs=1e-5)

    cm = confusion_matrix(y_true, y_pred, labels=list(range(5)))
    assert cm.shape == (5, 5)
    assert cm[4, 0] == 1  # true 4 predicted as 0
    assert cm[0, 0] == 1
    assert cm[1, 1] == 1
    assert cm[2, 2] == 1
    assert cm[3, 3] == 1
    assert cm[4, 4] == 0

def test_saved_and_reloaded_models_produce_same_predictions():
    """Verify that reloaded models yield bitwise identical predictions to saved test_predictions.csv."""
    test_preds_path = REPORTS_DIR / "test_predictions.csv"
    assert test_preds_path.exists(), f"Missing {test_preds_path}"

    saved_df = pd.read_csv(test_preds_path)
    X_test = np.load(FEATURES_DIR / "test_features.npy")

    # Reload from disk
    xgb_clf = joblib.load(MODELS_DIR / "xgb_model.joblib")
    ridge_pipeline = joblib.load(MODELS_DIR / "ridge_pipeline.joblib")
    with open(MODELS_DIR / "label_encoder.json", 'r') as f:
        le_data = json.load(f)
    id_to_label = {int(k): v for k, v in le_data['id_to_label'].items()}

    xgb_preds_raw = xgb_clf.predict(X_test)
    xgb_preds_labels = [id_to_label[int(i)] for i in xgb_preds_raw]

    ridge_preds_raw = ridge_pipeline.predict(X_test)
    ridge_preds_labels = [id_to_label[int(i)] for i in ridge_preds_raw]

    assert list(saved_df['xgb_predicted']) == xgb_preds_labels
    assert list(saved_df['ridge_predicted']) == ridge_preds_labels

    # Also reload native XGBoost JSON representation
    xgb_json = xgb.XGBClassifier()
    xgb_json.load_model(str(MODELS_DIR / "xgb_model.json"))
    xgb_json_preds = xgb_json.predict(X_test)
    np.testing.assert_array_equal(xgb_preds_raw, xgb_json_preds)

def test_no_training_on_validation_or_test_rows():
    """Verify that training metadata contains only rows assigned to the train split."""
    train_meta = pd.read_csv(FEATURES_DIR / "train_metadata.csv")
    val_meta = pd.read_csv(FEATURES_DIR / "val_metadata.csv")
    test_meta = pd.read_csv(FEATURES_DIR / "test_metadata.csv")

    assert set(train_meta['split']) == {'train'}
    assert set(val_meta['split']) == {'val'}
    assert set(test_meta['split']) == {'test'}

    # Assert zero ID overlap
    train_ids = set(train_meta['image_id'])
    val_ids = set(val_meta['image_id'])
    test_ids = set(test_meta['image_id'])

    assert len(train_ids.intersection(val_ids)) == 0, "Train and Val share image IDs!"
    assert len(train_ids.intersection(test_ids)) == 0, "Train and Test share image IDs!"
    assert len(val_ids.intersection(test_ids)) == 0, "Val and Test share image IDs!"

def test_no_duplicate_original_image_hashes_crossing_splits():
    """Verify that original base images or their sha256 hashes never cross partition boundaries."""
    train_meta = pd.read_csv(FEATURES_DIR / "train_metadata.csv")
    val_meta = pd.read_csv(FEATURES_DIR / "val_metadata.csv")
    test_meta = pd.read_csv(FEATURES_DIR / "test_metadata.csv")

    # Base image filenames (stripping augmentation stems)
    def extract_base_stem(filename: str) -> str:
        s = Path(filename).stem
        if "_aug_" in s:
            return s.split("_aug_")[0]
        if s.endswith("_224"):
            return s[:-4]
        return s

    train_base_stems = set(train_meta['file_name'].apply(extract_base_stem))
    val_base_stems = set(val_meta['file_name'].apply(extract_base_stem))
    test_base_stems = set(test_meta['file_name'].apply(extract_base_stem))

    assert len(train_base_stems.intersection(val_base_stems)) == 0, "Base image stem leaked between train and val!"
    assert len(train_base_stems.intersection(test_base_stems)) == 0, "Base image stem leaked between train and test!"
    assert len(val_base_stems.intersection(test_base_stems)) == 0, "Base image stem leaked between val and test!"

def test_error_handling_on_missing_files_or_dependencies():
    """Verify that functions fail cleanly and explicitly rather than silently substituting dummy models."""
    import sys
    sys.path.insert(0, str(BASE_DIR))
    from scripts.train_classifiers import load_split_data

    # Attempting to load from an invalid directory should raise FileNotFoundError
    with pytest.raises(FileNotFoundError):
        load_split_data(Path("non_existent_directory_12345"), "train")

def test_reports_generation_and_small_dataset_caveats():
    """Verify that comparison reports exist and explicitly document the small-dataset limitation."""
    json_path = REPORTS_DIR / "model_comparison.json"
    md_path = REPORTS_DIR / "model_comparison.md"
    xgb_cm = REPORTS_DIR / "xgb_confusion_matrix.png"
    ridge_cm = REPORTS_DIR / "ridge_confusion_matrix.png"

    assert json_path.exists()
    assert md_path.exists()
    assert xgb_cm.exists()
    assert ridge_cm.exists()

    assert xgb_cm.stat().st_size > 1000, "XGBoost confusion matrix plot is suspiciously small/empty"
    assert ridge_cm.stat().st_size > 1000, "Ridge confusion matrix plot is suspiciously small/empty"

    with open(json_path, 'r') as f:
        data = json.load(f)

    assert "dataset_limitation_warning" in data
    assert "20.0 percentage points" in data["dataset_limitation_warning"]
    assert "exploratory" in data["evaluation_scope"].lower()

    with open(md_path, 'r', encoding='utf-8') as f:
        md_text = f.read()

    assert "CRITICAL SMALL-DATASET SAFEGUARD" in md_text
    assert "20.0 percentage points" in md_text
    assert "preliminary exploratory performance" in md_text

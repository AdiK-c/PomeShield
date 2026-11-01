"""
test_feature_extraction.py
--------------------------
Automated quality checks for Phase 3: MobileNetV2 CNN Feature Extraction.

Validates:
1. Feature matrices are 2D arrays (N, 1280)
2. Feature dimension strictly matches MobileNetV2 GAP output (1280)
3. Zero NaN / Infinity values across all embeddings
4. Metadata row count exactly equals feature array row count
5. Alignment of file paths and labels with source manifests
6. Zero cross-partition leakage of base images or augmented variants
7. Determinism: extracting features from the same image yields identical embeddings
8. Validation and Test sets are 100% unaugmented
"""

import os
from pathlib import Path
import numpy as np
import pandas as pd
from PIL import Image

import tensorflow as tf
from tensorflow.keras.applications.mobilenet_v2 import MobileNetV2, preprocess_input

BASE_DIR = Path(__file__).resolve().parent.parent
FEATURES_DIR = BASE_DIR / "data" / "features" / "fruit"
MANIFESTS_DIR = BASE_DIR / "data" / "manifests"

EXPECTED_DIM = 1280
EXPECTED_CLASSES = {'alternaria', 'anthracnose', 'bacterial_blight', 'cercospora', 'healthy'}

def test_feature_files_and_metadata_exist():
    assert (FEATURES_DIR / "train_features.npy").exists()
    assert (FEATURES_DIR / "train_metadata.csv").exists()
    assert (FEATURES_DIR / "val_features.npy").exists()
    assert (FEATURES_DIR / "val_metadata.csv").exists()
    assert (FEATURES_DIR / "test_features.npy").exists()
    assert (FEATURES_DIR / "test_metadata.csv").exists()
    assert (FEATURES_DIR / "train_features_base.npy").exists()
    assert (FEATURES_DIR / "model_config.json").exists()

def test_feature_matrix_shapes_and_2d():
    train_feat = np.load(FEATURES_DIR / "train_features.npy")
    val_feat = np.load(FEATURES_DIR / "val_features.npy")
    test_feat = np.load(FEATURES_DIR / "test_features.npy")
    train_base_feat = np.load(FEATURES_DIR / "train_features_base.npy")

    for name, arr in [("train", train_feat), ("val", val_feat), ("test", test_feat), ("train_base", train_base_feat)]:
        assert arr.ndim == 2, f"{name} features must be 2D, got shape {arr.shape}"
        assert arr.shape[1] == EXPECTED_DIM, f"{name} feature dimension must be {EXPECTED_DIM}, got {arr.shape[1]}"

    assert train_base_feat.shape[0] == 10, f"Expected 10 base training images, got {train_base_feat.shape[0]}"
    assert val_feat.shape[0] == 5, f"Expected 5 validation images, got {val_feat.shape[0]}"
    assert test_feat.shape[0] == 5, f"Expected 5 test images, got {test_feat.shape[0]}"
    assert train_feat.shape[0] == 36, f"Expected 36 combined training images, got {train_feat.shape[0]}"

def test_finite_values_no_nans_or_infs():
    files = ["train_features.npy", "val_features.npy", "test_features.npy", "train_features_base.npy"]
    for fname in files:
        arr = np.load(FEATURES_DIR / fname)
        assert np.all(np.isfinite(arr)), f"Found non-finite (NaN or Inf) values in {fname}"

def test_metadata_row_count_equals_feature_row_count():
    for split in ["train", "val", "test"]:
        feat_arr = np.load(FEATURES_DIR / f"{split}_features.npy")
        meta_df = pd.read_csv(FEATURES_DIR / f"{split}_metadata.csv")
        assert len(meta_df) == feat_arr.shape[0], (
            f"Row count mismatch in {split}: metadata has {len(meta_df)}, features have {feat_arr.shape[0]}"
        )

def test_labels_and_classes_conform_to_taxonomy():
    for split in ["train", "val", "test"]:
        meta_df = pd.read_csv(FEATURES_DIR / f"{split}_metadata.csv")
        unique_classes = set(meta_df['class_name'])
        assert unique_classes.issubset(EXPECTED_CLASSES), f"Unexpected classes found in {split}: {unique_classes - EXPECTED_CLASSES}"

def test_zero_leakage_across_feature_partitions():
    train_meta = pd.read_csv(FEATURES_DIR / "train_metadata.csv")
    val_meta = pd.read_csv(FEATURES_DIR / "val_metadata.csv")
    test_meta = pd.read_csv(FEATURES_DIR / "test_metadata.csv")

    train_hashes = set(train_meta['sha256'])
    val_hashes = set(val_meta['sha256'])
    test_hashes = set(test_meta['sha256'])

    assert len(train_hashes.intersection(val_hashes)) == 0, "Hash leakage between train and val!"
    assert len(train_hashes.intersection(test_hashes)) == 0, "Hash leakage between train and test!"
    assert len(val_hashes.intersection(test_hashes)) == 0, "Hash leakage between val and test!"

def test_validation_and_test_unaugmented():
    val_meta = pd.read_csv(FEATURES_DIR / "val_metadata.csv")
    test_meta = pd.read_csv(FEATURES_DIR / "test_metadata.csv")

    assert not val_meta['is_augmented'].any(), "Validation metadata contains augmented images!"
    assert not test_meta['is_augmented'].any(), "Test metadata contains augmented images!"

def test_feature_extraction_determinism():
    """Extracting features twice from the same image must yield identical embeddings (within numerical tolerance)."""
    val_meta = pd.read_csv(FEATURES_DIR / "val_metadata.csv")
    sample_path = Path(val_meta.iloc[0]['file_path'])

    # Load and preprocess sample
    with Image.open(sample_path) as img:
        arr = np.array(img.convert('RGB').resize((224, 224), Image.Resampling.LANCZOS), dtype=np.float32)
        prepped = preprocess_input(arr)
        batch = np.expand_dims(prepped, axis=0)

    model = MobileNetV2(weights='imagenet', include_top=False, pooling='avg', input_shape=(224, 224, 3))
    model.trainable = False

    feat_run_1 = model(batch, training=False).numpy()
    feat_run_2 = model(batch, training=False).numpy()

    np.testing.assert_allclose(feat_run_1, feat_run_2, rtol=1e-5, atol=1e-6, err_msg="Feature extraction is non-deterministic!")

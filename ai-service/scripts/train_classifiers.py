"""
train_classifiers.py
--------------------
Phase 4 Implementation:
Trains XGBoost Classifier and Ridge Classifier (with StandardScaler Pipeline)
on pretrained MobileNetV2 1280-dimensional GAP feature embeddings.

Small-Data Safeguards:
- Uses conservative shallow trees (max_depth=2, n_estimators=30) for XGBoost.
- Uses L2-regularized RidgeClassifier with balanced class weights in a Pipeline.
- Scaler is fitted STRICTLY on training split.
- Strict isolation of validation and test splits (never trained on).
- Saves model artifacts, label encoders, and training metadata to ai-service/models/fruit/.
"""

import os
import sys
import time
import json
import argparse
from pathlib import Path

import numpy as np
import pandas as pd
import joblib

import xgboost as xgb
from sklearn.linear_model import RidgeClassifier
from sklearn.preprocessing import StandardScaler, LabelEncoder
from sklearn.pipeline import Pipeline

RANDOM_SEED = 42

def load_split_data(features_dir: Path, split_name: str) -> tuple:
    feat_path = features_dir / f"{split_name}_features.npy"
    meta_path = features_dir / f"{split_name}_metadata.csv"

    if not feat_path.exists() or not meta_path.exists():
        raise FileNotFoundError(f"Missing required feature or metadata file for split: {split_name}")

    X = np.load(feat_path)
    meta = pd.read_csv(meta_path)

    if X.shape[0] != len(meta):
        raise ValueError(f"Mismatch in {split_name}: {X.shape[0]} feature rows vs {len(meta)} metadata rows.")
    if not np.all(np.isfinite(X)):
        raise ValueError(f"Non-finite values detected in {split_name} features!")

    return X, meta

def train_and_save_models(
    base_dir: Path,
    use_augmented: bool = True,
    force: bool = False
):
    features_dir = base_dir / "ai-service" / "data" / "features" / "fruit"
    models_dir = base_dir / "ai-service" / "models" / "fruit"
    models_dir.mkdir(parents=True, exist_ok=True)

    xgb_path = models_dir / "xgb_model.joblib"
    ridge_path = models_dir / "ridge_pipeline.joblib"
    label_encoder_path = models_dir / "label_encoder.json"
    config_path = models_dir / "training_config.json"

    if not force and xgb_path.exists() and ridge_path.exists() and label_encoder_path.exists():
        print(f"[CACHE HIT] Trained models already exist in {models_dir}.")
        print("Use --force to retrain.")
        return True

    print("==================================================================")
    print("  PHASE 4: TRAINING XGBOOST AND RIDGE CLASSIFIERS")
    print(f"  Feature Embeddings Directory: {features_dir}")
    print(f"  Target Models Directory:      {models_dir}")
    print("==================================================================")

    # 1. Load Training and Validation Partitions
    train_split_name = "train" if use_augmented else "train_features_base"
    if not use_augmented:
        # Load unaugmented base train set
        X_train = np.load(features_dir / "train_features_base.npy")
        train_meta = pd.read_csv(features_dir / "train_metadata_base.csv")
    else:
        X_train, train_meta = load_split_data(features_dir, "train")

    X_val, val_meta = load_split_data(features_dir, "val")
    X_test, test_meta = load_split_data(features_dir, "test")

    print(f"Loaded Features:")
    print(f" - Train: {X_train.shape} (Augmented: {use_augmented})")
    print(f" - Val:   {X_val.shape} (Unaugmented benchmark)")
    print(f" - Test:  {X_test.shape} (Unaugmented holdout - NOT used in training)")

    # 2. Label Encoding (Standardized across both models)
    classes = sorted(list(train_meta['class_name'].unique()))
    label_encoder = LabelEncoder()
    label_encoder.fit(classes)

    y_train = label_encoder.transform(train_meta['class_name'])
    y_val = label_encoder.transform(val_meta['class_name'])
    y_test = label_encoder.transform(test_meta['class_name'])

    label_map = {int(idx): str(cls) for idx, cls in enumerate(label_encoder.classes_)}
    inv_label_map = {str(cls): int(idx) for idx, cls in enumerate(label_encoder.classes_)}

    print(f"\nLabel Taxonomy ({len(label_map)} classes):")
    for idx, cls in label_map.items():
        train_cnt = sum(y_train == idx)
        val_cnt = sum(y_val == idx)
        test_cnt = sum(y_test == idx)
        print(f"  [{idx}] {cls:20s} -> Train: {train_cnt:2d}, Val: {val_cnt:2d}, Test: {test_cnt:2d}")

    # 3. Train Model A: XGBoost Classifier
    print("\n--- [Step 1] Training Model A: XGBoost Classifier ---")
    xgb_params = {
        'n_estimators': 30,
        'max_depth': 2,
        'learning_rate': 0.08,
        'subsample': 0.85,
        'colsample_bytree': 0.8,
        'reg_alpha': 0.1,
        'reg_lambda': 1.0,
        'objective': 'multi:softprob',
        'eval_metric': 'mlogloss',
        'num_class': len(classes),
        'random_state': RANDOM_SEED,
        'n_jobs': 2
    }

    t0_xgb = time.time()
    xgb_clf = xgb.XGBClassifier(**xgb_params)
    xgb_clf.fit(X_train, y_train)
    t_train_xgb = time.time() - t0_xgb
    print(f"[OK] XGBoost trained in {t_train_xgb:.3f}s.")

    # 4. Train Model B: Ridge Classifier with Pipeline
    print("\n--- [Step 2] Training Model B: Ridge Classifier Pipeline ---")
    ridge_params = {
        'alpha': 10.0,
        'class_weight': 'balanced',
        'solver': 'auto',
        'random_state': RANDOM_SEED
    }

    ridge_pipeline = Pipeline([
        ('scaler', StandardScaler()),
        ('classifier', RidgeClassifier(**ridge_params))
    ])

    t0_ridge = time.time()
    ridge_pipeline.fit(X_train, y_train)
    t_train_ridge = time.time() - t0_ridge
    print(f"[OK] Ridge Classifier Pipeline trained in {t_train_ridge:.3f}s.")

    # 5. Validation-Set Sanity Check
    val_pred_xgb = xgb_clf.predict(X_val)
    val_pred_ridge = ridge_pipeline.predict(X_val)

    val_acc_xgb = float(np.mean(val_pred_xgb == y_val))
    val_acc_ridge = float(np.mean(val_pred_ridge == y_val))

    print("\nValidation Partition Quick-Check (5 samples):")
    print(f" - XGBoost Validation Accuracy: {val_acc_xgb * 100:.1f}%")
    print(f" - Ridge Validation Accuracy:   {val_acc_ridge * 100:.1f}%")

    # 6. Save Model Artifacts
    print("\n--- [Step 3] Serializing Model Artifacts ---")
    joblib.dump(xgb_clf, xgb_path)
    xgb_clf.save_model(str(models_dir / "xgb_model.json"))
    joblib.dump(ridge_pipeline, ridge_path)

    # Save Label Encoder Mapping
    with open(label_encoder_path, 'w') as f:
        json.dump({
            "classes": list(label_encoder.classes_),
            "label_to_id": inv_label_map,
            "id_to_label": label_map
        }, f, indent=2)

    # Save Training Configuration Metadata
    training_config = {
        "dataset_limitation_note": (
            "Trained on small-scale real-farm pomegranate dataset. "
            f"Original base training images: 10 ({train_meta[~train_meta['is_augmented']]['class_name'].value_counts().to_dict()}). "
            f"Total training representations (with augmentations): {len(X_train)}. "
            "All metrics represent exploratory preliminary baselines."
        ),
        "random_seed": RANDOM_SEED,
        "feature_dimension": int(X_train.shape[1]),
        "train_samples_count": int(X_train.shape[0]),
        "used_augmentations": use_augmented,
        "models": {
            "xgboost": {
                "algorithm": "XGBoost Gradient Boosted Trees",
                "version": xgb.__version__,
                "hyperparameters": xgb_params,
                "training_duration_seconds": round(t_train_xgb, 4),
                "validation_accuracy": val_acc_xgb,
                "artifact_files": ["xgb_model.joblib", "xgb_model.json"]
            },
            "ridge_classifier": {
                "algorithm": "Ridge Classifier (L2 Regularized Least Squares)",
                "pipeline": ["StandardScaler()", "RidgeClassifier()"],
                "hyperparameters": ridge_params,
                "training_duration_seconds": round(t_train_ridge, 4),
                "validation_accuracy": val_acc_ridge,
                "artifact_files": ["ridge_pipeline.joblib"]
            }
        },
        "taxonomy": label_map,
        "training_timestamp": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())
    }

    with open(config_path, 'w') as f:
        json.dump(training_config, f, indent=2)

    print(f"[OK] Saved XGBoost model:        {xgb_path}")
    print(f"[OK] Saved XGBoost native JSON:  {models_dir / 'xgb_model.json'}")
    print(f"[OK] Saved Ridge Pipeline:       {ridge_path}")
    print(f"[OK] Saved Label Mapping:        {label_encoder_path}")
    print(f"[OK] Saved Training Config:      {config_path}")

    print("\n==================================================================")
    print("  PHASE 4: MODEL TRAINING COMPLETED SUCCESSFULLY!")
    print("==================================================================")
    return True

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Train XGBoost and Ridge classifiers on MobileNetV2 embeddings.")
    parser.add_argument("--base_dir", type=str, default=".", help="Project root directory")
    parser.add_argument("--no_aug", action="store_true", help="Train on base unaugmented images only")
    parser.add_argument("--force", action="store_true", help="Force retrain and overwrite cached models")
    args = parser.parse_args()

    project_root = Path(args.base_dir).resolve()
    success = train_and_save_models(
        base_dir=project_root,
        use_augmented=not args.no_aug,
        force=args.force
    )
    sys.exit(0 if success else 1)

"""
train_leaf_model.py
-------------------
Trains separate experimental candidate models for PomeShield's Leaf Health & Pest Track.

Guarantees:
1. Operates solely on audited pomegranate leaf images (healthy_leaf, aphid_infestation, leaf_cutting_bee_damage).
2. Existing fruit models and production artifacts remain completely untouched.
3. Group-aware splits: train (825), val (177), test (176).
4. Feature extraction: MobileNetV2 GAP (1280-d).
5. Hyperparameter search on train; selection on val; test set evaluated strictly once for final reporting.
6. Saves candidates under ai-service/models/leaf/candidate/ without altering production paths.
"""

import os
import sys
import json
import time
import hashlib
from pathlib import Path
from typing import Dict, Any, Tuple

import numpy as np
import pandas as pd
from PIL import Image
import joblib

import tensorflow as tf
from tensorflow.keras.applications.mobilenet_v2 import MobileNetV2, preprocess_input

from sklearn.preprocessing import StandardScaler
from sklearn.linear_model import RidgeClassifier
from sklearn.pipeline import Pipeline
from sklearn.metrics import (
    accuracy_score,
    balanced_accuracy_score,
    precision_recall_fscore_support,
    confusion_matrix
)
import xgboost as xgb

PROJECT_ROOT = Path(__file__).resolve().parents[1]
LEAF_DATA_DIR = Path(os.environ.get("POMESHIELD_LEAF_DATASET", PROJECT_ROOT / "data" / "leaf_dataset"))
REPORTS_DIR = Path(os.environ.get("POMESHIELD_REPORTS_DIR", PROJECT_ROOT / "reports"))
CONF_DIR = REPORTS_DIR / "leaf_confusion_matrices"
CANDIDATE_MODELS_DIR = Path(os.environ.get("POMESHIELD_LEAF_CANDIDATE_MODELS_DIR", PROJECT_ROOT / "ai-service" / "models" / "leaf" / "candidate"))
FEATURES_CACHE_DIR = CANDIDATE_MODELS_DIR / "features"

LABEL_TO_ID = {
    "healthy_leaf": 0,
    "aphid_infestation": 1,
    "leaf_cutting_bee_damage": 2
}
ID_TO_LABEL = {v: k for k, v in LABEL_TO_ID.items()}
CLASSES = ["healthy_leaf", "aphid_infestation", "leaf_cutting_bee_damage"]

def compute_sha256(filepath: Path) -> str:
    h = hashlib.sha256()
    with open(filepath, 'rb') as f:
        while chunk := f.read(65536):
            h.update(chunk)
    return h.hexdigest()

def extract_features_for_split(
    manifest_path: Path,
    extractor: tf.keras.Model,
    split_name: str,
    batch_size: int = 32
) -> Tuple[np.ndarray, np.ndarray, pd.DataFrame]:
    """
    Extract MobileNetV2 GAP features (1280-d) for images listed in manifest using batching.
    Caches features to disk.
    """
    feat_cache = FEATURES_CACHE_DIR / f"leaf_{split_name}_features.npy"
    label_cache = FEATURES_CACHE_DIR / f"leaf_{split_name}_labels.npy"
    meta_cache = FEATURES_CACHE_DIR / f"leaf_{split_name}_meta.csv"

    if feat_cache.exists() and label_cache.exists() and meta_cache.exists():
        print(f"Loading cached {split_name} features from {feat_cache}...", flush=True)
        X = np.load(feat_cache)
        y = np.load(label_cache)
        df = pd.read_csv(meta_cache)
        return X, y, df

    print(f"Extracting features for {split_name} split from {manifest_path}...", flush=True)
    df = pd.read_csv(manifest_path)
    features_list = []
    labels_list = []
    valid_rows = []

    batch_imgs = []
    batch_labels = []
    batch_meta = []

    for idx, row in df.iterrows():
        img_path = LEAF_DATA_DIR / row['canonical_label'] / row['filename']
        if not img_path.exists():
            raise FileNotFoundError(f"Image missing from leaf dataset: {img_path}")

        with Image.open(img_path) as pil_img:
            rgb_img = pil_img.convert("RGB").resize((224, 224), Image.Resampling.LANCZOS)
            img_arr = np.array(rgb_img, dtype=np.float32)

        batch_imgs.append(img_arr)
        batch_labels.append(LABEL_TO_ID[row['canonical_label']])
        batch_meta.append(row)

        if len(batch_imgs) == batch_size or idx == len(df) - 1:
            batch_arr = np.array(batch_imgs, dtype=np.float32)
            preprocessed = preprocess_input(batch_arr)
            feats = extractor(preprocessed, training=False).numpy()
            features_list.extend(feats)
            labels_list.extend(batch_labels)
            valid_rows.extend(batch_meta)
            batch_imgs = []
            batch_labels = []
            batch_meta = []
            print(f"  Processed {len(features_list)} / {len(df)} images...", flush=True)

    X = np.array(features_list, dtype=np.float32)
    y = np.array(labels_list, dtype=np.int32)
    meta_df = pd.DataFrame(valid_rows)

    np.save(feat_cache, X)
    np.save(label_cache, y)
    meta_df.to_csv(meta_cache, index=False)
    print(f"Cached {split_name}: features={X.shape}, labels={y.shape}", flush=True)

    return X, y, meta_df

def tune_ridge_classifier(X_train: np.ndarray, y_train: np.ndarray, X_val: np.ndarray, y_val: np.ndarray):
    """
    Hyperparameter search for Ridge Classifier across alphas and class weights.
    Model selection based strictly on validation macro F1.
    """
    alphas = [0.001, 0.01, 0.1, 1.0, 5.0, 10.0, 25.0, 50.0, 100.0]
    class_weights = [None, 'balanced']

    best_pipe = None
    best_val_f1 = -1.0
    best_params = {}
    search_log = []

    print("\n--- Tuning RidgeClassifier Pipeline ---")
    for cw in class_weights:
        for a in alphas:
            pipe = Pipeline([
                ('scaler', StandardScaler()),
                ('ridge', RidgeClassifier(alpha=a, class_weight=cw, random_state=42))
            ])
            pipe.fit(X_train, y_train)

            val_preds = pipe.predict(X_val)
            val_f1 = precision_recall_fscore_support(y_val, val_preds, average='macro')[2]
            val_acc = accuracy_score(y_val, val_preds)

            search_log.append({
                'alpha': a,
                'class_weight': str(cw),
                'val_acc': val_acc,
                'val_macro_f1': val_f1
            })

            if val_f1 > best_val_f1:
                best_val_f1 = val_f1
                best_pipe = pipe
                best_params = {'alpha': a, 'class_weight': cw}

    print(f"Best Ridge params: {best_params} with Validation Macro F1: {best_val_f1:.4f}")
    return best_pipe, best_params, search_log

def tune_xgboost_classifier(X_train: np.ndarray, y_train: np.ndarray, X_val: np.ndarray, y_val: np.ndarray):
    """
    Hyperparameter search for XGBoost with early stopping on validation loss.
    Model selection based strictly on validation macro F1.
    """
    param_grid = [
        {'max_depth': 2, 'learning_rate': 0.05, 'n_estimators': 50, 'subsample': 0.8, 'colsample_bytree': 0.8},
        {'max_depth': 3, 'learning_rate': 0.05, 'n_estimators': 50, 'subsample': 0.8, 'colsample_bytree': 0.8},
        {'max_depth': 3, 'learning_rate': 0.08, 'n_estimators': 60, 'subsample': 0.85, 'colsample_bytree': 0.85},
        {'max_depth': 4, 'learning_rate': 0.08, 'n_estimators': 60, 'subsample': 0.85, 'colsample_bytree': 0.85},
        {'max_depth': 3, 'learning_rate': 0.12, 'n_estimators': 80, 'subsample': 0.9, 'colsample_bytree': 0.9},
        {'max_depth': 4, 'learning_rate': 0.12, 'n_estimators': 80, 'subsample': 0.9, 'colsample_bytree': 0.9},
    ]

    best_model = None
    best_val_f1 = -1.0
    best_params = {}
    search_log = []

    print("\n--- Tuning XGBoost Classifier ---")
    for params in param_grid:
        model = xgb.XGBClassifier(
            objective='multi:softprob',
            eval_metric='mlogloss',
            num_class=3,
            random_state=42,
            n_jobs=4,
            early_stopping_rounds=10,
            **params
        )
        model.fit(
            X_train, y_train,
            eval_set=[(X_val, y_val)],
            verbose=False
        )

        val_preds = model.predict(X_val)
        val_f1 = precision_recall_fscore_support(y_val, val_preds, average='macro')[2]
        val_acc = accuracy_score(y_val, val_preds)

        search_log.append({
            **params,
            'best_iteration': model.best_iteration,
            'val_acc': val_acc,
            'val_macro_f1': val_f1
        })

        if val_f1 > best_val_f1:
            best_val_f1 = val_f1
            best_model = model
            best_params = params

    print(f"Best XGBoost params: {best_params} with Validation Macro F1: {best_val_f1:.4f}")
    return best_model, best_params, search_log

def compute_metrics(y_true: np.ndarray, y_pred: np.ndarray) -> Dict[str, Any]:
    acc = accuracy_score(y_true, y_pred)
    bal_acc = balanced_accuracy_score(y_true, y_pred)
    macro_p, macro_r, macro_f1, _ = precision_recall_fscore_support(y_true, y_pred, average='macro', zero_division=0)
    per_p, per_r, per_f1, per_s = precision_recall_fscore_support(y_true, y_pred, average=None, zero_division=0)
    cm = confusion_matrix(y_true, y_pred, labels=[0, 1, 2])

    per_class = {}
    for idx, cname in enumerate(CLASSES):
        per_class[cname] = {
            'precision': float(per_p[idx]),
            'recall': float(per_r[idx]),
            'f1_score': float(per_f1[idx]),
            'support': int(per_s[idx])
        }

    return {
        'accuracy': float(acc),
        'balanced_accuracy': float(bal_acc),
        'macro_precision': float(macro_p),
        'macro_recall': float(macro_r),
        'macro_f1': float(macro_f1),
        'per_class': per_class,
        'confusion_matrix': cm.tolist()
    }

def measure_latency_and_size(model: Any, X_sample: np.ndarray, model_path: Path) -> Tuple[float, float]:
    """
    Measure inference latency (ms per sample) and serialized artifact size (MB).
    """
    size_mb = os.path.getsize(model_path) / (1024 * 1024)
    # Warmup
    for _ in range(10):
        _ = model.predict(X_sample[:1])

    # Measure 100 runs
    times = []
    for _ in range(100):
        t0 = time.perf_counter()
        _ = model.predict(X_sample[:1])
        times.append((time.perf_counter() - t0) * 1000.0)

    return float(np.mean(times)), float(size_mb)

def main():
    print("=" * 70)
    print("PomeShield Candidate Leaf Model Training Pipeline")
    print("=" * 70)

    train_manifest = REPORTS_DIR / "leaf_train_manifest.csv"
    if not train_manifest.exists():
        print(
            f"[ERROR] Required leaf manifest not found: {train_manifest}.\n"
            f"Please run scripts/audit_leaf_dataset.py first or set POMESHIELD_REPORTS_DIR.",
            file=sys.stderr,
        )
        sys.exit(1)

    CONF_DIR.mkdir(parents=True, exist_ok=True)
    CANDIDATE_MODELS_DIR.mkdir(parents=True, exist_ok=True)
    FEATURES_CACHE_DIR.mkdir(parents=True, exist_ok=True)

    # 1. Instantiate Feature Extractor
    print("Initializing MobileNetV2 GAP Feature Extractor (ImageNet weights)...")
    extractor = MobileNetV2(
        weights="imagenet",
        include_top=False,
        pooling="avg",
        input_shape=(224, 224, 3)
    )

    # 2. Extract / Load Features
    X_train, y_train, train_df = extract_features_for_split(REPORTS_DIR / "leaf_train_manifest.csv", extractor, "train")
    X_val, y_val, val_df = extract_features_for_split(REPORTS_DIR / "leaf_val_manifest.csv", extractor, "val")
    X_test, y_test, test_df = extract_features_for_split(REPORTS_DIR / "leaf_test_manifest.csv", extractor, "test")

    print(f"\nDataset Splits:")
    print(f"  Train: {X_train.shape[0]} samples")
    print(f"  Val:   {X_val.shape[0]} samples")
    print(f"  Test:  {X_test.shape[0]} samples")

    # 3. Hyperparameter Tuning & Model Fitting
    ridge_model, ridge_params, ridge_log = tune_ridge_classifier(X_train, y_train, X_val, y_val)
    xgb_model, xgb_params, xgb_log = tune_xgboost_classifier(X_train, y_train, X_val, y_val)

    # 4. Save Candidate Artifacts
    ridge_path = CANDIDATE_MODELS_DIR / "leaf_ridge_pipeline.joblib"
    xgb_path = CANDIDATE_MODELS_DIR / "leaf_xgb_model.joblib"
    label_enc_path = CANDIDATE_MODELS_DIR / "leaf_label_encoder.json"

    joblib.dump(ridge_model, ridge_path)
    joblib.dump(xgb_model, xgb_path)

    label_enc_payload = {
        "classes": CLASSES,
        "label_to_id": LABEL_TO_ID,
        "id_to_label": {str(k): v for k, v in ID_TO_LABEL.items()},
        "category_taxonomy": {
            "healthy_leaf": "VEGETATIVE_HEALTH",
            "aphid_infestation": "ENTOMOLOGICAL_PEST",
            "leaf_cutting_bee_damage": "MECHANICAL_BENEFICIAL_INSECT_ACTIVITY"
        },
        "unsupported_leaf_spot_diseases": [
            "alternaria_leaf",
            "anthracnose_leaf",
            "bacterial_blight_leaf",
            "cercospora_leaf"
        ]
    }
    with open(label_enc_path, 'w', encoding='utf-8') as f:
        json.dump(label_enc_payload, f, indent=2)

    # 5. Holdout Test Set Evaluation (STRICTLY ONCE)
    print("\nEvaluating Candidate Models on Test Set (N=176)...")
    ridge_test_preds = ridge_model.predict(X_test)
    xgb_test_preds = xgb_model.predict(X_test)
    xgb_test_probs = xgb_model.predict_proba(X_test)
    ridge_decision_scores = ridge_model.decision_function(X_test)

    ridge_test_metrics = compute_metrics(y_test, ridge_test_preds)
    xgb_test_metrics = compute_metrics(y_test, xgb_test_preds)

    ridge_latency, ridge_size = measure_latency_and_size(ridge_model, X_test, ridge_path)
    xgb_latency, xgb_size = measure_latency_and_size(xgb_model, X_test, xgb_path)

    ridge_test_metrics['latency_ms'] = ridge_latency
    ridge_test_metrics['model_size_mb'] = ridge_size
    xgb_test_metrics['latency_ms'] = xgb_latency
    xgb_test_metrics['model_size_mb'] = xgb_size

    print("\n--- Test Set Performance ---")
    print(f"Candidate A (Ridge Classifier): Accuracy={ridge_test_metrics['accuracy']*100:.2f}%, Macro F1={ridge_test_metrics['macro_f1']:.4f}, Latency={ridge_latency:.3f}ms")
    print(f"Candidate B (XGBoost Classifier): Accuracy={xgb_test_metrics['accuracy']*100:.2f}%, Macro F1={xgb_test_metrics['macro_f1']:.4f}, Latency={xgb_latency:.3f}ms")

    # 6. Save Test Predictions CSV
    pred_rows = []
    for i in range(len(test_df)):
        fname = test_df.iloc[i]['filename']
        true_lbl = test_df.iloc[i]['canonical_label']
        r_pred = ID_TO_LABEL[int(ridge_test_preds[i])]
        x_pred = ID_TO_LABEL[int(xgb_test_preds[i])]
        agreed = (r_pred == x_pred)

        pred_rows.append({
            'filename': fname,
            'true_label': true_lbl,
            'ridge_predicted': r_pred,
            'xgb_predicted': x_pred,
            'models_agreed': agreed,
            'correct_ridge': (r_pred == true_lbl),
            'correct_xgb': (x_pred == true_lbl),
            'xgb_prob_healthy': float(xgb_test_probs[i][0]),
            'xgb_prob_aphid': float(xgb_test_probs[i][1]),
            'xgb_prob_bee': float(xgb_test_probs[i][2]),
            'ridge_margin_healthy': float(ridge_decision_scores[i][0]),
            'ridge_margin_aphid': float(ridge_decision_scores[i][1]),
            'ridge_margin_bee': float(ridge_decision_scores[i][2])
        })

    test_pred_df = pd.DataFrame(pred_rows)
    test_pred_path = REPORTS_DIR / "leaf_test_predictions.csv"
    test_pred_df.to_csv(test_pred_path, index=False)
    print(f"Saved test predictions: {test_pred_path}")

    # 7. Save Confusion Matrices
    for model_name, metrics in [("ridge", ridge_test_metrics), ("xgboost", xgb_test_metrics)]:
        cm = np.array(metrics['confusion_matrix'])
        cm_df = pd.DataFrame(cm, index=[f"true_{c}" for c in CLASSES], columns=[f"pred_{c}" for c in CLASSES])
        cm_path = CONF_DIR / f"confusion_matrix_{model_name}.csv"
        cm_df.to_csv(cm_path)
        print(f"Saved confusion matrix: {cm_path}")

    # Write confusion matrices markdown
    cm_md_path = CONF_DIR / "leaf_confusion_matrices.md"
    with open(cm_md_path, 'w', encoding='utf-8') as f:
        f.write("# PomeShield Leaf Candidate Confusion Matrices\n\n")
        f.write("Evaluated on holdout test set ($N=176$ images, 100% unaugmented, specimen-isolated).\n\n")
        for model_name, metrics in [("Candidate A: Ridge Classifier", ridge_test_metrics), ("Candidate B: XGBoost Classifier", xgb_test_metrics)]:
            f.write(f"### {model_name}\n\n")
            f.write("| True Class \\ Predicted | `healthy_leaf` | `aphid_infestation` | `leaf_cutting_bee_damage` | Class Total |\n")
            f.write("| :--- | :---: | :---: | :---: | :---: |\n")
            cm = metrics['confusion_matrix']
            for i, cname in enumerate(CLASSES):
                f.write(f"| **`{cname}`** | {cm[i][0]} | {cm[i][1]} | {cm[i][2]} | **{sum(cm[i])}** |\n")
            f.write("\n")
    print(f"Saved: {cm_md_path}")

    # 8. Save Model Comparison CSV
    comparison_rows = [
        {
            'model_name': 'Candidate A: Ridge Classifier Pipeline',
            'model_type': 'StandardScaler + RidgeClassifier',
            'hyperparameters': json.dumps(ridge_params),
            'test_accuracy': f"{ridge_test_metrics['accuracy']*100:.2f}%",
            'test_balanced_accuracy': f"{ridge_test_metrics['balanced_accuracy']*100:.2f}%",
            'test_macro_precision': f"{ridge_test_metrics['macro_precision']*100:.2f}%",
            'test_macro_recall': f"{ridge_test_metrics['macro_recall']*100:.2f}%",
            'test_macro_f1': f"{ridge_test_metrics['macro_f1']:.4f}",
            'healthy_leaf_f1': f"{ridge_test_metrics['per_class']['healthy_leaf']['f1_score']:.4f}",
            'aphid_infestation_f1': f"{ridge_test_metrics['per_class']['aphid_infestation']['f1_score']:.4f}",
            'leaf_cutting_bee_damage_f1': f"{ridge_test_metrics['per_class']['leaf_cutting_bee_damage']['f1_score']:.4f}",
            'model_size_mb': f"{ridge_size:.3f}",
            'mean_latency_ms': f"{ridge_latency:.3f}",
            'exact_test_support': len(y_test)
        },
        {
            'model_name': 'Candidate B: XGBoost Classifier',
            'model_type': 'XGBClassifier (multi:softprob)',
            'hyperparameters': json.dumps(xgb_params),
            'test_accuracy': f"{xgb_test_metrics['accuracy']*100:.2f}%",
            'test_balanced_accuracy': f"{xgb_test_metrics['balanced_accuracy']*100:.2f}%",
            'test_macro_precision': f"{xgb_test_metrics['macro_precision']*100:.2f}%",
            'test_macro_recall': f"{xgb_test_metrics['macro_recall']*100:.2f}%",
            'test_macro_f1': f"{xgb_test_metrics['macro_f1']:.4f}",
            'healthy_leaf_f1': f"{xgb_test_metrics['per_class']['healthy_leaf']['f1_score']:.4f}",
            'aphid_infestation_f1': f"{xgb_test_metrics['per_class']['aphid_infestation']['f1_score']:.4f}",
            'leaf_cutting_bee_damage_f1': f"{xgb_test_metrics['per_class']['leaf_cutting_bee_damage']['f1_score']:.4f}",
            'model_size_mb': f"{xgb_size:.3f}",
            'mean_latency_ms': f"{xgb_latency:.3f}",
            'exact_test_support': len(y_test)
        }
    ]
    comp_df = pd.DataFrame(comparison_rows)
    comp_path = REPORTS_DIR / "leaf_model_comparison.csv"
    comp_df.to_csv(comp_path, index=False)
    print(f"Saved model comparison: {comp_path}")

    # 9. Save Candidate Manifest JSON
    manifest_payload = {
        "candidate_track": "leaf_health_and_pest_assessment",
        "training_timestamp": time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime()),
        "random_seed": 42,
        "input_resolution": [224, 224, 3],
        "feature_extractor": {
            "backbone": "MobileNetV2",
            "weights": "imagenet",
            "pooling": "avg",
            "output_dimension": 1280
        },
        "dataset_split": {
            "train_count": len(X_train),
            "val_count": len(X_val),
            "test_count": len(X_test),
            "total_count": len(X_train) + len(X_val) + len(X_test)
        },
        "artifacts": {
            "ridge_pipeline": {
                "file": "leaf_ridge_pipeline.joblib",
                "sha256": compute_sha256(ridge_path),
                "size_bytes": os.path.getsize(ridge_path),
                "hyperparameters": ridge_params,
                "test_metrics": ridge_test_metrics
            },
            "xgb_model": {
                "file": "leaf_xgb_model.joblib",
                "sha256": compute_sha256(xgb_path),
                "size_bytes": os.path.getsize(xgb_path),
                "hyperparameters": xgb_params,
                "test_metrics": xgb_test_metrics
            },
            "label_encoder": {
                "file": "leaf_label_encoder.json",
                "sha256": compute_sha256(label_enc_path),
                "classes": CLASSES
            }
        },
        "status": "CANDIDATE_EVALUATED_NOT_DEPLOYED"
    }
    manifest_path = REPORTS_DIR / "leaf_candidate_manifest.json"
    with open(manifest_path, 'w', encoding='utf-8') as f:
        json.dump(manifest_payload, f, indent=2)
    print(f"Saved candidate manifest: {manifest_path}")

    print("\nTraining and holdout evaluation completed successfully.")

if __name__ == '__main__':
    main()

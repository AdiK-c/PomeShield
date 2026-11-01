import pandas as pd
import numpy as np
from sklearn.metrics import accuracy_score, balanced_accuracy_score, precision_recall_fscore_support, confusion_matrix, classification_report
import hashlib
import json
import joblib
from pathlib import Path
import os

PROJECT_ROOT = Path(__file__).resolve().parents[1]
REPORTS_DIR = Path(os.environ.get("POMESHIELD_REPORTS_DIR", PROJECT_ROOT / "reports"))

def compute_sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        while chunk := f.read(65536):
            h.update(chunk)
    return h.hexdigest()

print("=== 1. VERIFY TEST METRICS DIRECTLY FROM leaf_test_predictions.csv ===")
df = pd.read_csv(REPORTS_DIR / "leaf_test_predictions.csv")
print(f"Total rows in test predictions: {len(df)}")

y_true = df["true_label"]
y_ridge = df["ridge_predicted"]
y_xgb = df["xgb_predicted"]

# Ridge metrics
acc_r = accuracy_score(y_true, y_ridge)
bacc_r = balanced_accuracy_score(y_true, y_ridge)
pr_r, rc_r, f1_r, _ = precision_recall_fscore_support(y_true, y_ridge, average="macro")
print(f"Ridge: Acc={acc_r*100:.2f}%, Balanced Acc={bacc_r*100:.2f}%, Macro Prec={pr_r*100:.2f}%, Macro Rec={rc_r*100:.2f}%, Macro F1={f1_r:.4f}")

# XGB metrics
acc_x = accuracy_score(y_true, y_xgb)
bacc_x = balanced_accuracy_score(y_true, y_xgb)
pr_x, rc_x, f1_x, _ = precision_recall_fscore_support(y_true, y_xgb, average="macro")
print(f"XGBoost: Acc={acc_x*100:.2f}%, Balanced Acc={bacc_x*100:.2f}%, Macro Prec={pr_x*100:.2f}%, Macro Rec={rc_x*100:.2f}%, Macro F1={f1_x:.4f}")

classes = sorted(y_true.unique())
print("\nRidge Classification Report:")
print(classification_report(y_true, y_ridge, digits=4))
print("\nXGBoost Classification Report:")
print(classification_report(y_true, y_xgb, digits=4))

print("\nRidge Confusion Matrix (labels: " + ", ".join(classes) + "):")
print(confusion_matrix(y_true, y_ridge, labels=classes))

print("\nXGBoost Confusion Matrix (labels: " + ", ".join(classes) + "):")
print(confusion_matrix(y_true, y_xgb, labels=classes))

print("\n=== 2. INSPECT DISAGREEMENTS / ERRORS ===")
disagreements = df[df["ridge_predicted"] != df["xgb_predicted"]]
print(f"Number of disagreements between Ridge and XGB: {len(disagreements)}")
for idx, row in disagreements.iterrows():
    print(f"File: {row['filename']}")
    print(f"  Ground Truth: {row['true_label']}")
    print(f"  Ridge: {row['ridge_predicted']}")
    print(f"  XGB:   {row['xgb_predicted']} (Probs: healthy={row['xgb_prob_healthy']:.3f}, aphid={row['xgb_prob_aphid']:.3f}, bee={row['xgb_prob_bee']:.3f})")
    print(f"  Ridge Margins: healthy={row['ridge_margin_healthy']:.3f}, aphid={row['ridge_margin_aphid']:.3f}, bee={row['ridge_margin_bee']:.3f}")

print("\n=== 3. VERIFY MANIFEST INTEGRITY & PARTITIONS ===")
train_df = pd.read_csv(REPORTS_DIR / "leaf_train_manifest.csv")
val_df = pd.read_csv(REPORTS_DIR / "leaf_val_manifest.csv")
test_df = pd.read_csv(REPORTS_DIR / "leaf_test_manifest.csv")

print(f"Train samples: {len(train_df)}")
print(f"Val samples:   {len(val_df)}")
print(f"Test samples:  {len(test_df)}")
total_manifest = len(train_df) + len(val_df) + len(test_df)
print(f"Total split manifest samples: {total_manifest}")

train_hashes = set(train_df["sha256"])
val_hashes = set(val_df["sha256"])
test_hashes = set(test_df["sha256"])

print(f"Intersection Train & Val: {len(train_hashes.intersection(val_hashes))}")
print(f"Intersection Train & Test: {len(train_hashes.intersection(test_hashes))}")
print(f"Intersection Val & Test: {len(val_hashes.intersection(test_hashes))}")

# Check 3 near duplicate pairs
dup_df = pd.read_csv(REPORTS_DIR / "leaf_duplicate_report.csv")
near_dups = dup_df[dup_df["duplicate_type"] == "NEAR_DUPLICATE_PHASH"]
print(f"\nVerifying near duplicates from duplicate report ({len(near_dups)} pairs):")
for idx, row in near_dups.iterrows():
    f1 = Path(row["file_1"]).name
    f2 = Path(row["file_2"]).name
    # Find partition
    p1 = "train" if f1 in train_df["filename"].values else ("val" if f1 in val_df["filename"].values else "test")
    p2 = "train" if f2 in train_df["filename"].values else ("val" if f2 in val_df["filename"].values else "test")
    same = (p1 == p2)
    print(f"Pair: {f1} ({p1}) <-> {f2} ({p2}) | Same partition: {same}")

print("\n=== 4. VERIFY CANDIDATE ARTIFACTS LOAD & CHECKSUMS ===")
candidate_dir = PROJECT_ROOT / "ai-service" / "models" / "leaf" / "candidate"
ridge_path = candidate_dir / "leaf_ridge_pipeline.joblib"
xgb_path = candidate_dir / "leaf_xgb_model.joblib"
encoder_path = candidate_dir / "leaf_label_encoder.json"

print(f"Ridge exists: {ridge_path.exists()} (SHA-256: {compute_sha256(ridge_path)})")
print(f"XGB exists:   {xgb_path.exists()} (SHA-256: {compute_sha256(xgb_path)})")
print(f"Encoder exists: {encoder_path.exists()} (SHA-256: {compute_sha256(encoder_path)})")

r_model = joblib.load(ridge_path)
x_model = joblib.load(xgb_path)
with open(encoder_path, "r") as f:
    enc_data = json.load(f)
print(f"Ridge loaded successfully. Type: {type(r_model)}")
print(f"XGB loaded successfully. Type: {type(x_model)}")
print(f"Encoder classes: {enc_data.get('classes')}")

print("\n=== 5. VERIFY PRODUCTION FRUIT MODELS UNTOUCHED ===")
fruit_dir = PROJECT_ROOT / "ai-service" / "models" / "fruit"
for fpath in fruit_dir.glob("*.*"):
    print(f"Fruit file: {fpath.name} | SHA-256: {compute_sha256(fpath)} | Size: {fpath.stat().st_size} bytes")

fruit_encoder = json.loads((fruit_dir / "label_encoder.json").read_text())
print(f"Fruit classes in production: {fruit_encoder.get('classes')}")

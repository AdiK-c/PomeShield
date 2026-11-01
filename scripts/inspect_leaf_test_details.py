import cv2
import numpy as np
import pandas as pd
from pathlib import Path
import os

PROJECT_ROOT = Path(__file__).resolve().parents[1]
data_dir = Path(os.environ.get("POMESHIELD_LEAF_DATASET", PROJECT_ROOT / "data" / "leaf_dataset"))
reports_dir = Path(os.environ.get("POMESHIELD_REPORTS_DIR", PROJECT_ROOT / "reports"))

test_df = pd.read_csv(reports_dir / "leaf_test_manifest.csv")
pred_df = pd.read_csv(reports_dir / "leaf_test_predictions.csv")

# Check resolutions and aspect ratios across test set
shapes = []
background_brightness = []
for idx, row in test_df.iterrows():
    p = data_dir / row["canonical_label"] / row["filename"]
    img = cv2.imread(str(p))
    if img is not None:
        shapes.append((row["canonical_label"], row["filename"], img.shape))
        corners = [img[:30, :30], img[:30, -30:], img[-30:, :30], img[-30:, -30:]]
        corner_means = [np.mean(c) for c in corners]
        background_brightness.append((row["canonical_label"], np.mean(corner_means)))

print(f"Total test images read: {len(shapes)}")
unique_shapes = set(s[2] for s in shapes)
print("Unique image resolutions in test set:", unique_shapes)

bg_df = pd.DataFrame(background_brightness, columns=["canonical_label", "corner_brightness"])
print("\nMean background corner brightness by class in test set:")
print(bg_df.groupby("canonical_label")["corner_brightness"].describe())

# Inspect the 2 aphid edge cases
for target in ["Shate_Anar (68).JPG", "Shate_Anar (150).JPG"]:
    row_pred = pred_df[pred_df["filename"] == target].iloc[0]
    p = data_dir / "aphid_infestation" / target
    img = cv2.imread(str(p))
    print(f"\nDetails for {target}:")
    print(f"  Shape: {img.shape if img is not None else None}, Exists: {p.exists()}")
    print(f"  Predictions: Ridge={row_pred['ridge_predicted']}, XGB={row_pred['xgb_predicted']}")
    print(f"  XGB probabilities: healthy={row_pred['xgb_prob_healthy']:.4f}, aphid={row_pred['xgb_prob_aphid']:.4f}, bee={row_pred['xgb_prob_bee']:.4f}")
    print(f"  Ridge margins: healthy={row_pred['ridge_margin_healthy']:.4f}, aphid={row_pred['ridge_margin_aphid']:.4f}, bee={row_pred['ridge_margin_bee']:.4f}")
    if img is not None:
        corners = [img[:30, :30], img[:30, -30:], img[-30:, :30], img[-30:, -30:]]
        corner_means = [np.mean(c) for c in corners]
        print(f"  Corner background mean intensities (BGR): {np.mean(corner_means):.1f}")
        # Overall image mean color
        print(f"  Overall image mean color (BGR): {np.mean(img, axis=(0,1))}")

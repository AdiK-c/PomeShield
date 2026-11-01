"""
demonstrate_inference.py
------------------------
Phase 5 Demonstration Script: End-to-End Prediction, Policy Gating,
Grad-CAM Explainability, and Severity Safeguard Demonstration.

Demonstrates:
1. Scenario A: High-confidence agreed prediction -> PREDICTION_ACCEPTED
2. Scenario B: Marginal-confidence agreed prediction -> REVIEW_REQUIRED (Low confidence)
3. Scenario C: Model disagreement prediction -> REVIEW_REQUIRED (Model divergence)
4. Scenario D: Invalid input (blank array / corrupted data) -> INVALID_INPUT
5. Grad-CAM visual heatmap generation and disk export

NOTE: Clearly marked as a functional pipeline demonstration, NOT an independent test set evaluation.
"""

import os
import sys
import json
import argparse
from pathlib import Path
import numpy as np
import pandas as pd
from PIL import Image

# Ensure ai-service is in sys.path
BASE_DIR = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(BASE_DIR))

from src.prediction.inference_service import PomegranatePredictor
from src.prediction.decision_engine import ThresholdPolicy, DecisionStatus


def run_demonstration(output_dir: Path):
    output_dir.mkdir(parents=True, exist_ok=True)
    manifest_path = BASE_DIR / "data" / "manifests" / "fruit_test_manifest.csv"

    if not manifest_path.exists():
        print(f"[ERROR] Manifest not found: {manifest_path}")
        return False

    manifest_df = pd.read_csv(manifest_path)
    print("==================================================================")
    print("  PHASE 5: UNIFIED INFERENCE PIPELINE & POLICY DEMONSTRATION")
    print("  Notice: Functional demonstration of prediction policy and XAI.")
    print("==================================================================")

    # Initialize predictor once
    predictor = PomegranatePredictor(base_dir=BASE_DIR)

    demo_results = []

    # 1. Scenario A: Test sample with high confidence and agreement
    # Cercospora (IMG_20230813_152055_1.jpg) has XGB conf 78.9% > 70% threshold
    cercospora_row = manifest_df[manifest_df['class_name'] == 'cercospora'].iloc[0]
    img_path_a = Path(cercospora_row['file_path'])
    print(f"\n--- [Scenario 1] High-Confidence Agreement (Cercospora) ---")
    print(f"File: {img_path_a.name}")
    res_a = predictor.predict(img_path_a, include_gradcam=True)
    print(f" -> Decision Status: {res_a['decision']['decision_status']}")
    print(f" -> Accepted:        {res_a['decision']['accepted']}")
    print(f" -> Final Class:     {res_a['decision']['final_class']}")
    print(f" -> XGBoost Conf:    {res_a['decision']['xgb_confidence']*100:.1f}%")
    print(f" -> Models Agreed:   {res_a['decision']['models_agreed']}")
    print(f" -> Severity Status: {res_a['severity']['status']}")
    demo_results.append({"scenario": "High-Confidence Agreement", "result": res_a['decision']})

    # Export Grad-CAM visualization for Scenario A
    gradcam_res = predictor.gradcam_explainer.generate_gradcam(
        np.array(Image.open(img_path_a).convert('RGB')),
        predictor.label_to_id['cercospora']
    )
    cam_save_path = output_dir / "demonstration_gradcam.png"
    gradcam_res.save_visualization(cam_save_path)
    print(f" -> Saved Grad-CAM visualization: {cam_save_path}")

    # 2. Scenario B: Marginal-confidence agreement (Alternaria: XGB conf 68.4% < 70% threshold)
    alternaria_row = manifest_df[manifest_df['class_name'] == 'alternaria'].iloc[0]
    img_path_b = Path(alternaria_row['file_path'])
    print(f"\n--- [Scenario 2] Marginal-Confidence Agreement (Alternaria) ---")
    print(f"File: {img_path_b.name}")
    res_b = predictor.predict(img_path_b, include_gradcam=False)
    print(f" -> Decision Status: {res_b['decision']['decision_status']}")
    print(f" -> Accepted:        {res_b['decision']['accepted']}")
    print(f" -> XGBoost Conf:    {res_b['decision']['xgb_confidence']*100:.1f}% (Threshold: 70.0%)")
    print(f" -> Rejection Reason: {res_b['decision']['rejection_reasons']}")
    demo_results.append({"scenario": "Marginal-Confidence (Below Threshold)", "result": res_b['decision']})

    # 3. Scenario C: Model Disagreement (Anthracnose: XGBoost Cercospora vs Ridge Anthracnose)
    anthracnose_row = manifest_df[manifest_df['class_name'] == 'anthracnose'].iloc[0]
    img_path_c = Path(anthracnose_row['file_path'])
    print(f"\n--- [Scenario 3] Model Disagreement (Anthracnose) ---")
    print(f"File: {img_path_c.name}")
    res_c = predictor.predict(img_path_c, include_gradcam=False)
    print(f" -> Decision Status: {res_c['decision']['decision_status']}")
    print(f" -> Accepted:        {res_c['decision']['accepted']}")
    print(f" -> XGBoost:         {res_c['decision']['xgb_prediction']}")
    print(f" -> Ridge:           {res_c['decision']['ridge_prediction']}")
    print(f" -> Models Agreed:   {res_c['decision']['models_agreed']}")
    print(f" -> Rejection Reason: {res_c['decision']['rejection_reasons']}")
    demo_results.append({"scenario": "Model Disagreement", "result": res_c['decision']})

    # 4. Scenario D: Invalid input (corrupted / completely uniform blank array)
    print(f"\n--- [Scenario 4] Invalid Input (Blank Synthetic Image) ---")
    blank_arr = np.zeros((224, 224, 3), dtype=np.uint8)  # std = 0 < 1.0
    res_d = predictor.predict(blank_arr, include_gradcam=False)
    print(f" -> Decision Status: {res_d['decision']['decision_status']}")
    print(f" -> Accepted:        {res_d['decision']['accepted']}")
    print(f" -> Rejection Reason: {res_d['decision']['rejection_reasons']}")
    demo_results.append({"scenario": "Invalid Input Guard", "result": res_d['decision']})

    # Save summary report
    demo_log_path = output_dir / "inference_demonstration.json"
    with open(demo_log_path, 'w') as f:
        json.dump(demo_results, f, indent=2)
    print(f"\n[OK] Saved demonstration results log: {demo_log_path}")
    print("==================================================================")
    print("  PHASE 5 INFERENCE DEMONSTRATION COMPLETED SUCCESSFULLY")
    print("==================================================================")
    return True


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Demonstrate Phase 5 inference and decision engine.")
    parser.add_argument("--output_dir", type=str, default="ai-service/data/reports", help="Output directory for demonstration artifacts")
    args = parser.parse_args()

    project_root = Path(__file__).resolve().parent.parent.parent
    out_dir = project_root / args.output_dir
    success = run_demonstration(out_dir)
    sys.exit(0 if success else 1)

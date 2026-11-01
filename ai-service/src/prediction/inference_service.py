"""
inference_service.py
--------------------
Phase 5 Unified Inference Service.

Coordinates:
1. Image ingestion, validation, and standardized preprocessing (224x224 RGB, [-1, 1])
2. Pretrained MobileNetV2 GAP feature extraction (1280-d)
3. Dual-model inference (Model A: XGBoost, Model B: Ridge Classifier Pipeline)
4. Decision policy gating (agreement check, entropy bounds, confidence threshold)
5. Explainable AI (Ridge linear contributions, XGBoost tree gain, MobileNetV2 Grad-CAM)
6. Disease severity estimation interface (safely yielding SEVERITY_UNAVAILABLE)
7. Single-load persistence (avoids reloading heavy models on every request)
"""

import os
import json
import time
from pathlib import Path
from typing import Union, Dict, Any, Optional, Tuple

import numpy as np
import joblib
from PIL import Image

import tensorflow as tf
from tensorflow.keras.applications.mobilenet_v2 import MobileNetV2, preprocess_input

from .decision_engine import DecisionEngine, ThresholdPolicy, DecisionStatus
from ..explainability.feature_importance import RidgeFeatureExplainer, XGBoostFeatureExplainer
from ..explainability.gradcam import GradCAMExplainer
from ..severity.severity_interface import DefaultSeverityEstimator, SeverityResult


class PomegranatePredictor:
    """
    Production-grade inference service encapsulating the dual-model AI pipeline.
    """

    def __init__(
        self,
        base_dir: Optional[Path] = None,
        policy: Optional[ThresholdPolicy] = None,
        enable_gradcam: bool = True
    ):
        if base_dir is None:
            # Default to project root
            self.base_dir = Path(__file__).resolve().parent.parent.parent
        else:
            self.base_dir = Path(base_dir).resolve()

        self.models_dir = self.base_dir / "models" / "fruit"
        self.xgb_path = self.models_dir / "xgb_model.joblib"
        self.ridge_path = self.models_dir / "ridge_pipeline.joblib"
        self.label_enc_path = self.models_dir / "label_encoder.json"

        # Verify artifacts exist
        for p in [self.xgb_path, self.ridge_path, self.label_enc_path]:
            if not p.exists():
                raise FileNotFoundError(f"Required model artifact missing: {p}")

        # 1. Load Label Taxonomy
        with open(self.label_enc_path, 'r') as f:
            le_data = json.load(f)
        self.classes = le_data["classes"]
        self.id_to_label = {int(k): v for k, v in le_data["id_to_label"].items()}
        self.label_to_id = {k: int(v) for k, v in le_data["label_to_id"].items()}

        # 2. Load Classifiers into Memory
        self.xgb_model = joblib.load(self.xgb_path)
        self.ridge_pipeline = joblib.load(self.ridge_path)

        # 3. Instantiate Components
        self.decision_engine = DecisionEngine(policy or ThresholdPolicy())
        self.ridge_explainer = RidgeFeatureExplainer(self.ridge_pipeline, self.classes)
        self.xgb_explainer = XGBoostFeatureExplainer(self.xgb_model, self.classes)
        self.severity_estimator = DefaultSeverityEstimator()

        # 4. Feature Extraction & Grad-CAM Backbone
        self.enable_gradcam = enable_gradcam
        self.gradcam_explainer: Optional[GradCAMExplainer] = None
        if self.enable_gradcam:
            self.gradcam_explainer = GradCAMExplainer(self.ridge_pipeline, self.classes)

        # Feature extractor model (MobileNetV2 with GAP)
        self.mobilenet = MobileNetV2(
            weights='imagenet',
            include_top=False,
            pooling='avg',
            input_shape=(224, 224, 3)
        )
        self.mobilenet.trainable = False

    def validate_and_preprocess_image(
        self,
        image_input: Union[str, Path, np.ndarray, Image.Image]
    ) -> Tuple[Optional[np.ndarray], Optional[np.ndarray], Optional[str]]:
        """
        Validates and standardizes input into RGB (224, 224) array and normalized batch.

        Returns:
            Tuple of (raw_rgb_224, preprocessed_batch_tensor, error_message)
        """
        try:
            # Case A: File path
            if isinstance(image_input, (str, Path)):
                img_path = Path(image_input)
                if not img_path.exists():
                    return None, None, f"File does not exist: {img_path}"
                with Image.open(img_path) as pil_img:
                    rgb_img = pil_img.convert("RGB")
                    raw_rgb = np.array(rgb_img)

            # Case B: PIL Image
            elif isinstance(image_input, Image.Image):
                rgb_img = image_input.convert("RGB")
                raw_rgb = np.array(rgb_img)

            # Case C: NumPy Array
            elif isinstance(image_input, np.ndarray):
                if image_input.ndim == 2:
                    # Grayscale -> 3 channels
                    raw_rgb = np.stack([image_input]*3, axis=-1)
                elif image_input.ndim == 3:
                    if image_input.shape[2] == 4:
                        raw_rgb = image_input[:, :, :3]
                    elif image_input.shape[2] == 3:
                        raw_rgb = image_input
                    else:
                        return None, None, f"Invalid channel count: {image_input.shape[2]}"
                elif image_input.ndim == 4 and image_input.shape[0] == 1:
                    raw_rgb = image_input[0, :, :, :3]
                else:
                    return None, None, f"Invalid numpy array dimensions: {image_input.shape}"
            else:
                return None, None, f"Unsupported image input type: {type(image_input)}"

            # Finiteness and blank image checks
            if not np.all(np.isfinite(raw_rgb)):
                return None, None, "Image contains non-finite (NaN or Inf) pixel values"
            if raw_rgb.size == 0 or raw_rgb.shape[0] < 10 or raw_rgb.shape[1] < 10:
                return None, None, f"Image resolution too small: {raw_rgb.shape}"
            if np.std(raw_rgb) < 1.0:
                return None, None, "Image is completely uniform/blank (standard deviation < 1.0)"

            # Standardize resolution to (224, 224)
            pil_resized = Image.fromarray(raw_rgb.astype(np.uint8)).resize((224, 224), Image.Resampling.LANCZOS)
            raw_rgb_224 = np.array(pil_resized, dtype=np.uint8)

            # Normalize to [-1, 1] using MobileNetV2 preprocess_input
            norm_tensor = preprocess_input(raw_rgb_224.astype(np.float32))
            batch_tensor = np.expand_dims(norm_tensor, axis=0)

            return raw_rgb_224, batch_tensor, None

        except Exception as e:
            return None, None, f"Error decoding image: {str(e)}"

    def predict(
        self,
        image_input: Union[str, Path, np.ndarray, Image.Image],
        include_gradcam: bool = True,
        top_k_features: int = 5
    ) -> Dict[str, Any]:
        """
        Executes complete end-to-end inference and returns structured diagnosis.
        """
        t0 = time.perf_counter()

        # 1. Validation and Preprocessing Gate
        raw_rgb, batch_tensor, val_err = self.validate_and_preprocess_image(image_input)
        if val_err is not None:
            decision = self.decision_engine.evaluate(
                xgb_predicted_class="",
                xgb_probabilities=np.array([]),
                ridge_predicted_class="",
                ridge_decision_scores=np.array([]),
                classes=self.classes,
                input_validation_error=val_err
            )
            return {
                "decision": decision.to_dict(),
                "severity": self.severity_estimator.estimate_severity(None, "").to_dict(),
                "explainability": None,
                "latency_ms": round((time.perf_counter() - t0) * 1000.0, 2)
            }

        # 2. Extract MobileNetV2 GAP 1280-d Feature Vector
        features_1280 = self.mobilenet(batch_tensor, training=False).numpy()  # Shape: (1, 1280)

        # 3. Model A: XGBoost Prediction
        xgb_probs = self.xgb_model.predict_proba(features_1280)[0]  # Shape: (5,)
        xgb_pred_idx = int(np.argmax(xgb_probs))
        xgb_pred_class = self.classes[xgb_pred_idx]

        # 4. Model B: Ridge Classifier Prediction
        ridge_margins = self.ridge_pipeline.decision_function(features_1280)[0]  # Shape: (5,)
        ridge_pred_idx = int(np.argmax(ridge_margins))
        ridge_pred_class = self.classes[ridge_pred_idx]

        # 5. Apply Uncertainty and Disagreement Policy
        decision = self.decision_engine.evaluate(
            xgb_predicted_class=xgb_pred_class,
            xgb_probabilities=xgb_probs,
            ridge_predicted_class=ridge_pred_class,
            ridge_decision_scores=ridge_margins,
            classes=self.classes
        )

        # 6. Target class for explainability (accepted class or XGBoost top pick)
        target_class_idx = xgb_pred_idx
        target_class_name = xgb_pred_class

        # 7. Explainability
        ridge_exp = self.ridge_explainer.explain_instance(features_1280, target_class_idx, top_k=top_k_features)
        xgb_exp = self.xgb_explainer.explain_instance(features_1280, target_class_idx, top_k=top_k_features)

        gradcam_payload = None
        if include_gradcam and self.gradcam_explainer is not None:
            cam_res = self.gradcam_explainer.generate_gradcam(raw_rgb, target_class_idx)
            gradcam_payload = {
                "target_class": cam_res.target_class,
                "heatmap_shape": list(cam_res.heatmap.shape),
                "is_valid": cam_res.is_valid,
                "diagnostics": cam_res.diagnostics,
                "note": "Grad-CAM reconnected through MobileNetV2 out_relu conv layer to linear Ridge margin."
            }

        # 8. Severity Estimation (safely returning SEVERITY_UNAVAILABLE)
        severity_res = self.severity_estimator.estimate_severity(raw_rgb, target_class_name)

        latency_total = round((time.perf_counter() - t0) * 1000.0, 2)

        return {
            "decision": decision.to_dict(),
            "severity": severity_res.to_dict(),
            "explainability": {
                "target_class": target_class_name,
                "ridge_linear_contributions": ridge_exp,
                "xgb_feature_importance": xgb_exp,
                "gradcam": gradcam_payload
            },
            "latency_ms": latency_total
        }

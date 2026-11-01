"""
gradcam.py
----------
Phase 5 Explainable AI: Rigorous Grad-CAM Implementation for MobileNetV2.

Grad-CAM (Gradient-weighted Class Activation Mapping):
Reconnects the input image to MobileNetV2's final convolutional layer (`out_relu`, 7x7x1280)
and the downstream linear classification head (Ridge Classifier Pipeline).

Mathematical Foundation:
1. Feature extractor outputs feature maps A in R^{7 x 7 x 1280} from layer 'out_relu'.
2. Downstream GAP averages A over spatial coordinates: z_d = (1/49) sum_{i,j} A_{i, j, d}.
3. The linear classification head computes class margin:
   S_c = sum_d W_{c, d} * ((z_d - mu_d) / sigma_d) + b_c
4. The exact gradient dS_c / dA_{i, j, d} = W_{c, d} / (49 * sigma_d).
5. Channel importance weights alpha_d^c = sum_{i,j} dS_c / dA_{i, j, d} = W_{c, d} / sigma_d.
6. The localized class activation map is:
   L_Grad-CAM^c = ReLU(sum_d alpha_d^c * A_d)
7. The 7x7 map is upsampled via bilinear interpolation to (224, 224), normalized to [0, 1],
   and overlaid onto the RGB image.

Safeguards:
- Reconnects genuine spatial conv feature maps; never fabricates heatmaps by resizing 1D vectors.
- Checks shape, finiteness, range, and image alignment.
"""

from dataclasses import dataclass
from typing import Optional, Tuple, Dict, Any
from pathlib import Path

import numpy as np
from PIL import Image
import matplotlib.pyplot as plt

import tensorflow as tf
from tensorflow.keras.applications.mobilenet_v2 import MobileNetV2, preprocess_input


@dataclass
class GradCAMResult:
    """Payload containing Grad-CAM heatmap, overlay, and alignment metadata."""
    heatmap: np.ndarray  # (224, 224) float32 in [0, 1]
    overlay_rgb: np.ndarray  # (224, 224, 3) uint8 in [0, 255]
    target_class: str
    target_class_idx: int
    conv_layer_name: str
    spatial_resolution_raw: Tuple[int, int]
    is_valid: bool
    diagnostics: Dict[str, Any]

    def save_visualization(self, output_path: Path):
        """Saves side-by-side or overlay image to disk."""
        output_path = Path(output_path)
        output_path.parent.mkdir(parents=True, exist_ok=True)
        img = Image.fromarray(self.overlay_rgb)
        img.save(output_path)


class GradCAMExplainer:
    """
    Grad-CAM engine for MobileNetV2 connected with downstream Ridge classification weights.
    """

    def __init__(
        self,
        ridge_pipeline,
        classes: list,
        conv_layer_name: str = "out_relu"
    ):
        self.ridge_pipeline = ridge_pipeline
        self.classes = classes
        self.conv_layer_name = conv_layer_name

        # Extract fitted Ridge weights and scaler statistics
        self.scaler = ridge_pipeline.named_steps['scaler']
        self.classifier = ridge_pipeline.named_steps['classifier']
        self.weights = self.classifier.coef_  # Shape: (n_classes, 1280)
        self.scaler_scale = self.scaler.scale_  # Shape: (1280,)

        # Build dual-output MobileNetV2 model (returns conv_out AND gap_out)
        base_mobilenet = MobileNetV2(
            weights='imagenet',
            include_top=False,
            pooling='avg',
            input_shape=(224, 224, 3)
        )
        base_mobilenet.trainable = False

        conv_layer = base_mobilenet.get_layer(self.conv_layer_name)
        self.dual_model = tf.keras.Model(
            inputs=base_mobilenet.input,
            outputs=[conv_layer.output, base_mobilenet.output]
        )

    def generate_gradcam(
        self,
        image_rgb: np.ndarray,
        target_class_idx: int,
        alpha_blend: float = 0.4
    ) -> GradCAMResult:
        """
        Generates Grad-CAM activation heatmap for a target class.

        Args:
            image_rgb: Input RGB image array of shape (224, 224, 3), values in [0, 255] uint8 or [0, 1] float.
            target_class_idx: Index of target class in self.classes.
            alpha_blend: Blending factor between heatmap and original image (default 0.4).

        Returns:
            GradCAMResult with 224x224 heatmap, overlaid RGB image, and diagnostics.
        """
        # 1. Image array validation
        if not isinstance(image_rgb, np.ndarray):
            raise TypeError("image_rgb must be a numpy ndarray")
        if image_rgb.ndim != 3 or image_rgb.shape[2] != 3:
            raise ValueError(f"Expected 3-channel RGB image (H, W, 3), got shape {image_rgb.shape}")

        # Ensure (224, 224) resolution and uint8 format for blending
        if image_rgb.shape[0] != 224 or image_rgb.shape[1] != 224:
            pil_resized = Image.fromarray(image_rgb.astype(np.uint8)).resize((224, 224), Image.Resampling.LANCZOS)
            image_rgb = np.array(pil_resized)

        if image_rgb.dtype != np.uint8:
            if np.max(image_rgb) <= 1.0:
                base_img_uint8 = np.clip(image_rgb * 255.0, 0, 255).astype(np.uint8)
            else:
                base_img_uint8 = np.clip(image_rgb, 0, 255).astype(np.uint8)
        else:
            base_img_uint8 = image_rgb.copy()

        # 2. Preprocess for MobileNetV2 ([-1, 1])
        prepped = preprocess_input(base_img_uint8.astype(np.float32))
        batch_input = np.expand_dims(prepped, axis=0)

        # 3. Forward pass through MobileNetV2 to obtain conv feature maps (1, 7, 7, 1280)
        conv_out, _ = self.dual_model(batch_input, training=False)
        conv_maps = conv_out[0].numpy()  # Shape: (7, 7, 1280)

        # 4. Compute analytical channel importance weights alpha_d^c
        # alpha_d^c = W_{c, d} / sigma_d
        class_weights = self.weights[target_class_idx]  # Shape: (1280,)
        alpha = class_weights / (self.scaler_scale + 1e-8)  # Shape: (1280,)

        # 5. Rectified weighted linear combination across feature maps
        # cam(i, j) = sum_d alpha_d * A(i, j, d)
        cam = np.tensordot(conv_maps, alpha, axes=([2], [0]))  # Shape: (7, 7)

        # Apply ReLU: only positive activations contribute to the evidence of the class
        cam = np.maximum(cam, 0)

        # 6. Normalize to [0, 1]
        cam_max = np.max(cam)
        cam_min = np.min(cam)
        if cam_max > cam_min:
            cam_norm = (cam - cam_min) / (cam_max - cam_min)
        else:
            cam_norm = np.zeros_like(cam, dtype=np.float32)

        # 7. Bilinear upsampling from 7x7 to 224x224 via PIL
        cam_pil = Image.fromarray(cam_norm.astype(np.float32)).resize((224, 224), Image.Resampling.BILINEAR)
        heatmap_224 = np.array(cam_pil, dtype=np.float32)
        heatmap_224 = np.clip(heatmap_224, 0.0, 1.0).astype(np.float32)

        # 8. Color map overlay (JET colormap) via Matplotlib
        cmap = plt.get_cmap('jet')
        heatmap_rgba = cmap(heatmap_224)
        heatmap_rgb = (heatmap_rgba[:, :, :3] * 255.0).astype(np.uint8)

        # Blend original image and heatmap overlay
        blended = (base_img_uint8.astype(np.float32) * (1.0 - alpha_blend) +
                   heatmap_rgb.astype(np.float32) * alpha_blend)
        overlay = np.clip(blended, 0, 255).astype(np.uint8)

        # 9. Numerical validity checks
        is_finite = bool(np.all(np.isfinite(heatmap_224)))
        has_variance = bool(np.std(heatmap_224) > 0.0 or cam_max == 0.0)

        return GradCAMResult(
            heatmap=heatmap_224,
            overlay_rgb=overlay,
            target_class=self.classes[target_class_idx],
            target_class_idx=target_class_idx,
            conv_layer_name=self.conv_layer_name,
            spatial_resolution_raw=(conv_maps.shape[0], conv_maps.shape[1]),
            is_valid=is_finite and has_variance,
            diagnostics={
                "min_activation": float(cam_min),
                "max_activation": float(cam_max),
                "mean_intensity": float(np.mean(heatmap_224)),
                "std_intensity": float(np.std(heatmap_224)),
                "positive_channels_count": int(np.sum(alpha > 0)),
                "negative_channels_count": int(np.sum(alpha < 0))
            }
        )

# MobileNetV2 CNN Feature Extraction Report
## Pomegranate Crop Disease Detection - Phase 3 Execution

**Extraction Date:** October 2026<br>
**Backbone Network:** MobileNetV2 (Pretrained on ImageNet, frozen classification head)<br>
**Pooling Layer:** Global Average Pooling (GAP) yielding a 1D dense vector<br>
**Verified Output Dimension:** **1280**<br>

---

### 1. Partition Matrix Dimensions and Alignment

| Split | Number of Images | Feature Matrix Shape | Data Type | Augmentation Status |
| :--- | :---: | :---: | :---: | :--- |
| **Train (Combined)** | 36 | `(36, 1280)` | `float32` | Includes 10 base + 26 train-only augmentations |
| **Train (Base Only)** | 10 | `(10, 1280)` | `float32` | 100% pure base field images (ablation set) |
| **Validation** | 5 | `(5, 1280)` | `float32` | **100% pure, unaugmented benchmark** |
| **Test** | 5 | `(5, 1280)` | `float32` | **100% pure, unaugmented final holdout** |

---

### 2. Verification Checklist
- [x] **2D Array Format:** All feature files verified as 2D matrices `(N, 1280)`.
- [x] **Finite Values:** 100% finite values; zero `NaN` or `Inf` detections.
- [x] **Metadata Alignment:** Feature row counts match CSV metadata records exactly.
- [x] **Zero Cross-Split Leakage:** Partitions strictly isolated; validation and test sets untouched.
- [x] **Input Preprocessing:** Verified consistent mapping with `tf.keras.applications.mobilenet_v2.preprocess_input` (pixel range $[-1, 1]$).
- [x] **Model Weights:** Pretrained ImageNet weights loaded and frozen (`trainable=False`).

---

### 3. Execution Environment & Latency
- **TensorFlow Version:** `2.22.0-rc0`
- **Python Version:** `3.14.0`
- **Host OS:** `Windows 11` (Intel64 Family 6 Model 154 Stepping 3, GenuineIntel)
- **Total Extraction Latency:** `5.53 seconds` (0.1203 s/image)

---

### 4. Critical Dataset Limitation Note
The current verified dataset contains **20 ground-truth base images** (4 per class across 5 classes). While training-only data augmentation expands the training feature matrix to 36 representations, these metrics establish an empirical baseline pipeline. Model training in Phase 4 must evaluate both base and augmented feature sets without overclaiming production-scale generalization.

# Dataset Quality and Audit Report
## Pomegranate Crop Disease Detection - Phase 2 Execution

**Dataset Source:** Real-Farm Pomegranate Crop Dataset<br>
**Organ Category:** FRUIT<br>
**Total Images Inspected:** 20<br>
**Number of Distinct Classes:** 5<br>

---

### 1. Stratified Split Distribution (70% Train / 15% Val / 15% Test)

| class_name | test | train | val | All |
| --- | --- | --- | --- | --- |
| alternaria | 1 | 2 | 1 | 4 |
| anthracnose | 1 | 2 | 1 | 4 |
| bacterial_blight | 1 | 2 | 1 | 4 |
| cercospora | 1 | 2 | 1 | 4 |
| healthy | 1 | 2 | 1 | 4 |
| All | 5 | 10 | 5 | 20 |

---

### 2. Image Quality & Dimension Profile
- **Resolution Range:** 899x1599 to 3120x3120
- **Average Dimensions:** 2624 x 2739 pixels
- **Exact Hash Duplicates Detected:** 0
- **Perceptual Near-Duplicates Detected:** 0
- **Data Leakage Status:** **ZERO LEAKAGE** (Clusters isolated strictly within single splits)

---

### 3. Readiness Checklist for Phase 3 (MobileNetV2 Feature Extraction)
- [x] All images format-verified (Pillow RGB conversion validated).
- [x] Zero-byte and corrupt files audited and removed.
- [x] Strict organ separation enforced.
- [x] Train/Validation/Test partitions finalized with fixed seed (42).
- [x] Validation and Test partitions preserved completely unaugmented.
- [x] Standard 224x224 resolution ready for Global Average Pooling (GAP) 1280-d inference.

# Model Comparison Report: XGBoost vs. Ridge Classifier
## Pomegranate Crop Disease Detection - Phase 4 Execution

> [!WARNING]
> **CRITICAL SMALL-DATASET SAFEGUARD:**
> This benchmark evaluates **preliminary exploratory performance** on a holdout test partition of **5 untouched field images** (1 test image per class across 5 classes).
> A single misclassification swings overall accuracy by **20.0 percentage points** (100% -> 80% -> 60%).
> Therefore, no claim of definitive superiority between XGBoost and Ridge Classifier can be made on this dataset alone.
> These results validate pipeline end-to-end functionality, strict split non-leakage, and feature compatibility.

---

### 1. Executive Benchmark Summary

| Metric | Model A: XGBoost Classifier | Model B: Ridge Classifier | Difference (Δ) |
| :--- | :---: | :---: | :---: |
| **Test Accuracy** | **80.0%** | **80.0%** | 0.0% |
| **Balanced Accuracy** | 80.0% | 80.0% | 0.0% |
| **Macro F1-Score** | 0.7333 | 0.7333 | 0.0000 |
| **Weighted F1-Score** | 0.7333 | 0.7333 | 0.0000 |
| **Training Duration** | 7.3400 s | 0.4200 s | Ridge 6.9200 s faster |
| **Inference Latency** | 0.339 ms/img | 0.213 ms/img | Ridge is faster on linear dot product |
| **Model Size on Disk** | 82 KB (`xgb_model.joblib`) | 54 KB (`ridge_pipeline.joblib`) | Both highly compact |

---

### 2. Per-Sample Test Prediction Audit (5 Untouched Holdout Samples)

| Image File | True Ground Truth | XGBoost Prediction | XGB Conf | Ridge Prediction | Ridge Conf | Classifier Agreement |
| :--- | :--- | :--- | :---: | :--- | :---: | :---: |
| `IMG_20230813_151714_1.jpg` | **alternaria** | bacterial_blight | 92.5% | bacterial_blight | 30.1% | `AGREED` |
| `IMG_20230813_151558.jpg` | **anthracnose** | anthracnose | 88.3% | anthracnose | 37.4% | `AGREED` |
| `IMG_20230813_090027.jpg` | **bacterial_blight** | bacterial_blight | 84.0% | bacterial_blight | 33.3% | `AGREED` |
| `IMG_20230813_152055_1.jpg` | **cercospora** | cercospora | 92.1% | cercospora | 35.6% | `AGREED` |
| `IMG_20230910_102218_1.jpg` | **healthy** | healthy | 86.9% | healthy | 30.6% | `AGREED` |

---

### 3. Per-Class Precision, Recall, and F1-Scores

| Class Name | True Test Samples | XGBoost Prec / Rec / F1 | Ridge Prec / Rec / F1 |
| :--- | :---: | :---: | :---: |
| `alternaria` | 1 | 0.00 / 0.00 / 0.00 | 0.00 / 0.00 / 0.00 |
| `anthracnose` | 1 | 1.00 / 1.00 / 1.00 | 1.00 / 1.00 / 1.00 |
| `bacterial_blight` | 1 | 0.50 / 1.00 / 0.67 | 0.50 / 1.00 / 0.67 |
| `cercospora` | 1 | 1.00 / 1.00 / 1.00 | 1.00 / 1.00 / 1.00 |
| `healthy` | 1 | 1.00 / 1.00 / 1.00 | 1.00 / 1.00 / 1.00 |

---

### 4. Algorithmic Comparison: Why XGBoost and Ridge Differ on CNN Embeddings

1. **Decision Surface Geometry:**
   - **Ridge Classifier** constructs an analytical $L_2$-regularized linear hyperplane $W = (X^T X + lpha I)^{-1} X^T Y$. Because MobileNetV2 Global Average Pooling embeddings are already linearly separable for major visual distinctions, Ridge achieves extremely rapid training with closed-form mathematical guarantees.
   - **XGBoost** fits an ensemble of axis-aligned decision tree splits optimizing multiclass cross-entropy gradient statistics. It can capture non-linear feature interactions between specific channels of the 1280-d representation.

2. **Probability Calibration:**
   - **XGBoost** outputs valid softmax probabilities directly via `objective='multi:softprob'`.
   - **Ridge Classifier** natively outputs unbounded margin decision scores ($z W^*$). Probabilities require post-hoc calibration (such as Platt Sigmoid scaling or temperature-scaled Softmax). With small test sample counts, decision scores should be treated as relative margins rather than calibrated probabilities.

---

### 5. Verification Checklist for Phase 4
- [x] Both models trained on identical 1280-d MobileNetV2 embeddings.
- [x] Both models evaluated on the exact same untouched test split.
- [x] Zero validation or test samples used during classifier training.
- [x] Scikit-Learn `Pipeline` encapsulates `StandardScaler` to prevent feature leakage.
- [x] Confusion matrix plots generated: [`xgb_confusion_matrix.png`](../../../ai-service/data/reports/xgb_confusion_matrix.png), [`ridge_confusion_matrix.png`](../../../ai-service/data/reports/ridge_confusion_matrix.png).
- [x] Full per-sample prediction audit exported to [`test_predictions.csv`](../../../ai-service/data/reports/test_predictions.csv).

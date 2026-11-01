# Uncertainty Quantification and Prediction Review Policy
## Pomegranate Crop Disease Detection and Intelligent Advisory System (Phase 5)

---

### 1. Architectural Motivation and Agricultural Biosecurity

In agricultural computer vision, an incorrect high-confidence disease classification can lead a farmer to apply ineffective or harmful chemical treatments, fail to contain a devastating pathogen (such as *Xanthomonas axonopodis pv. punicae* causing Bacterial Blight), or incur substantial economic losses.

Conventional deep learning models often exhibit overconfident misclassifications on out-of-distribution (OOD) field samples, varying illumination, or novel disease manifestations. To provide **trustworthy, fault-tolerant agricultural decision support**, this system implements a multi-tiered **Uncertainty Quantification and Disagreement Policy** before any diagnostic output is surfaced.

```text
+---------------------------------------------------------------------------------------------------+
|                                   INCOMING IMAGE & FIELD DATA                                     |
+-------------------------------------------------+-------------------------------------------------+
                                                  |
                                                  v
                                    [ Input Integrity Check ]
                                   /                         \
                             (Valid)                        (Corrupt/Blank)
                               /                                   \
                              v                                     v
                 [ Feature Extraction & Dual Inference ]       [ INVALID_INPUT ]
                 - MobileNetV2 GAP (1280-d)
                 - Model A: XGBoost (Probabilities & Entropy)
                 - Model B: Ridge (Linear Decision Margins)
                              |
                              v
                [ Dual Classifier Concordance Check ]
                Is y_pred(XGBoost) == y_pred(Ridge)?
                             /                     \
                          (Yes)                    (No)
                           /                         \
                          v                           v
              [ Threshold Validation ]       [ REVIEW_REQUIRED ]
              - XGB Conf >= 0.70?            (Disagreement Flag)
              - Shannon Entropy <= 1.50 bits?
              - Margin Gap >= 0.10?
                     /            \
                  (Pass)         (Fail)
                   /                \
                  v                  v
        [ PREDICTION_ACCEPTED ]  [ REVIEW_REQUIRED ]
        (Automated Diagnosis)    (Escalate to Agronomist)
```

---

### 2. Decision Status Taxonomy

The prediction decision module (`DecisionEngine`) evaluates both models and maps every query to one of four deterministic outcomes:

| Decision Status | Condition Description | System Action | UI / Farmer Presentation |
| :--- | :--- | :--- | :--- |
| `PREDICTION_ACCEPTED` | 1. Input image passes blur, brightness, and format checks.<br>2. XGBoost and Ridge predict the exact same class.<br>3. XGBoost top probability $P_{\max} \ge \tau_{\text{conf}}$ (0.70).<br>4. Predictive entropy $H(P) \le \tau_{\text{entropy}}$ (1.50 bits).<br>5. Ridge margin gap $\Delta_{\text{margin}} \ge 0.10$. | Diagnosis accepted. Generates bilingual advisory and Grad-CAM heatmap. | Displays accepted disease card, agreement badge, confidence score, and ICAR-NRCP guidance. |
| `REVIEW_REQUIRED` | Any of the following safety failures:<br>• Models disagree ($\hat{y}_{\text{XGB}} \ne \hat{y}_{\text{Ridge}}$).<br>• Confidence is marginal ($P_{\max} < 0.70$).<br>• High entropy / ambiguous distribution ($H(P) > 1.50$).<br>• Ridge decision margins are narrow ($\Delta_{\text{margin}} < 0.10$). | Diagnosis withheld. Case routed to agricultural extension expert review queue. | Informs farmer: *"Diagnosis uncertain or ambiguous. Flagged for agricultural expert review."* Displays dual model predictions for transparency without committing to an auto-diagnosis. |
| `INVALID_INPUT` | Image is corrupt, missing, unreadable, has invalid dimensions, contains non-finite pixels, or is completely uniform/blank ($\sigma_{\text{img}} < 1.0$). | Halts inference immediately. No models evaluated. | Prompts farmer: *"Please upload a clear, focused photograph of the affected pomegranate leaf or fruit."* |
| `MODEL_ERROR` | Model outputs non-finite values (NaN / Inf), invalid probability sums ($\sum p_i \ne 1.0$), or incompatible tensor shapes. | Logs critical system exception with full diagnostic trace. | Prompts farmer: *"Diagnostic service temporarily unavailable. System engineers notified."* |

---

### 3. Quantitative Uncertainty Metrics

#### 3.1 XGBoost Softmax Probabilities and Predictive Entropy
Model A optimizes a multiclass cross-entropy loss with softmax outputs:
$$P_{\text{XGB}}(Y = c \mid z) = \frac{\exp(\hat{y}_c(z))}{\sum_{k=1}^C \exp(\hat{y}_k(z))}$$

1. **Top Confidence ($P_{\max}$):**
   $$P_{\max} = \max_{c \in \{1, \dots, C\}} P_{\text{XGB}}(Y = c \mid z)$$
2. **Shannon Predictive Entropy ($H(P)$):**
   Predictive entropy measures the dispersion or spread of probability across all candidate classes:
   $$H(P) = -\sum_{c=1}^C P_c \log_2(P_c + \epsilon), \quad \epsilon = 10^{-12}$$
   - For 5 classes, minimum entropy is $0.0$ bits (100% confidence in a single class).
   - Maximum entropy is $\log_2(5) \approx 2.322$ bits (completely uniform uncertainty: $20\%$ per class).
   - Any distribution with $H(P) > 1.50$ bits indicates substantial ambiguity across multiple classes and triggers `REVIEW_REQUIRED`.

> [!NOTE]
> **High Confidence $\ne$ Correctness:** In small-sample regimes, gradient boosted trees can assign high softmax probabilities to an out-of-distribution sample. Predictive entropy and dual-model concordance provide essential orthogonal safety checks.

#### 3.2 Ridge Classifier Decision Margins
Model B fits an analytical $L_2$-regularized linear hyperplane:
$$d_c(z) = \tilde{z} W_c^* + b_c$$
Where $\tilde{z}$ is the standardized MobileNetV2 embedding.

- **Margin Scores are NOT Probabilities:** Raw decision scores $d_c(z)$ are signed geometric distances to the separating hyperplanes. They can be negative, zero, or exceed 1.0. The system strictly isolates Ridge decision margins from XGBoost probabilities.
- **Top Margin Gap ($\Delta_{\text{margin}}$):**
  $$\Delta_{\text{margin}} = d_{(1)} - d_{(2)}$$
  Where $d_{(1)}$ is the highest score and $d_{(2)}$ is the second-highest score. A narrow gap ($\Delta_{\text{margin}} < 0.10$) signals that the embedding lies close to the decision boundary between two classes.
- **Heuristic Margin Mapping:** For exploratory comparison only, decision margins are converted via temperature-scaled softmax ($T=2.0$):
  $$p_{\text{heuristic}}(c) = \frac{\exp(d_c / T)}{\sum_k \exp(d_k / T)}$$
  This heuristic is prominently labeled: *"Uncalibrated temperature-scaled softmax; NOT a true probability."*

---

### 4. Threshold Policy and Small-Data Safeguards

The system encapsulates all decision parameters inside the `ThresholdPolicy` class:

| Parameter Name | Provisional Default | Rationale & Constraint |
| :--- | :---: | :--- |
| `min_xgb_confidence` | `0.70` | Requires at least 70% confidence for automated acceptance. Below this, human review is mandatory. |
| `max_entropy` | `1.50 bits` | Rejects distributions where uncertainty exceeds 64% of theoretical maximum ($2.322$ bits). |
| `min_ridge_margin_gap`| `0.10` | Enforces a minimum geometric buffer between top class and runner-up hyperplane. |
| `require_agreement` | `True` | Forces `REVIEW_REQUIRED` whenever XGBoost and Ridge predict different disease classes. |

#### Small-Dataset Academic Disclaimer
All threshold values are designated **PROVISIONAL**. Because the current verified dataset contains 20 ground-truth field images (5 test samples), thresholds have **NOT been retrofitted or over-optimized on the test partition**. Instead, conservative values have been chosen to intentionally favor false-rejection (routing to human agronomist) over false-acceptance (risking erroneous farm treatment).

---

### 5. Mandatory Safety Advisory Directive

Every prediction payload returned by the system embeds the following non-negotiable agricultural safety mandate:

> **SAFETY MANDATE:**<br>
> Model predictions provide computer vision assistance and do NOT constitute an automatic chemical or pesticide prescription. Always consult an authorized ICAR-NRCP or state agricultural extension officer before applying chemical treatments.

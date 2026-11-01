# Low-Level Design (LLD)
## Pomegranate Crop Disease Detection and Intelligent Advisory System

### 1. Mathematical Formulations and Algorithmic Core

#### 1.1 MobileNetV2 Feature Extraction
MobileNetV2 uses depthwise separable convolutions with inverted residuals and linear bottlenecks.
For an input image $X \in \mathbb{R}^{224 \times 224 \times 3}$:
1. Preprocessing maps pixel intensities from $[0, 255]$ to $[-1, 1]$:
   $$\tilde{X} = \frac{X}{127.5} - 1.0$$
2. Let $f_{\theta}(X)$ denote the feature extractor up to the final convolutional layer outputting a feature map tensor $A \in \mathbb{R}^{7 \times 7 \times 1280}$.
3. Global Average Pooling (GAP) reduces spatial dimensions $(H \times W = 7 \times 7)$ to a 1D embedding vector $z \in \mathbb{R}^{1280}$:
   $$z_c = \frac{1}{7 \times 7} \sum_{i=1}^7 \sum_{j=1}^7 A_{i, j, c}, \quad \forall c \in \{1, \dots, 1280\}$$
4. The resulting embedding $z$ serves as the input feature vector to both XGBoost and Ridge Classifier.

---

#### 1.2 Model A: XGBoost Multiclass Classification
XGBoost trains an ensemble of $K$ additive regression trees to optimize a multiclass softmax objective:
$$\mathcal{L}^{(t)} = \sum_{i=1}^N l\left(y_i, \hat{y}_i^{(t-1)} + f_t(z_i)\right) + \Omega(f_t)$$
Where the regularization term penalizes model complexity:
$$\Omega(f) = \gamma T + \frac{1}{2} \lambda \sum_{j=1}^T w_j^2$$
For $C$ disease classes, class probabilities are given by the softmax transformation:
$$P_{\text{XGB}}(Y = c \mid z) = \frac{\exp(\hat{y}_c(z))}{\sum_{k=1}^C \exp(\hat{y}_k(z))}$$
The predicted class is:
$$\hat{y}_{\text{XGB}} = \arg\max_{c \in \{1,\dots,C\}} P_{\text{XGB}}(Y = c \mid z)$$

---

#### 1.3 Model B: Ridge Classifier with Platt Scaling Calibration
Ridge Classifier minimizes the L2-penalized sum of squared residuals:
$$\min_{W} \| Z W - Y \|_2^2 + \alpha \| W \|_2^2$$
Where $Z \in \mathbb{R}^{N \times 1280}$ is the standardized design matrix, $Y \in \mathbb{R}^{N \times C}$ is the one-hot target matrix, and $\alpha > 0$ is the regularization parameter.
The closed-form analytical solution is:
$$W^* = (Z^T Z + \alpha I)^{-1} Z^T Y$$
The raw decision function vector for an unseen embedding $z$ is:
$$d(z) = z W^*$$
**Platt Scaling / Calibrated Probabilities:**<br>
Because raw decision scores $d_c(z)$ are uncalibrated margins, we calibrate them into well-founded probabilities using fitted logistic Sigmoid parameters $(A_c, B_c)$ or Softmax calibration:
$$P_{\text{Ridge}}(Y = c \mid z) = \frac{\exp(A_c d_c(z) + B_c)}{\sum_{k=1}^C \exp(A_k d_k(z) + B_k)}$$
The predicted class is:
$$\hat{y}_{\text{Ridge}} = \arg\max_{c \in \{1,\dots,C\}} d_c(z)$$

---

#### 1.4 Uncertainty Quantification and OOD Rejection
A prediction is marked as `CONFIDENT` if and only if all three safety conditions are satisfied:
1. **Classifier Concordance:**
   $$\hat{y}_{\text{XGB}} = \hat{y}_{\text{Ridge}}$$
2. **Confidence Threshold:**
   $$\max_c P_{\text{XGB}}(Y = c \mid z) \ge \tau_{\text{conf}} \quad (\text{Default } \tau_{\text{conf}} = 0.75)$$
3. **Shannon Entropy Bound:**
   $$H(P) = -\sum_{c=1}^C P_c \log_2(P_c) \le \tau_{\text{entropy}}$$
If any condition fails, the system outputs:
$$\text{Status} = \text{UNCERTAIN}, \quad \text{RouteTo} = \text{Agricultural Expert Review}$$

---

#### 1.5 Explainable AI: Grad-CAM Formulation
To explain the CNN feature activation for the predicted disease class $c$:
1. Let $A^k$ be the $k$-th feature map of the final convolutional layer of MobileNetV2 (`out_relu`).
2. The importance weight $\alpha_k^c$ is computed by global average pooling the gradients of class score $S_c$ with respect to $A^k$:
   $$\alpha_k^c = \frac{1}{U \times V} \sum_{i=1}^U \sum_{j=1}^V \frac{\partial S_c}{\partial A_{i, j}^k}$$
3. The heat map $L_{\text{Grad-CAM}}^c$ is computed via a rectified linear combination:
   $$L_{\text{Grad-CAM}}^c = \text{ReLU}\left(\sum_k \alpha_k^c A^k\right)$$
4. The map is upsampled to $224 \times 224$, normalized to $[0, 1]$, and overlaid with a colormap (e.g., JET or INFERNO) onto the original image.

---

#### 1.6 Disease Severity Estimation Formulation
1. **Plant Canopy / Fruit Mask ($M_{\text{tissue}}$):**<br>
   Convert image to HSV and Otsu thresholding to segment pomegranate leaf/fruit tissue from the background:
   $$M_{\text{tissue}}(x, y) = \begin{cases} 1 & \text{if pixel }(x, y) \in \text{pomegranate tissue} \\ 0 & \text{otherwise} \end{cases}$$
2. **Lesion Mask ($M_{\text{lesion}}$):**<br>
   Segment necrosis, brown spots, or water-soaked lesions:
   $$M_{\text{lesion}}(x, y) = \begin{cases} 1 & \text{if }(x, y) \in M_{\text{tissue}} \land \text{color matches necrotic profile} \\ 0 & \text{otherwise} \end{cases}$$
3. **Affected Area Percentage:**
   $$\text{Severity Percentage } (\%) = \left( \frac{\sum_{x, y} M_{\text{lesion}}(x, y)}{\sum_{x, y} M_{\text{tissue}}(x, y)} \right) \times 100$$
4. **Severity Grade Classification:**
   - **Healthy / Clean:** $0\%$
   - **Mild (Stage I):** $0.1\% - 10\%$
   - **Moderate (Stage II):** $10.1\% - 25\%$
   - **Severe (Stage III):** $> 25\%$

---

### 2. Spring Boot Backend Class Architecture

```mermaid
classDiagram
    class ScanController {
        +uploadAndAnalyze(MultipartFile, String organ, String plotId) ResponseEntity~ScanResponseDTO~
        +getScanById(Long id) ResponseEntity~ScanResponseDTO~
        +getUserScans(Pageable) ResponseEntity~Page~ScanResponseDTO~~
        +compareScans(Long idA, Long idB) ResponseEntity~ComparisonDTO~
    }

    class AIServiceClient {
        -WebClient webClient
        +callAIPredict(byte[] imageBytes, String organ) AIPredictionResponse
        +checkHealth() boolean
    }

    class ScanService {
        -ScanRepository scanRepo
        -PredictionRepository predRepo
        -FileStorageService storageService
        -AIServiceClient aiClient
        +processScan(MultipartFile file, User user, String organ, String plotId) Scan
        +compareObservations(Long idA, Long idB) ComparisonResult
    }

    class ReportService {
        -ScanRepository scanRepo
        -AdvisoryRepository advRepo
        +generatePdfReport(Long scanId, String lang) byte[]
    }

    class Scan {
        +Long id
        +User user
        +String imagePath
        +String organType
        +String plotIdentifier
        +ScanStatus status
        +LocalDateTime createdAt
    }

    class Prediction {
        +Long id
        +Scan scan
        +String xgbPredictedClass
        +Double xgbConfidence
        +String ridgePredictedClass
        +Double ridgeConfidence
        +Boolean classifiersAgreed
        +Boolean isUncertain
        +String heatmapPath
    }

    class SeverityResult {
        +Long id
        +Scan scan
        +Double affectedPercentage
        +String severityGrade
    }

    class Advisory {
        +Long id
        +String diseaseKey
        +String language
        +String symptoms
        +String preventiveMeasures
        +String culturalPractices
        +String chemicalGuidance
        +String trustedSource
    }

    ScanController --> ScanService
    ScanService --> AIServiceClient
    ScanService --> Scan
    Scan "1" *-- "1" Prediction
    Scan "1" *-- "1" SeverityResult
    ReportService --> Scan
    ReportService --> Advisory
```

---

### 3. FastAPI Python AI Microservice Architecture

```text
ai-service/
├── app/
│   ├── main.py                     # FastAPI application factory & router mounting
│   ├── core/
│   │   ├── config.py               # Settings (Pydantic, model paths, thresholds)
│   │   └── security.py             # Optional API key guard
│   ├── api/
│   │   ├── v1/
│   │   │   ├── endpoints.py        # /predict, /explain, /severity, /health
│   │   │   └── schemas.py          # Pydantic Request/Response models
│   ├── preprocessing/
│   │   ├── image_loader.py         # Format validator, integrity check
│   │   └── quality_checker.py      # Laplacian blur variance, brightness audit
│   ├── features/
│   │   └── extractor.py            # Pretrained MobileNetV2 GAP extractor
│   ├── models/
│   │   ├── xgb_model.py            # XGBoost serialization & inference wrapper
│   │   └── ridge_model.py          # Ridge Classifier & Platt calibrator wrapper
│   ├── evaluation/
│   │   ├── uncertainty.py          # Confidence & agreement gating
│   │   └── metrics.py              # Precision, Recall, F1, Confusion Matrix
│   ├── explainability/
│   │   └── gradcam.py              # Gradient Class Activation Mapping
│   ├── severity/
│   │   └── estimator.py            # Color-space canopy & lesion segmentation
│   └── advisory/
│       └── knowledge_base.py       # Bilingual ICAR-NRCP verified guidance
└── requirements.txt
```

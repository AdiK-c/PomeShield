# Explainable AI (XAI) Technical Specification
## Pomegranate Crop Disease Detection and Intelligent Advisory System (Phase 5)

---

### 1. Architectural Philosophy and Objectives

In medical and agricultural AI systems, black-box predictions undermine expert confidence and prevent accountability. A farmer or agronomist must understand:
1. **Visual Localization:** *Which anatomical regions of the fruit or leaf influenced the neural network's visual decision?*
2. **Feature Significance:** *Which latent channels in the deep feature representation drove the downstream classifier's margin?*

This system implements a three-part explainability framework designed specifically for its hybrid architecture:
1. **Grad-CAM (Gradient-weighted Class Activation Mapping):** Reconnects MobileNetV2 convolutional feature maps to downstream classification scores.
2. **Linear Margin Contributions:** Decomposes Ridge Classifier decision margins into per-dimension feature attributions.
3. **Ensemble Feature Importance:** Surfaces tree split gain and frequency metrics from XGBoost.

---

### 2. Grad-CAM for CNN Feature Extractor + Linear Head

#### 2.1 Theoretical Formulation
Standard Grad-CAM operates on an end-to-end differentiable CNN with a softmax layer. In our decoupled architecture:
- MobileNetV2 acts as a frozen feature extractor up to the final convolutional layer:
  $$A = f_{\text{conv}}(X) \in \mathbb{R}^{7 \times 7 \times 1280} \quad (\text{Layer: } \texttt{out\_relu})$$
- Global Average Pooling (GAP) reduces the spatial dimensions:
  $$z_d = \frac{1}{49} \sum_{i=1}^7 \sum_{j=1}^7 A_{i, j, d}, \quad \forall d \in \{0, \dots, 1279\}$$
- Downstream, the Ridge Classifier Pipeline standardizes $z$ and computes the linear margin score for target class $c$:
  $$S_c(z) = \sum_{d=0}^{1279} W_{c, d} \cdot \left( \frac{z_d - \mu_d}{\sigma_d} \right) + b_c$$

Because the entire operation from convolutional activation tensor $A$ to class score $S_c$ is linear, the gradient with respect to any spatial activation $A_{i, j, d}$ is constant:
$$\frac{\partial S_c}{\partial A_{i, j, d}} = \frac{W_{c, d}}{49 \cdot \sigma_d}$$

The Grad-CAM channel importance weight $\alpha_d^c$ (spatially pooled gradient) is:
$$\alpha_d^c = \frac{1}{49} \sum_{i=1}^7 \sum_{j=1}^7 \frac{\partial S_c}{\partial A_{i, j, d}} = \frac{W_{c, d}}{\sigma_d}$$

The rectified linear activation map before upsampling is:
$$L_{\text{Grad-CAM}}^c(i, j) = \text{ReLU}\left( \sum_{d=0}^{1279} \alpha_d^c \cdot A_{i, j, d} \right)$$

#### 2.2 Image Processing Pipeline and Alignment
1. **Rectification (ReLU):** Retains only features that have a positive correlation with the target class; features that decrease the target margin are discarded.
2. **Normalization:** The $7 \times 7$ heatmap is min-max normalized to $[0.0, 1.0]$.
3. **Bilinear Upsampling:** Scaled from $(7, 7)$ to $(224, 224)$ using bilinear interpolation to match the input image coordinate grid.
4. **Colormap Rendering:** Mapped to an RGB pseudocolor representation using the standard `JET` colormap (blue = low activation, yellow/red = peak saliency).
5. **Alpha Blending:** Overlaid onto the original RGB image:
   $$I_{\text{overlay}} = (1 - \alpha) \cdot I_{\text{RGB}} + \alpha \cdot I_{\text{heatmap}}, \quad \alpha = 0.40$$

```text
Input Image (224x224x3) ---> MobileNetV2 out_relu (7x7x1280) ---> Ridge Weights W_c / sigma
                                            |                             |
                                            +------------(+)--------------+
                                                          |
                                                    ReLU + Linear Comb
                                                          |
                                                          v
                                                  Heatmap (7x7)
                                                          |
                                                 Bilinear Upsampling
                                                          |
                                                          v
                                                  Heatmap (224x224)
                                                          |
                                                    Colormap Overlay
                                                          |
                                                          v
                                              Diagnostic Heatmap Image
```

---

### 3. Ridge Linear Feature Contributions

For an input embedding $z \in \mathbb{R}^{1280}$:
1. Standardized representation: $\tilde{z}_d = \frac{z_d - \mu_d}{\sigma_d}$.
2. The total decision margin is decomposed into individual dimensional contributions:
   $$S_c(z) = b_c + \sum_{d=0}^{1279} C_{c, d}, \quad \text{where } C_{c, d} = W_{c, d} \cdot \tilde{z}_d$$
3. **Top Positive Features:** Dimensions where $C_{c, d}$ is largest positive, actively pulling the decision toward class $c$.
4. **Top Negative Features:** Dimensions where $C_{c, d}$ is largest negative, pushing the decision away from class $c$.

---

### 4. XGBoost Ensemble Feature Importance

XGBoost outputs global feature importance metrics across its additive tree ensemble:
- **Gain:** Average training loss reduction brought by splits on feature dimension $d$.
- **Frequency / Weight:** Number of times feature $d$ is selected as a split criterion across all trees.

In our shallow trees (`max_depth=2`, `n_estimators=30`), only the most salient dimensions of the 1280-d representation are utilized. For an individual sample, we compute the sample-specific weighted activation:
$$\text{Activation}_d = z_d \times \text{Importance}_d$$

---

### 5. Mandatory Botanical and Biological Limitations

> [!CAUTION]
> **CRITICAL SCIENTIFIC CAVEAT ON CNN FEATURE EXPLANATIONS:**<br>
> 1. **Latent Representation vs. Botanical Symptoms:**<br>
>    Feature indices ($0$ to $1279$) represent abstract continuous channels in the ImageNet-pretrained latent space. They do **NOT** map one-to-one to human-interpretable botanical symptoms (such as "black circular spot", "yellow halo", or "water-soaked margin").
> 2. **Correlation vs. Causation:**<br>
>    High feature importance or strong Grad-CAM heat indicates mathematical reliance by the statistical model, **NOT** a biological cause of pomegranate pathology.
> 3. **Grad-CAM Coarseness:**<br>
>    Because the final convolutional layer has a spatial grid of $7 \times 7$ pixels, Grad-CAM highlights coarse macroscopic regions (receptive field $\approx 32 \times 32$ pixels per cell), not individual microscopic fungal hyphae or bacterial exudates.

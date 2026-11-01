# Disease Severity Estimation: Data Requirements & Feasibility Assessment
## Pomegranate Crop Disease Detection and Intelligent Advisory System (Phase 5)

---

### 1. Executive Feasibility Assessment Summary

| Component | Status in Active Repository | Implementation Action |
| :--- | :---: | :--- |
| **Categorical Disease Classification** | Available & Verified (20 original images across 5 classes) | Implemented in Phases 2–4 (XGBoost vs. Ridge Classifier) |
| **Pixel-Level Lesion Mask Annotations** | **UNAVAILABLE** (0 annotated images) | Safely return `SEVERITY_UNAVAILABLE` |
| **Clinical Severity Stage Grades** | **UNAVAILABLE** (0 expert stage labels) | Withhold severity percentage calculations |
| **Candidate Source 4 (Mendeley `hxwjmhr4r8/1`)** | 5.15 GB ZIP (Audited in Phase 2, not yet ingested) | Documented for future data curation phase |

---

### 2. Scientific Integrity Principles: Why Severity Cannot Be Inferred from Classifier Confidence

In many basic computer vision projects, authors mistakenly treat **classifier confidence** (e.g., $P_{\text{XGB}}(\text{Bacterial Blight}) = 0.92$) as a proxy for **disease severity** (e.g., claiming 92% infection).

This is a **fundamental scientific error**:
1. **Confidence $\ne$ Severity:**<br>
   A pomegranate fruit with a single $2\,\text{mm}$ bacterial spot can be classified as Bacterial Blight with $99\%$ confidence. Its actual anatomical severity is **less than $1\%$ of the surface area** (Stage I - Mild). Conversely, a heavily blighted fruit with atypical necrotic discoloration might yield lower classifier confidence ($65\%$) due to visual ambiguity, while having **$>40\%$ surface necrosis** (Stage III - Severe).
2. **Fabrication Prohibition:**<br>
   Deriving disease severity grades from image-level class labels without ground-truth masks or expert clinical scores constitutes scientific fabrication. In accordance with IEEE and ICAR-NRCP research standards, the system explicitly returns `SEVERITY_UNAVAILABLE`.

---

### 3. Specification of Required Annotations for Future Training

To train and validate an automated disease severity estimation engine in a future phase, a curated dataset must supply the following four levels of ground truth:

#### 3.1 Pixel-Level Organ Canopy Mask ($M_{\text{tissue}}$)
- **Format:** Binary 2D mask $\in \{0, 1\}^{H \times W}$ or COCO polygon coordinates.
- **Definition:** Segments the complete exterior boundary of the pomegranate fruit or leaf, separating plant tissue from background soil, sky, branches, or hands.
- **Mathematical Role:** Acts as the denominator ($\text{Area}_{\text{total}}$) for surface percentage calculations.

#### 3.2 Pixel-Level Necrotic Lesion Mask ($M_{\text{lesion}}$)
- **Format:** Binary 2D mask $\in \{0, 1\}^{H \times W}$.
- **Definition:** Segments all visual necrotic lesions, chlorotic margins, water-soaked oily spots, or fungal fruit rots belonging to the specific disease.
- **Mathematical Role:** Acts as the numerator ($\text{Area}_{\text{lesion}}$).

#### 3.3 Affected Area Surface Percentage
Calculated directly from the validated pixel masks:
$$\text{Affected Area Percentage } (\%) = \left( \frac{\sum_{x=1}^H \sum_{y=1}^W M_{\text{lesion}}(x, y)}{\sum_{x=1}^H \sum_{y=1}^W M_{\text{tissue}}(x, y)} \right) \times 100$$

#### 3.4 ICAR-NRCP Standardized Clinical Severity Grading Scale

Ground-truth clinical grades must be assigned by accredited agricultural extension plant pathologists following the National Research Centre on Pomegranate (ICAR-NRCP) standardized scale:

| Severity Grade | Lesion Surface Area % | Clinical Description & Symptom Profile | Agronomic Action Level |
| :--- | :---: | :--- | :--- |
| **Healthy / Clean (Stage 0)** | $0.0\%$ | No visible lesions, spot-free pericarp, uniform color. | Preventative monitoring |
| **Mild (Stage I)** | $0.1\% - 10.0\%$ | Isolated, non-coalescing pinhead spots ($< 3\,\text{mm}$). | Cultural control & bio-fungicide |
| **Moderate (Stage II)** | $10.1\% - 25.0\%$ | Coalescing necrotic spots, visible cracking on fruit rind. | Targeted chemical spray & sanitation |
| **Severe (Stage III)** | $> 25.0\%$ | Extensive necrotic blight, deep rind necrosis, fruit cracking/rot. | Crop quarantine & immediate culling |

---

### 4. Software Architecture Interface: `SeverityEstimatorInterface`

To ensure modularity and seamless integration when annotated data becomes available, the system defines an extensible interface in [`ai-service/src/severity/severity_interface.py`](../ai-service/src/severity/severity_interface.py):

```python
class SeverityEstimatorInterface(ABC):
    @abstractmethod
    def estimate_severity(self, image: np.ndarray, predicted_class: str) -> SeverityResult:
        pass
```

The active production class `DefaultSeverityEstimator` strictly implements this contract:
1. For healthy fruits, it returns `status="SEVERITY_ESTIMATED"`, `affected_area_percentage=0.0`, `severity_grade="Healthy / Clean"`.
2. For diseased fruits, it returns `status="SEVERITY_UNAVAILABLE"`, `is_estimated=False`, `affected_area_percentage=None`, and bundles the complete list of required annotation types for agronomist reference.

---

### 5. Candidate Source 4 Evaluation Plan (Deferred Work)

In Phase 2, Mendeley dataset `hxwjmhr4r8/1` (5.15 GB ZIP, CC BY 4.0, direct Mendeley CDN) was identified as a candidate containing pomegranate disease severity annotations.

**Prerequisites Before Ingestion:**
1. Download archive with full SHA-256 integrity verification.
2. Unpack in an isolated sandbox directory (`ai-service/data/raw/severity/candidate4/`).
3. Audit image formats, resolution consistency, and label schemas.
4. Verify whether annotations exist as pixel-level masks, bounding boxes, or ordinal stage grades.
5. Check for split purity and zero hash leakage against existing training/val/test partitions.

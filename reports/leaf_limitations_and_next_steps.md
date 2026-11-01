# PomeShield Leaf Health & Pest Track — Limitations & Next Steps

**System:** PomeShield AI Diagnostic Platform<br>
**Document Type:** Risk Audit, Agronomic Caveats & Engineering Next Steps<br>
**Date:** October 29, 2026<br>
**Status:** Candidate Models Evaluated — Not Yet Deployed<br>

---

## 1. Technical & Dataset Limitations

### 1.1 Specimen Independence & Grouping Limitation
- **Context:** The source benchmark dataset (*Birjand Native Plants Leaves Dataset*) numbers files sequentially per capture session.
- **Limitation:** While near-duplicate images and burst series were clustered to prevent identical leaves crossing into the test split, tree-level specimen IDs were not recorded in the original field photography.
- **Classification:** Validation is formally designated as **session-level holdout validation** rather than guaranteed tree-independent cross-orchard validation.

### 1.2 Pathological vs. Entomological Scope
- **Trained Classes:** The candidate leaf models classify three specific foliar conditions: `healthy_leaf`, `aphid_infestation`, and `leaf_cutting_bee_damage`.
- **Unsupported Foliar Diseases:** Serious foliar spot diseases (*Xanthomonas axonopodis pv. punicae*, *Colletotrichum gloeosporioides*, *Cercospora punicae*, *Alternaria alternata* on leaves) are **completely absent** from this training set.
- **Safety Rule:** The system must never extrapolate aphid or bee damage models to diagnose fungal or bacterial leaf spots. Any suspected foliar spot must be routed to expert agronomist review.

### 1.3 Geographic & Agro-Ecological Boundary
- The dataset was collected in arid/semi-arid orchards of Eastern Iran. While *Aphis punicae* and *Megachile* bees exhibit universal damage morphology, differences in pomegranate cultivars (e.g., *Bhagwa*, *Arakta*, *Ganesh* in India vs. *Shisheh-Kab* in Iran) may introduce slight distribution shifts in leaf cuticle thickness and pigmentation.

### 1.4 Model Scores vs. Posterior Probabilities
- Ridge Classifier decision scores represent geometric signed distances from separating hyperplanes, **not calibrated posterior probabilities**.
- In the UI and reports, all model scores must be presented transparently as **decision scores**.

---

## 2. Agronomic & Pollinator Safety Mandates

### 2.1 Beneficial Pollinator Protection (*Megachile spp.*)
- Leaf-cutting bees are solitary, non-pest pollinators vital for pomegranate cross-pollination and fruit set.
- **Critical Policy:** PomeShield advisories explicitly prohibit chemical insecticide recommendations for leafcutter bee cutouts. Foliar damage is cosmetic and accounts for negligible canopy loss. Chemical spraying kills the bees, reducing orchard yield.

### 2.2 Dual-Model Disagreement Safeguard
- In the holdout test evaluation, XGBoost misclassified 2 aphid images with low colony density as healthy, while Ridge correctly classified them.
- Because the models disagreed, the Decision Engine correctly triggered `REVIEW_REQUIRED`. This dual-model gating policy must be strictly maintained to catch subtle pest outbreaks.

---

## 3. Next Steps (Pending User Approval)

The candidate models are currently safely isolated under:
`ai-service/models/leaf/candidate/`

To transition this candidate into active service when approved:
1. **Model Promotion:** Copy candidate artifacts to `ai-service/models/leaf/` and initialize a dedicated `PomegranateLeafPredictor` in FastAPI.
2. **Dynamic Organ Dispatch:** Wire FastAPI `/api/v1/predict?organ=LEAF` to load and execute the leaf predictor on demand.
3. **Agronomist Canary Testing:** Run parallel shadow inference on real farmer leaf submissions to collect agronomist feedback before general release.
4. **Curation of Foliar Disease Ground-Truth:** Partner with ICAR-NRCP to curate verified foliar bacterial blight and anthracnose leaf datasets before adding foliar pathogens to the automated leaf taxonomy.

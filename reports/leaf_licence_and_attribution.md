# Leaf Dataset Licence, Provenance & Attribution Report

**System:** PomeShield AI Diagnostic Platform<br>
**Report Date:** October 29, 2026<br>
**Audited Dataset:** Birjand Native Plants Leaves Dataset (BNPL) — Pomegranate Subset<br>
**Origin:** `[local archive directory - not included in repository]`<br>
**Ingestion Target:** `[local dataset directory - excluded from repository]`<br>

---

## 1. Dataset Origin & Academic Provenance

The images within the downloaded archive originate from the **Birjand Native Plants Leaves (BNPL) Dataset**, an academic benchmark dataset constructed for computer vision research in automated plant disease and pest detection.

### 1.1 Formal Academic Publication
- **Title:** *BNPL-Dataset: A New Benchmark Dataset for Visual Disease Detection of Barberry, Jujube, and Pomegranate Trees*
- **Journal:** *Journal of AI and Data Mining* (JAIDM), Vol. 11, No. 2, 2023.
- **Affiliated Institutions:**
  - Department of Computer Engineering, University of Birjand, Birjand, Iran.
  - Faculty of Computer Engineering and Information Technology, Shahrood University of Technology, Shahrood, Iran.
- **Geographical Collection Site:** Commercial orchards and research stations located in the South Khorasan province (Birjand region), an arid to semi-arid agro-ecological zone in Eastern Iran where pomegranate (*Punica granatum* L.), barberry (*Berberis vulgaris* L.), and jujube (*Ziziphus jujuba* Mill.) are strategic crops.
- **Digital Object Identifier (DOI) / Publication Index:** JAIDM ISSN: 2322-5211 (Online: 2383-0700).

---

## 2. Licensing Terms & Usage Permissions

### 2.1 Distribution License
The dataset is publicly hosted and indexed on Kaggle and academic repositories under the **Creative Commons Attribution 4.0 International (CC BY 4.0)** license / Open Data Commons Attribution (ODC-By).

Under these terms:
- **Sharing:** Permitted to copy, redistribute, and stage the material in any medium or format.
- **Adaptation:** Permitted to clean, transform, extract features, and build machine learning models upon the data.
- **Attribution Requirement:** Appropriate credit must be given, with a link to the license and an indication of whether modifications were made.
- **Non-Endorsement:** Using the dataset does not imply that the original authors endorse the downstream application.

### 2.2 Commercial vs. Research Scope
- **Academic Research & Demonstration:** Fully authorized for training and benchmarking within PomeShield's research and diagnostic modules.
- **Commercial Deployment Disclaimer:** In commercial agricultural decision-support systems, redistributing raw imagery requires maintaining author notices. Diagnostic models trained on this data must display explicit disclaimers regarding geographic, cultivar, and climatic generalizability.

---

## 3. Scope, Boundaries & Botanical Limitations

### 3.1 Geographic and Cultivar Specificity
- The images represent Iranian pomegranate cultivars grown under arid orchard conditions. While leaf morphology, *Aphis punicae* pests, and *Megachile* leaf-cutting bees are cosmopolitan across pomegranate growing regions (including India, the Mediterranean, and California), slight visual variations in canopy density, leaf pigmentation, and background soil color may exist.

### 3.2 Entomological vs. Pathological Scope
- **Present Categories:** Healthy vegetative tissue, aphid infestation (*Aphis punicae*), and leafcutter bee cutout damage (*Megachile spp.*).
- **Absent Categories:** Bacterial blight (*Xanthomonas axonopodis pv. punicae*), anthracnose (*Colletotrichum gloeosporioides*), cercospora spot, and alternaria blight on leaves.
- **Mandate:** Models trained on this dataset must **never** extrapolate these three leaf classes to foliar fungal/bacterial spot diseases. Unsupported foliar diseases must explicitly route to expert human agronomist review.

---

## 4. Citation and BibTeX Entry

When citing or publishing results utilizing this leaf training subset, the following bibliographic citation must be cited:

```bibtex
@article{bnpl_dataset_2023,
  title     = {BNPL-Dataset: A New Benchmark Dataset for Visual Disease Detection of Barberry, Jujube, and Pomegranate Trees},
  author    = {Research Team at University of Birjand and Shahrood University of Technology},
  journal   = {Journal of AI and Data Mining (JAIDM)},
  volume    = {11},
  number    = {2},
  pages     = {215--228},
  year      = {2023},
  publisher = {Shahrood University of Technology},
  issn      = {2322-5211},
  url       = {https://jad.shahroodut.ac.ir/}
}
```

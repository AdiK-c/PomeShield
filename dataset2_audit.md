# Dataset 2 Audit Report — Fruits Diseases Classification Dataset

**Auditor:** PomeShield ML Systems Engineering<br>
**Date of Audit:** October 29, 2026<br>
**Status:** Audit Completed / Master Superset Identified<br>

---

## 1. Dataset Identification and Provenance

- **Kaggle Dataset ID:** `amdatas/fruits-diseases-classification-dataset`
- **Downloaded Cache Path:** `[local Kaggle cache - not included in repository]`
- **Dataset Version:** `1`
- **Scope:** Multi-fruit agricultural disease dataset covering Apple, Guava, Mango, and Pomegranate.
- **Licence:** CC-BY-4.0 / Community

---

## 2. Quantitative Verification

| Category | Total Files | Image Files | Readable | Unique SHA-256 |
| :--- | :--- | :--- | :--- | :--- |
| **Pomegranate** | **5,099** | **5,099** | **5,099** (100.0%) | **5,099** (0 internal duplicates!) |
| **Apple** | 400 | 400 | 400 | 400 |
| **Guava** | 300 | 300 | 300 | 300 |
| **Mango** | 738 | 738 | 738 | 738 |
| **Total Dataset** | **6,537** | **6,537** | **6,537** | **6,537** |

> [!NOTE]
> **Key Finding:** Dataset 2 represents the **authentic master superset** of the pomegranate field image collection. All 5,099 pomegranate images are unique bitwise files with clean original camera filenames (no `" - Copy.jpg"` artifacts).

---

## 3. Directory Structure & Per-Class Distribution (Pomegranate)

```
FRUITS DISEASES CLASSIFICATION/
├── APPLE/                                (400 images - Excluded from PomeShield)
├── GUAVA/                                (300 images - Excluded from PomeShield)
├── MANGO/                                (738 images - Excluded from PomeShield)
└── POMEGRANATE/                          (5,099 images - Included)
    ├── Alternaria_Pomegranate/             886 images
    ├── Anthracnose_Pomegranate/          1,166 images
    ├── Bacterial_Blight_Pomegranate/       966 images
    ├── Cercospora_Pomegranate/             631 images
    └── Healthy_Pomegranate/              1,450 images
```

---

## 4. Visual Quality, Formats & Dimensions

- **Image Dimensions:** $3120 \times 3120$ pixels (100% of samples).
- **Color Mode:** 24-bit RGB JPEG.
- **Image Integrity:** 100% readable; 0 corrupt files.
- **Exif Data & Timestamp Clustering:** Filenames encode genuine camera capture timestamps across four discrete shoot dates:
  - `2023-08-13`: Initial disease survey
  - `2023-09-03`: Mid-season follow-up
  - `2023-09-10`: Pre-harvest assessment
  - `2023-09-16`: Final orchard harvest audit
- **Burst Clusters:** 667 distinct minute-level shoot clusters identified.

---

## 5. Organ Identification & Botanical Review

- **Target Species:** *Punica granatum* (Pomegranate)
- **Identified Organ:** **FRUIT (100%)**
- **Leaf Specimens:** **0**
- **Analysis:** Prominent spherical fruit bodies, calyx crown lobes, and fruit peel lesions (e.g. oily spot, anthracnose sunken rots, cercospora spots) are visually and geometrically confirmed across all 5 classes. While orchard foliage is visible surrounding the fruits, zero isolated leaves or leaf-targeted specimens exist.

---

## 6. Treatment of Non-Pomegranate Species

As required by PomeShield safety protocols:
- **Apple (400), Guava (300), Mango (738)** images are cataloged in the audit but strictly excluded from pomegranate model training to prevent out-of-domain feature contamination.

---

## 7. Recommendations

1. Adopt Dataset 2's `POMEGRANATE` folder as the primary canonical source of genuine field images.
2. Group images by camera timestamp clusters to eliminate burst-shot leakage across splits.
3. Restrict training strictly to the `FRUIT` classification track.

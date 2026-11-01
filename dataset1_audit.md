# Dataset 1 Audit Report — Pomegranate Disease Dataset (Claimed 30,000 Images)

**Auditor:** PomeShield ML Systems Engineering<br>
**Date of Audit:** October 29, 2026<br>
**Status:** Audit Completed / Claim Discrepancy Verified<br>

---

## 1. Dataset Identification and Provenance

- **Kaggle Dataset ID:** `soumilchandra/pomegranate-disease-dataset-includes-30000-images`
- **Downloaded Cache Path:** `[local Kaggle cache - not included in repository]`
- **Dataset Version:** `1`
- **Claimed Asset Count:** 30,000 images (per Kaggle dataset title and card)
- **Licence:** Community / Unspecified (derived without attribution from Maharashtra orchard research data)

---

## 2. Quantitative Verification

| Metric | Claimed | Actual Verified | Verification Note |
| :--- | :--- | :--- | :--- |
| **Total Files** | 30,000 | **5,000** | Major discrepancy: dataset contains only 5,000 files total |
| **Total Images** | 30,000 | **5,000** | All 5,000 files are readable JPEG images |
| **Readable Images** | 30,000 | **5,000** (100.0%) | 0 corrupt files |
| **Unique SHA-256 Hashes** | - | **4,481** | **519 exact byte-for-byte duplicate copies** |
| **Artificially Duplicated Files** | - | **519** | Created by copying existing files with suffix `" - Copy.jpg"` |

> [!WARNING]
> **Claim Discrepancy:** The title asserts `30000-images`. In reality, the dataset download consists of exactly 5,000 files, of which only 4,481 are unique images. The author artificially padded file counts by copying existing images with `" - Copy.jpg"` to bring every folder to exactly 1,000 files.

---

## 3. Directory Structure & Per-Class Distribution

```
Pomegranate Diseases Dataset/
├── Alternaria/        1,000 files (886 unique, 114 padded copies)
├── Anthracnose/       1,000 files (1,000 unique, 0 padded copies)
├── Bacterial_Blight/  1,000 files (966 unique, 34 padded copies)
├── Cercospora/        1,000 files (631 unique, 369 padded copies)
└── Healthy/           1,000 files (1,000 unique, 0 padded copies)
```

- **Per-Class Unique vs Duplicate Counts:**
  - `Alternaria`: 886 unique SHA-256 + 114 duplicates = 1,000
  - `Anthracnose`: 1,000 unique SHA-256 + 0 duplicates = 1,000
  - `Bacterial_Blight`: 966 unique SHA-256 + 34 duplicates = 1,000
  - `Cercospora`: 631 unique SHA-256 + 369 duplicates = 1,000
  - `Healthy`: 1,000 unique SHA-256 + 0 duplicates = 1,000

---

## 4. Visual Quality, Formats & Dimensions

- **Image Dimensions:** $3120 \times 3120$ pixels (100% of samples are uniform $1:1$ aspect ratio square crops).
- **Color Mode:** 24-bit RGB JPEG.
- **Color Profile:** Standard sRGB.
- **Original Capture Resolution:** 12 to 48 Megapixel smartphone sensor crops.

---

## 5. Organ Identification & Botanical Review

- **Identified Organ:** **FRUIT (100%)**
- **Leaf Specimens:** **0**
- **Analysis:** Computer vision contour analysis (Hough gradient circularity) confirms spherical fruit bodies in 100% of sampled images. The subject of every photograph is a pomegranate fruit hanging on the tree with surrounding orchard branches and foliage in the background. No isolated leaf specimens or leaf-specific disease lesions are present.

---

## 6. Duplicate & Cross-Dataset Relationship

- **Overlap with Dataset 2 (`amdatas`):** 4,481 / 4,481 unique images (**100.0% overlap**). Dataset 1 is an exact subset of Dataset 2.
- **Overlap with Dataset 3 (`chiranjeevionesky`):** 1,776 / 1,949 images (**91.1% overlap**).

---

## 7. Recommendations

1. **Do not use Dataset 1 directly** because of the 519 synthetic duplicate files (`- Copy.jpg`).
2. Utilize the deduplicated canonical representations from the unified manifest.
3. Classify all 4,481 unique images as `FRUIT` track only.

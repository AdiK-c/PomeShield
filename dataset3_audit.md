# Dataset 3 Audit Report — Pomegranate Fruit Disease

**Auditor:** PomeShield ML Systems Engineering<br>
**Date of Audit:** October 29, 2026<br>
**Status:** Audit Completed / Partition Duplication Uncovered<br>

---

## 1. Dataset Identification and Provenance

- **Kaggle Dataset ID:** `chiranjeevionesky/pomegranate-fruit-disease`
- **Downloaded Cache Path:** `[local Kaggle cache - not included in repository]`
- **Dataset Version:** `1`
- **Claimed Scope:** Curated pomegranate disease classification benchmark with predefined `train`, `val`, and `test` splits.
- **Licence:** CC0: Public Domain / Community

---

## 2. Quantitative Verification & Data Leakage Discovery

| Partition | Total Files | Unique SHA-256 | Internal Duplicates | Cross-Split Leakage |
| :--- | :--- | :--- | :--- | :--- |
| **`train`** | 1,949 | 1,949 | 0 | - |
| **`val`** | 426 | 426 | 0 | **426 / 426 (100% duplicate of `train`)** |
| **`test`** | 967 | 967 | 0 | **967 / 967 (100% duplicate of `train`)** |
| **Total** | **3,342** | **1,949** | **0** | **1,393 redundant copies** |

> [!CAUTION]
> **Severe Benchmark Defect in Kaggle Splits:** Every single image in `val` (426 images) and `test` (967 images) is an exact bitwise SHA-256 duplicate of an image in `train`. Any model evaluated directly on this author's default `test` set would report an inflated, fraudulent ~99% accuracy due to 100% test-set memorization.

---

## 3. Directory Structure & Per-Class Distribution (Canonical 1,949)

```
Pomegranate Diseases Dataset/
├── train/
│   ├── Alternaria/        391 unique images
│   ├── Anthracnose/       426 unique images
│   ├── Bacterial_Blight/  402 unique images
│   ├── Cercospora/        272 unique images
│   └── Healthy/           458 unique images
```

---

## 4. Visual Quality, Formats & Dimensions

- **Image Dimensions:** $3120 \times 3120$ pixels (100% uniform square resolution).
- **Format:** 24-bit RGB JPEG.
- **Image Integrity:** 100% readable; 0 corrupt files.
- **Capture Timeline:** Field capture timestamps from August 13 to September 16, 2023.

---

## 5. Organ Identification & Botanical Review

- **Identified Organ:** **FRUIT (100%)**
- **Leaf Specimens:** **0**
- **Findings:** Matches Dataset 1 and Dataset 2. All 1,949 images are photographs of pomegranate fruits hanging in orchard canopies.

---

## 6. Duplicate & Cross-Dataset Relationship

- **Subset of Dataset 2 (`amdatas`):** 1,949 / 1,949 (**100.0%**).
- **Subset of Dataset 1 (`soumilchandra`):** 1,776 / 1,949 (**91.1%**).
- **Conclusion:** Dataset 3 is an unaugmented 1,949-sample subset of Dataset 2, packaged with flawed identical-copy validation and test sets.

---

## 7. Recommendations

1. **Discard the author's predefined train/val/test splits** completely to avoid evaluation fraud.
2. Ingest the 1,949 authentic samples into the unified PomeShield manifest.
3. Group samples into the unified group-aware split alongside Dataset 2.

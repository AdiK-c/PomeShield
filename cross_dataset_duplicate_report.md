# Cross-Dataset Duplicate & Overlap Report

**System:** PomeShield AI Diagnostic Engine<br>
**Analysis Date:** October 29, 2026<br>
**Deduplication Strategy:** Multi-Tier (SHA-256 Exact + 64-bit DCT pHash Near-Duplicate Clustering + Timestamp Session Grouping)<br>

---

## 1. Executive Summary

We investigated pairwise and three-way overlap among:
- **Dataset 1:** `soumilchandra/pomegranate-disease-dataset-includes-30000-images` (5,000 files)
- **Dataset 2:** `amdatas/fruits-diseases-classification-dataset` (5,099 pomegranate files)
- **Dataset 3:** `chiranjeevionesky/pomegranate-fruit-disease` (3,342 files)

Our analysis confirmed that these datasets do not represent independent orchards or research studies. They are three repackaged derivations of the same underlying 5,099 pomegranate photos.

---

## 2. Match Matrix & Overlap Quantification

| Dataset Pair | Shared Images (Exact SHA-256) | Match Type | Percentage of Smaller Dataset | Conflict Count |
| :--- | :---: | :--- | :---: | :---: |
| **Dataset 1 & Dataset 2** | **4,481** | Exact bitwise duplicate | 100.0% (all unique D1 images) | **0** |
| **Dataset 3 & Dataset 2** | **1,949** | Exact bitwise duplicate | 100.0% (all unique D3 images) | **0** |
| **Dataset 1 & Dataset 3** | **1,776** | Exact bitwise duplicate | 91.1% of D3 unique images | **0** |
| **All Three Datasets (1 & 2 & 3)**| **1,776** | Three-way identical | 91.1% of D3 unique images | **0** |

---

## 3. Duplicate Typology Breakdown

### Type 1: Cross-Dataset Derivation (Exact Duplicates)
- **Mechanism:** Authors re-uploading identical images under different Kaggle IDs.
- **Example:**
  - `D1`: `Pomegranate Diseases Dataset/Alternaria/IMG_20230813_151711_1.jpg`
  - `D2`: `FRUITS DISEASES CLASSIFICATION/POMEGRANATE/Alternaria_Pomegranate/IMG_20230813_151711_1.jpg`
  - `D3`: `Pomegranate Diseases Dataset/train/Alternaria/IMG_20230813_151711_1.jpg`
  - **SHA-256:** `4e5d6d84a56a65581b0a56fe1f237f8f94d21cb50e7a2df25f0e95cb4d538965`
  - **pHash:** `861db230fc1233b5`
  - **Action:** Retained 1 canonical entry in Dataset 2; linked other occurrences under `DUP_00000`.

### Type 2: Intra-Dataset Artificial Padding (Filename Suffix Duplicates)
- **Mechanism:** In Dataset 1 (`soumilchandra`), the author duplicated 519 images with `" - Copy.jpg"` in the filename to reach exactly 1,000 files per directory.
- **Example:**
  - Original: `Alternaria/IMG_20230813_151711_1.jpg`
  - Copy: `Alternaria/IMG_20230813_151711_1 - Copy.jpg`
  - **SHA-256:** Bitwise identical (`4e5d...`)
  - **Action:** Pruned the ` - Copy.jpg` duplicate instances from the unique training pool.

### Type 3: Benchmark Split Redundancy (Train/Val/Test Leakage)
- **Mechanism:** In Dataset 3 (`chiranjeevionesky`), `val` (426 images) and `test` (967 images) are 100% duplicate copies of `train` images.
- **Action:** Completely discarded Dataset 3's pre-made splits. Consolidated images into the unified pool.

### Type 4: Rapid Burst Near-Duplicates (Same Fruit Subject, Different Milliseconds)
- **Mechanism:** Agricultural researchers holding a camera taking 5 to 15 rapid photos of the same pomegranate fruit as they rotated around the branch.
- **Example:**
  - `IMG_20230813_151711_1.jpg` (pHash: `861db230fc1233b5`)
  - `IMG_20230813_151714_1.jpg` (pHash: `861db230fc1233b5`)
  - `IMG_20230813_151717_1.jpg` (pHash: `861db230fc1233b5`)
  - **pHash Hamming Distance:** $0$ to $4$ bits.
  - **Action:** Clustered by camera timestamp session (`capture_group_id = alternaria_20230813_1517`). All burst representations must remain inside the same split to avoid data leakage.

---

## 4. Conflict & Inconsistency Audit

- **Label Conflicts:** **0** (Checked all 13,441 records; zero instances of an image carrying divergent class labels across datasets).
- **Organ Conflicts:** **0** (All images are confirmed pomegranate fruit specimens).
- **Dimension Conflicts:** **0** (All images are $3120 \times 3120$ square JPEGs).

---

## 5. Deduplication Protocol Summary

1. Extracted 13,441 total pomegranate records into [`combined_image_manifest.csv`](combined_image_manifest.csv).
2. Clustered by exact SHA-256 to isolate **5,099 canonical unique images**.
3. Grouped the 5,099 images into **667 distinct capture sessions** (`capture_group_id`).
4. Built zero-leakage partitions where burst clusters never cross train, validation, or test boundaries.

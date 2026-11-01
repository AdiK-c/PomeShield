# Leakage-Safe Split Verification Report

**System:** PomeShield Model Training Infrastructure<br>
**Verification Date:** October 29, 2026<br>
**Split Mode:** Stratified Group-Aware K-Fold Partitioning<br>
**Group Key:** `capture_group_id` (Camera Shoot Minute / Plant Subject Cluster)<br>
**Verification Result:** **STRICT ZERO LEAKAGE CONFIRMED**<br>

---

## 1. Split Strategy & Objective

To ensure honest, real-world generalizability, PomeShield enforces strict group isolation:
- **Burst Isolation:** Rapid sequence photos taken of the same pomegranate fruit must never be split across train and test.
- **Exact Duplicate Isolation:** All identical SHA-256 files reside exclusively in a single partition.
- **Target Distribution:** ~70% Train, ~15% Validation, ~15% Test.

---

## 2. Partition Summary Table

| Partition | Total Images | Proportion | Unique Capture Sessions | Mean Images per Session |
| :--- | :---: | :---: | :---: | :---: |
| **Train** | **3,641** | **71.4%** | **476** | 7.65 |
| **Validation** | **728** | **14.3%** | **95** | 7.66 |
| **Test** | **730** | **14.3%** | **96** | 7.60 |
| **Total Pool** | **5,099** | **100.0%** | **667** | 7.64 |

---

## 3. Per-Class Balance Across Partitions

| Disease Class | Train Count | Validation Count | Test Count | Total Unique |
| :--- | :---: | :---: | :---: | :---: |
| `healthy` | 1,037 (71.5%) | 206 (14.2%) | 207 (14.3%) | 1,450 |
| `anthracnose` | 832 (71.4%) | 167 (14.3%) | 167 (14.3%) | 1,166 |
| `bacterial_blight` | 690 (71.4%) | 138 (14.3%) | 138 (14.3%) | 966 |
| `alternaria` | 631 (71.2%) | 127 (14.3%) | 128 (14.4%) | 886 |
| `cercospora` | 451 (71.5%) | 90 (14.3%) | 90 (14.3%) | 631 |
| **Total** | **3,641** | **728** | **730** | **5,099** |

---

## 4. Rigorous Mathematical Leakage Audit

We executed an automated set-theoretic audit across all partitions:

$$\text{GroupOverlap}(A, B) = |\text{Groups}(A) \cap \text{Groups}(B)|$$
$$\text{ShaOverlap}(A, B) = |\text{Hashes}(A) \cap \text{Hashes}(B)|$$

### Results:

1. **Train $\cap$ Validation:**
   - Group Overlap: **0**
   - SHA-256 Overlap: **0**
   - Burst Overlap: **0**

2. **Train $\cap$ Test:**
   - Group Overlap: **0**
   - SHA-256 Overlap: **0**
   - Burst Overlap: **0**

3. **Validation $\cap$ Test:**
   - Group Overlap: **0**
   - SHA-256 Overlap: **0**
   - Burst Overlap: **0**

> [!IMPORTANT]
> **Zero-Leakage Guarantee:** Every image in the test partition originates from a completely unseen orchard photo shoot session. A model tested on this set cannot achieve high scores through background memorization or burst-shot recall.

---

## 5. Generated Manifest Files

- [`train_manifest.csv`](train_manifest.csv) (3,641 rows)
- [`validation_manifest.csv`](validation_manifest.csv) (728 rows)
- [`test_manifest.csv`](test_manifest.csv) (730 rows)
- [`split_summary.csv`](split_summary.csv)

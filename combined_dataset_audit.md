# Combined Dataset Audit Report — Multi-Dataset Synthesis & Harmonization

**Auditor:** PomeShield ML Systems Engineering<br>
**Date of Audit:** October 29, 2026<br>
**Status:** Audit Completed / Master Manifest Constructed<br>

---

## 1. Executive Summary

We conducted a forensic multi-dataset audit of three publicly available Kaggle datasets for pomegranate crop disease classification:
1. `soumilchandra/pomegranate-disease-dataset-includes-30000-images`
2. `amdatas/fruits-diseases-classification-dataset`
3. `chiranjeevionesky/pomegranate-fruit-disease`

Our analysis reveals that all three datasets stem from the **exact same underlying field photography expedition** conducted across commercial pomegranate orchards in Maharashtra between August 13 and September 16, 2023.

---

## 2. Quantitative Comparison Across All Datasets

| Dataset | Total Files | Non-Pomegranate | Total Pomegranate | Unique Pomegranate SHA-256 | Artificially Duplicated Copies |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **Dataset 1 (`soumilchandra`)** | 5,000 | 0 | 5,000 | 4,481 | 519 (`" - Copy.jpg"`) |
| **Dataset 2 (`amdatas`)** | 6,537 | 1,438 | 5,099 | **5,099** | **0** (Master Superset) |
| **Dataset 3 (`chiranjeevionesky`)** | 3,342 | 0 | 3,342 | 1,949 | 1,393 (identical split copies) |
| **Combined Total Across Datasets** | **14,879** | **1,438** | **13,441** | **5,099** | **8,342** redundant instances |

```mermaid
graph TD
    D2["Dataset 2: amdatas Master Collection<br/>(5,099 Unique Authentic Pomegranate Images)"]
    D1["Dataset 1: soumilchandra<br/>(4,481 Unique + 519 'Copy' padded files = 5,000)"]
    D3["Dataset 3: chiranjeevionesky<br/>(1,949 Unique + 1,393 train/val/test duplicates = 3,342)"]

    D2 -->|Subset: 4,481 shared images| D1
    D2 -->|Subset: 1,949 shared images| D3
    D1 -->|1,776 shared images| D3
```

---

## 3. Class Alignment & Label Consistency

Across all 13,441 pomegranate image instances and 5,099 unique canonical images:
- **Label Conflicts Detected:** **0**
- Every image appearing in more than one dataset has 100% agreement on its assigned disease class:

| Canonical PomeShield Class | Total Unique Images | Percentage of Dataset | Botanical Disease Identity |
| :--- | :---: | :---: | :--- |
| `healthy` | 1,450 | 28.4% | Asymptomatic foliage & blemish-free fruit skin |
| `anthracnose` | 1,166 | 22.9% | *Colletotrichum gloeosporioides* |
| `bacterial_blight` | 966 | 18.9% | *Xanthomonas axonopodis* pv. *punicae* (*Telya*) |
| `alternaria` | 886 | 17.4% | *Alternaria alternata* leaf & fruit spot |
| `cercospora` | 631 | 12.4% | *Cercospora punicae* black spot |
| **Total** | **5,099** | **100.0%** | **Five Core PomeShield Classes** |

---

## 4. Crucial Organ Segregation Findings

> [!IMPORTANT]
> **Definitive Organ Status:**
> - **Pomegranate FRUIT Images:** **5,099** (100.0%)
> - **Pomegranate LEAF Images:** **0** (0.0%)
> - **Unknown / Ambiguous Images:** **0** (0.0%)
>
> All 5,099 available images in the Kaggle datasets are photographs of pomegranate fruits hanging in orchard canopies. Not a single verified isolated leaf specimen exists in any of the three datasets.

### Architectural Policy Implications:
1. **Fruit Classifier Track:** Fully supported with 5,099 verified, high-resolution ($3120 \times 3120$) images.
2. **Leaf Classifier Track:** **INSUFFICIENT DATA**. As mandated by PomeShield safety principles, we refuse to train a leaf classifier on fruit images or fabricate synthetic leaf samples. When a user submits an image flagged as `affectedPart = LEAF`, the system must route ambiguous scans to **Expert Review** rather than offering an ungrounded automated diagnosis.

---

## 5. Master Manifest & Preparation Artifacts

The final unified metadata manifest is saved to [`combined_image_manifest.csv`](combined_image_manifest.csv), recording all 13,441 image entries with their SHA-256, pHash, capture groups, duplicate clusters, and source attributions.

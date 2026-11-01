# Dataset Specification and Provenance
## Pomegranate Crop Disease Detection and Intelligent Advisory System

**Document Version:** 1.0.0<br>
**Phase:** Phase 2 (Dataset Collection, Verification, Quality Auditing, and Reproducible Splitting)<br>
**Date:** October 2026<br>
**Status:** Approved & Verified<br>

---

### 1. Evaluation of Candidate Dataset Sources

We conducted live network, metadata, license, and architectural audits of all four candidate sources specified in the project requirements.

| Candidate Source | Direct URL / DOI | Source Type | Status / Accessibility | License | Volume & Classes | Suitability for Project |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Source 1: Pomegranate Fruit Diseases Dataset** | [Mendeley Data b6s2rkpmvh/1](https://data.mendeley.com/datasets/b6s2rkpmvh/1)<br/>DOI: `10.17632/b6s2rkpmvh.1` | Open Academic Data Repository | **Genuinely Accessible** (Direct download via public API) | **CC BY 4.0** | 5,099 images in 5 classes (Healthy, Bacterial blight, Anthracnose, Cercospora, Alternaria). Archive: `Pomegranate Diseases Dataset.rar` (4.28 GB). | **Primary Benchmark for Fruit Disease Model.** Clean, high-volume real orchard images from Ballari, Bangalore, and Bagalkote. |
| **Source 2: UEH Leaf Disease Research Source** | [UEH Library Handle 62100](https://digital.lib.ueh.edu.vn/handle/UEH/62100)<br/>DOI: `10.32604/cmc.2021.012466` | Institutional Academic Thesis / Paper Catalog | **Not a Public Dataset Download** (Requires institutional DSpace login; paper repository, not a dataset host) | Copyright Restricted / Closed | Paper by Madhavan et al. (CMC 2021) studying pomegranate leaves from Nashik. The dataset was collected privately and is not publicly bundled. | **Literature & Methodology Reference Only.** Inadmissible as open training data due to lack of open download link. |
| **Source 3: Real-Farm Pomegranate Crop Dataset** | [Mendeley Data p2b5w6v7xt/1](https://data.mendeley.com/datasets/p2b5w6v7xt/1)<br/>DOI: `10.17632/p2b5w6v7xt.1` | Open Academic Data Repository | **Genuinely Accessible** (Direct automated download verified) | **CC BY 4.0** | Real field crop images in 5 classes: Healthy, Alternaria, Anthracnose, Bacterial Blight, Cercospora. Archive: `Real Field Data Of Pomogranate crop.rar` (25.07 MB). | **Immediate Field Ingestion & Baseline Dataset.** Real farming conditions with natural illumination and leaf/fruit variations. |
| **Source 4: Severity Identification Dataset** | [Mendeley Data hxwjmhr4r8/1](https://data.mendeley.com/datasets/hxwjmhr4r8/1)<br/>DOI: `10.17632/hxwjmhr4r8.1` | Open Academic Data Repository | **Genuinely Accessible** (Direct download via public API) | **CC BY 4.0** | Ground-truth labeled severity categories: Healthy, Mildly Infected, Severely Infected. Archive: `Pomegranate.zip` (5.15 GB). | **Primary Benchmark for Severity Module.** Genuinely expert-labeled severity ground truth. |

---

### 2. Supported Pathology and Class Labels

Based on the verified datasets, the project establishes the following standardized pathology mapping:

#### 2.1 Fruit Disease Classes (Source 1 & 3)
1. `healthy`: Pristine pomegranate rind without necrosis, cracking, or bacterial lesions.
2. `bacterial_blight` (*Xanthomonas axonopodis pv. punicae*): Angular dark-brown to black sunken lesions with characteristic "L" or "Y" shaped cracking.
3. `anthracnose` (*Colletotrichum gloeosporioides*): Circular, dark brown to black sunken spots with concentric spore rings.
4. `cercospora` (*Cercospora punicae*): Sub-circular brown spots with necrotic margins.
5. `alternaria` (*Alternaria alternata*): Prominent target-board concentric necrotic spots leading to rind rot.

#### 2.2 Severity Classes (Source 4)
1. `healthy`: $0\%$ damaged tissue.
2. `mildly_infected`: Localized, early-stage symptoms covering $< 10\%$ surface area.
3. `severely_infected`: Widespread deterioration and lesions covering $\ge 10\%$ surface area.

---

### 3. Step-by-Step Dataset Download & Ingestion Instructions

#### 3.1 Automated Download (Scripted)
For Candidate 3 (25 MB), download is executed automatically via:
```powershell
python ai-service/scripts/download_candidate.py
```

#### 3.2 Manual / High-Bandwidth Download (Candidates 1 and 4)
Because Candidate 1 is 4.28 GB and Candidate 4 is 5.15 GB, users with standard browser or high-speed download managers (e.g. IDM, aria2, curl) can retrieve them directly via their official Mendeley CDN links without login:

1. **Fruit Disease Dataset (4.28 GB):**
   - **URL:** [https://data.mendeley.com/public-files/datasets/b6s2rkpmvh/files/6024e2d9-58af-45f5-926c-23d380152deb/file_downloaded](https://data.mendeley.com/public-files/datasets/b6s2rkpmvh/files/6024e2d9-58af-45f5-926c-23d380152deb/file_downloaded)
   - Save file to: `ai-service/data/downloads/Pomegranate_Diseases_Dataset.rar`
   - Verification SHA256: `b45c9533d1dacba597ee7f971c07b92b2979e2d63142cf0440e85d0b556eb4cd`

2. **Severity Identification Dataset (5.15 GB):**
   - **URL:** [https://data.mendeley.com/public-files/datasets/hxwjmhr4r8/files/7454522a-368b-4339-b162-5f20224e8cb1/file_downloaded](https://data.mendeley.com/public-files/datasets/hxwjmhr4r8/files/7454522a-368b-4339-b162-5f20224e8cb1/file_downloaded)
   - Save file to: `ai-service/data/downloads/Pomegranate_Severity.zip`
   - Verification SHA256: `69e0ff88bb085e09019d55b24575443302e5259fb8065256ba85dfb0fd5993fe`

---

### 4. Quality Auditing & Splitting Protocol

1. **Readability & Corruption Check:** Tested using PIL `Image.verify()` and full RGB decompression. Corrupt or zero-byte files are quarantined immediately.
2. **Sharpness & Focus Audit:** Laplacian variance ($\sigma^2_{\text{Laplacian}} \ge 50$) ensures that blurred, out-of-focus field photos are flagged.
3. **Cryptographic Deduplication:** SHA-256 digests identify exact duplicates. Images sharing the same hash are clustered together.
4. **Perceptual Near-Deduplication:** 64-bit difference hashing (dHash) detects near-identical field shots (same plant/fruit taken seconds apart with minor hand tremor or crop). Hamming distance $\le 4$ clusters these together.
5. **Deterministic Stratified Splitting:**
   - Seed: `42`
   - Ratio: $70\%$ Train, $15\%$ Validation, $15\%$ Test.
   - **Strict Rule:** Clusters are kept entirely within a single split partition. Zero hash overlap is permitted between training, validation, and test sets.
6. **Augmentation Discipline:** Only training images undergo rotation, zoom, and flipping. Validation and test partitions remain completely untouched.

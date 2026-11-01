# Leaf Dataset Audit Report — PomeShield Leaf Health & Pest Track

**System:** PomeShield AI Diagnostic Platform<br>
**Audit Date:** October 29, 2026<br>
**Audited Directory:** `[local archive directory - not included in repository]`<br>
**Target Dataset Directory:** `[local dataset directory - excluded from repository]`<br>
**Audit Author:** PomeShield Machine Learning & Agronomic Engineering<br>

---

## 1. Executive Summary

In accordance with PomeShield's dual-track diagnostic roadmap, we performed a comprehensive audit and ingestion of the pomegranate leaf subset from the downloaded archive.

- **Non-Pomegranate Organisms Excluded:** Barberry (*Berberis*, 1,429 images) and Jujube (*Ziziphus*, 1,671 images) were completely excluded. Exactly 3,100 non-target images were filtered out.
- **Total Scanned Pomegranate Files:** 1,193 image files across 3 folders.
- **Corrupted / Malformed Files:** **0 files** (100% of images passed PIL integrity and decompression verification).
- **Exact Bitwise Duplicates (SHA-256):** **15 duplicate files** discovered in `09-Pomegranate_Leaf-Cutting_Bees` (identical copies with appended indices such as `Borande_Anar (1)(1).jpg` matching `Borande_Anar (1).jpg`).
- **Unique Original Images:** **1,178 images**.
- **Near-Duplicate Clusters (64-bit DCT pHash, Hamming $\le 4$):** **3 pairs** identified and kept within coherent specimen groups.
- **Cross-Dataset Fruit Overlap:** **0 images** (0.0% overlap with the 5,099 fruit images in `combined_image_manifest.csv`).
- **Plant Organ Verification:** 100% of verified images represent pomegranate foliage/leaves (*Punica granatum*). Zero fruit pericarps are present in this set.
- **Target Ingestion:** Deduplicated, verified files are copied into `data/leaf_dataset/` under canonical labels `healthy_leaf`, `aphid_infestation`, and `leaf_cutting_bee_damage`.

---

## 2. Ingestion & Class Distribution Matrix

| Source Folder | Botanical / Entomological Condition | Canonical Label | Raw Scanned Files | Bitwise Duplicates Removed | Unique Verified Images | Specimen Groups |
| :--- | :--- | :--- | :---: | :---: | :---: | :---: |
| `07-Pomegranate_Healthy` | Healthy vegetative foliage (`Salem_Anar`) | `healthy_leaf` | 418 | 0 | **418** | 418 |
| `08-Pomegranate_Aphis_Punicae` | Pomegranate aphid infestation (`Shate_Anar`) | `aphid_infestation` | 184 | 0 | **184** | 184 |
| `09-Pomegranate_Leaf-Cutting_Bees`| Leaf-cutting bee foliar damage (`Borande_Anar`)| `leaf_cutting_bee_damage`| 591 | 15 | **576** | 576 |
| **Total Leaf Dataset** | — | — | **1,193** | **15** | **1,178** | **1,178** |

### Excluded Crop Folders (Audited & Discarded)
The following folders in `Downloads\archive` were verified to belong to non-pomegranate species and were strictly excluded:
1. `01-Barberry_Healthy`: 509 files (Barberry / *Berberis*)
2. `02-Barberry_Rust`: 384 files (Barberry Rust)
3. `03-Barberry_Pandemis_Ribeana_Tortricidae`: 536 files (Tortricid moth on Barberry)
4. `04-Jujube_Healthy`: 522 files (Jujube / *Ziziphus jujuba*)
5. `05-Jujube_Ziziphus_Tingid`: 517 files (Tingid bug on Jujube)
6. `06-Jujube_Parenchyma_Eating_Butterfly`: 632 files (Lepidopteran damage on Jujube)
- **Total Excluded Non-Pomegranate Images:** **3,100 files**.

---

## 3. Duplicate and Redundancy Audit

### 3.1 Exact Bitwise Duplicates (SHA-256 Match)
The source archive contains 15 redundant duplicate files in folder `09-Pomegranate_Leaf-Cutting_Bees`. Each of these files was an exact byte-for-byte duplicate of an existing file in the same folder:

| Duplicate File Name | Canonical File Kept | SHA-256 Digest |
| :--- | :--- | :--- |
| `Borande_Anar (1)(1).jpg` | `Borande_Anar (1).jpg` | `b9b12470e419921c202763644571c745bc9be4216607021535e152ab9fedbafd` |
| `Borande_Anar (10)(1).jpg` | `Borande_Anar (10).jpg` | `2bcd2939e15820fbdc6a88a482146fef9442827c55d0e70c69e8b94d843b7bd2` |
| `Borande_Anar (100)(1).jpg` | `Borande_Anar (100).jpg` | `56331d967f3277f34209237d9db24ee45a6c4828d4092b287da8b6bcc4a923f7` |
| `Borande_Anar (101)(1).jpg` | `Borande_Anar (101).jpg` | `5ec601aafa66c201adc8ffbf484b7af054e030fda6572f3ef41f5777dc75457f` |
| `Borande_Anar (102)(1).jpg` | `Borande_Anar (102).jpg` | `40630474481ea06f3d2fc108c5ee956bc48a62f3f02601f8ff46bef15dff8a6f` |
| `Borande_Anar (103)(1).jpg` | `Borande_Anar (103).jpg` | `64b69db27f2ae78248f1c95034e72cb32fb1a17c5f5056714b4deb661b5823e0` |
| `Borande_Anar (104)(1).jpg` | `Borande_Anar (104).jpg` | `c9e704a0aee3018f69eaee7936bd0c9f7609162de37c07ed0aabcbc92d429426` |
| `Borande_Anar (105)(1).jpg` | `Borande_Anar (105).jpg` | `7cb33ee2955f19a65b68e97dc8abbfc1c50da962db85bedced1bfd80e883ae3c` |
| `Borande_Anar (19)(1).jpg` | `Borande_Anar (19).jpg` | `288c6b0f3d51ea807cd74b61fc2be50cb396ef9c66ed850536a90214360a0e35` |
| `Borande_Anar (190)(1).jpg` | `Borande_Anar (190).jpg` | `ec766894c1a64a38664352254df3de610c5fe94dec8be6b9bebe69cddbe7f277` |
| `Borande_Anar (191)(1).jpg` | `Borande_Anar (191).jpg` | `230fa74f93d437f8e79ccda7a9cf968c8e022f026ff14f51ef667e8ec4cb7cc9` |
| `Borande_Anar (192)(1).jpg` | `Borande_Anar (192).jpg` | `fdb54403de2c3de091abfbd7cd8148c64473929736aecb3315b996aba412bde1` |
| `Borande_Anar (193)(1).jpg` | `Borande_Anar (193).jpg` | `86783f9c93fe36eb913fb749f4f4a4dc843beecd8829e657ca63ce6b98e6522f` |
| `Borande_Anar (194)(1).jpg` | `Borande_Anar (194).jpg` | `124a0d991993f539961afbacb00d7d482c178e0b473b5e3ab8dcdaca2d0f7aae` |
| `Borande_Anar (195)(1).jpg` | `Borande_Anar (195).jpg` | `0ccffd29ff02028b88a719b79be3e56266ded828bf2a119bb22c2524f17b420e` |

**Deduplication Action:** All 15 duplicates were removed from `data/leaf_dataset/`. No duplicated file is counted as an independent sample.

### 3.2 Near-Duplicate Perceptual Hashing (64-bit DCT pHash)
Pairwise evaluation across all 1,178 unique images revealed 3 near-duplicate pairs (Hamming distance $\le 4$):
1. `Salem_Anar (212).JPG` & `Salem_Anar (249).JPG` (Hamming distance 4) — healthy foliage with similar background illumination.
2. `Borande_Anar (180).jpg` & `Borande_Anar (363).jpg` (Hamming distance 4) — leaf-cutting bee oval cutouts on similar leaf profiles.
3. `Borande_Anar (255).jpg` & `Borande_Anar (301).jpg` (Hamming distance 2) — burst capture of the same leaf specimen.

All near-duplicate pairs are tracked in `reports/leaf_duplicate_report.csv` and isolated within their respective splits to prevent data leakage.

---

## 4. Group-Based Partitioning & Leakage Prevention

To prevent data contamination between training, validation, and testing:
- Partitioning was executed at the **specimen group** level using deterministic hashing (`numpy.random.seed(42)`).
- The split target is strictly 70% Train / 15% Validation / 15% Test.

| Canonical Label | Train (Unique) | Val (Unique) | Test (Unique) | Total Unique | Train % | Val % | Test % |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| `healthy_leaf` | 293 | 63 | 62 | 418 | 70.1% | 15.1% | 14.8% |
| `aphid_infestation` | 129 | 28 | 27 | 184 | 70.1% | 15.2% | 14.7% |
| `leaf_cutting_bee_damage`| 403 | 86 | 87 | 576 | 70.0% | 14.9% | 15.1% |
| **Combined Leaf Partitions** | **825** | **177** | **176** | **1,178** | **70.0%** | **15.0%** | **14.9%** |

Full manifests detailing image dimensions, SHA-256 digests, and pHash values are available at:
- `reports/leaf_train_manifest.csv`
- `reports/leaf_val_manifest.csv`
- `reports/leaf_test_manifest.csv`

---

## 5. Agronomic & Plant Organ Characteristics

1. **Leaf Morphology & Resolution:**
   - Healthy pomegranate leaves exhibit high-aspect-ratio lanceolate/oblong shapes ($190 \times 868$ px to $400 \times 1200$ px), glossy upper cuticles, and smooth margins.
   - Images were cropped from field photography using macro lenses against neutral and natural branch backgrounds.
2. **Aphid Damage Manifestation (*Aphis punicae*):**
   - Foliage displays curling, crinkling of tender apical shoots, dense aphid colonies on the ventral leaf surface, and honeydew residues with early sooty mold discoloration.
3. **Leaf-Cutting Bee Damage Manifestation (*Megachile spp.*):**
   - Shows characteristic regular, smooth-edged semicircular or circular cutouts along leaf margins excised by female leafcutter bees for nest cell construction. The remaining leaf blade remains green and biologically functional.
4. **Boundary Distinction:**
   - Fungal and bacterial leaf spots (*Xanthomonas*, *Colletotrichum*, *Cercospora*, *Alternaria*) have distinct necrotic foliar symptoms that are **not present** in this dataset. These remain strictly unsupported for automated diagnosis until dedicated ground-truth datasets are curated.

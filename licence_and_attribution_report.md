# Licence and Attribution Report

**System:** PomeShield Pomegranate Crop Health Platform<br>
**Date:** October 29, 2026<br>

---

## 1. Upstream Dataset Licences & Community Attribution

| Dataset ID | Claimed Licence | Commercial Use | Attribution Requirement | Original Source |
| :--- | :--- | :---: | :---: | :--- |
| `soumilchandra/pomegranate-disease-dataset-includes-30000-images` | Community / Unspecified | Permitted for Research | Citation of Kaggle source | Repackaged derivative of `amdatas` with synthetic padding |
| `amdatas/fruits-diseases-classification-dataset` | CC-BY-4.0 | Permitted with Attribution | Mandatory Attribution | Primary field photography dataset collected in Maharashtra |
| `chiranjeevionesky/pomegranate-fruit-disease` | CC0: Public Domain | Permitted | None | Derived subset of `amdatas` with duplicated validation/test sets |

---

## 2. IP & Compliance Assessment

1. **Origin of Imagery:**
   All 5,099 unique images originate from genuine field research in pomegranate orchards in Maharashtra, India.
2. **Derivative Works Compliance:**
   - The master superset (`amdatas`) is released under **Creative Commons Attribution 4.0 International (CC-BY-4.0)**.
   - PomeShield complies with CC-BY-4.0 by formally documenting the dataset origin, providing attribution, and identifying the transformations made (deduplication, burst grouping, and train/val/test splitting).
3. **No External Data Uploads:**
   All data processing, hashing, training, and model serialization were executed purely locally within the workspace without exposing credentials or transmitting data to external third-party services.

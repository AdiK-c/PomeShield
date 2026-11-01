# PomeShield Leaf Candidate Confusion Matrices

Evaluated on holdout test set ($N=176$ images, 100% unaugmented, specimen-isolated).

### Candidate A: Ridge Classifier

| True Class \ Predicted | `healthy_leaf` | `aphid_infestation` | `leaf_cutting_bee_damage` | Class Total |
| :--- | :---: | :---: | :---: | :---: |
| **`healthy_leaf`** | 62 | 0 | 0 | **62** |
| **`aphid_infestation`** | 0 | 27 | 0 | **27** |
| **`leaf_cutting_bee_damage`** | 0 | 0 | 87 | **87** |

### Candidate B: XGBoost Classifier

| True Class \ Predicted | `healthy_leaf` | `aphid_infestation` | `leaf_cutting_bee_damage` | Class Total |
| :--- | :---: | :---: | :---: | :---: |
| **`healthy_leaf`** | 62 | 0 | 0 | **62** |
| **`aphid_infestation`** | 2 | 25 | 0 | **27** |
| **`leaf_cutting_bee_damage`** | 0 | 0 | 87 | **87** |

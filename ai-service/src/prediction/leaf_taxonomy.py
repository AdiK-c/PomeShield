"""
leaf_taxonomy.py
----------------
Defines taxonomy constants, validation rules, and review-routing policies
for the dedicated PomeShield Leaf Health and Pest Assessment track.
"""

from typing import List, Dict, Optional, Tuple

SUPPORTED_LEAF_CLASSES: List[str] = [
    "healthy_leaf",
    "aphid_infestation",
    "leaf_cutting_bee_damage"
]

UNSUPPORTED_LEAF_DISEASES: List[str] = [
    "alternaria_leaf",
    "anthracnose_leaf",
    "bacterial_blight_leaf",
    "cercospora_leaf"
]

FRUIT_DISEASE_CLASSES: List[str] = [
    "alternaria",
    "anthracnose",
    "bacterial_blight",
    "cercospora",
    "healthy"
]

LEAF_ORGAN_TYPE: str = "LEAF"
FRUIT_ORGAN_TYPE: str = "FRUIT"

CATEGORY_MAPPING: Dict[str, str] = {
    "healthy_leaf": "VEGETATIVE_HEALTH",
    "aphid_infestation": "ENTOMOLOGICAL_PEST",
    "leaf_cutting_bee_damage": "MECHANICAL_BENEFICIAL_INSECT_ACTIVITY",
    "alternaria_leaf": "PATHOLOGICAL_FUNGAL_DISEASE",
    "anthracnose_leaf": "PATHOLOGICAL_FUNGAL_DISEASE",
    "bacterial_blight_leaf": "PATHOLOGICAL_BACTERIAL_DISEASE",
    "cercospora_leaf": "PATHOLOGICAL_FUNGAL_DISEASE",
    "alternaria": "PATHOLOGICAL_FUNGAL_DISEASE",
    "anthracnose": "PATHOLOGICAL_FUNGAL_DISEASE",
    "bacterial_blight": "PATHOLOGICAL_BACTERIAL_DISEASE",
    "cercospora": "PATHOLOGICAL_FUNGAL_DISEASE",
    "healthy": "PERICARP_HEALTH"
}

def is_supported_leaf_class(label: str) -> bool:
    """Check if label is in the automated leaf assessment taxonomy."""
    return label.strip().lower() in SUPPORTED_LEAF_CLASSES

def is_unsupported_leaf_disease(label: str) -> bool:
    """Check if label represents an unvalidated foliar spot disease requiring expert review."""
    return label.strip().lower() in UNSUPPORTED_LEAF_DISEASES

def is_fruit_disease_class(label: str) -> bool:
    """Check if label is part of the 5-class fruit pathology model."""
    return label.strip().lower() in FRUIT_DISEASE_CLASSES

def validate_leaf_diagnosis_route(label: str) -> Tuple[bool, str]:
    """
    Validates routing for leaf diagnosis:
    - Supported classes may proceed with leaf model scoring once deployed.
    - Unsupported leaf diseases MUST route to expert review.
    - Fruit labels are NEVER permitted on leaf assessments.
    """
    clean_label = label.strip().lower()
    if is_fruit_disease_class(clean_label):
        return False, f"Cross-organ taxonomic violation: Fruit disease '{clean_label}' cannot be assigned to leaf assessment."
    if is_unsupported_leaf_disease(clean_label):
        return False, f"Automated diagnosis unvalidated for foliar pathogen '{clean_label}'; physical expert review required."
    if is_supported_leaf_class(clean_label):
        return True, "Supported leaf diagnosis category."
    return False, f"Unindexed foliar label '{clean_label}'; requires agronomist evaluation."

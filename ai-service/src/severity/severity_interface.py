"""
severity_interface.py
---------------------
Phase 5 Severity Estimation Feasibility Architecture.

Provides an extensible, honest interface for disease severity estimation.
Because the current verified dataset (20 real-field fruit images) contains
only class labels and no pixel-level lesion masks or clinical severity grades,
this module returns SEVERITY_UNAVAILABLE with full diagnostic rationale
and specification of required annotations, completely preventing fabricated
or hallucinated severity percentages.
"""

from abc import ABC, abstractmethod
from dataclasses import dataclass, field
from enum import Enum
from typing import List, Optional, Dict, Any
import numpy as np


class SeverityStatus(str, Enum):
    SEVERITY_UNAVAILABLE = "SEVERITY_UNAVAILABLE"
    SEVERITY_ESTIMATED = "SEVERITY_ESTIMATED"
    INVALID_IMAGE = "INVALID_IMAGE"


@dataclass
class SeverityResult:
    """Standardized severity estimation result payload."""
    status: str = SeverityStatus.SEVERITY_UNAVAILABLE.value
    severity_grade: Optional[str] = None
    affected_area_percentage: Optional[float] = None
    lesion_mask_shape: Optional[tuple] = None
    reason: str = (
        "No verified pixel-level lesion mask annotations, polygon boundaries, "
        "or clinical severity stage labels exist in the active dataset. "
        "Severity estimation is safely withheld to prevent data fabrication."
    )
    required_annotations: List[str] = field(default_factory=lambda: [
        "Pixel-level binary lesion mask (M_lesion) segmenting necrotic spots/blight",
        "Pixel-level fruit/leaf canopy mask (M_tissue) segmenting organ surface",
        "Expert agronomist percentage affected area score (% necrotic surface area)",
        "Standardized ICAR-NRCP severity stage grade: Healthy (0%), Mild (0.1-10%), Moderate (10.1-25%), Severe (>25%)"
    ])
    is_estimated: bool = False
    metadata: Dict[str, Any] = field(default_factory=dict)

    def to_dict(self) -> Dict[str, Any]:
        return {
            "status": self.status,
            "severity_grade": self.severity_grade,
            "affected_area_percentage": self.affected_area_percentage,
            "is_estimated": self.is_estimated,
            "reason": self.reason,
            "required_annotations": self.required_annotations,
            "metadata": self.metadata
        }


class SeverityEstimatorInterface(ABC):
    """Abstract Base Class for disease severity estimation engines."""

    @abstractmethod
    def estimate_severity(
        self,
        image: np.ndarray,
        predicted_class: str
    ) -> SeverityResult:
        """
        Estimate disease severity percentage and clinical stage grade.

        Args:
            image: Preprocessed RGB image array of shape (224, 224, 3) or original dimensions.
            predicted_class: Predicted disease class name.

        Returns:
            SeverityResult containing status, metrics, and diagnostic explanation.
        """
        pass


class DefaultSeverityEstimator(SeverityEstimatorInterface):
    """
    Default production implementation for Phase 5.

    Adheres strictly to the small-data safety policy: returns SEVERITY_UNAVAILABLE
    until a verified, pixel-annotated dataset is trained and integrated.
    """

    def estimate_severity(
        self,
        image: np.ndarray,
        predicted_class: str
    ) -> SeverityResult:
        # Validate image presence
        if image is None or not isinstance(image, np.ndarray):
            return SeverityResult(
                status=SeverityStatus.INVALID_IMAGE.value,
                reason="Invalid or missing image array provided to severity estimator."
            )

        if predicted_class == "healthy":
            return SeverityResult(
                status=SeverityStatus.SEVERITY_ESTIMATED.value,
                severity_grade="Healthy / Clean",
                affected_area_percentage=0.0,
                is_estimated=True,
                reason="Classified as Healthy fruit; baseline affected lesion area is 0.0% by definition.",
                metadata={"organ": "FRUIT", "stage": "Stage 0 (Healthy)"}
            )

        # For disease classes, withhold estimation until ground truth masks exist
        return SeverityResult(
            status=SeverityStatus.SEVERITY_UNAVAILABLE.value,
            severity_grade=None,
            affected_area_percentage=None,
            is_estimated=False,
            reason=(
                f"Disease '{predicted_class}' detected, but current dataset lacks "
                "verified pixel-level lesion annotations or clinical severity percentages. "
                "Severity estimation is deferred pending annotated training data."
            ),
            metadata={"target_class": predicted_class}
        )

"""
decision_engine.py
------------------
Phase 5 Prediction Policy and Uncertainty Decision Engine.

Coordinates predictions from Model A (XGBoost) and Model B (Ridge Classifier Pipeline),
validates data and probability bounds, quantifies uncertainty (predictive entropy and margin gap),
and applies human-in-the-loop abstention policies.

Status Outcomes:
- PREDICTION_ACCEPTED: Models agree, confidence exceeds provisional threshold, entropy below bound.
- REVIEW_REQUIRED: Models disagree, or confidence/entropy/margins fail safety criteria.
- INVALID_INPUT: Input array or file is malformed, non-finite, blank, or corrupted.
- MODEL_ERROR: Model outputs invalid shapes, non-finite scores, or unhandled exception.

Safety Guarantees:
- Never combines incompatible scores into a single fabricated probability.
- Never describes uncalibrated scores as calibrated probabilities.
- Never automatically prescribes chemical treatment without human agronomist review.
"""

from enum import Enum
from dataclasses import dataclass, field
from typing import Dict, Any, List, Optional, Tuple
import numpy as np
from scipy.special import softmax


class DecisionStatus(str, Enum):
    PREDICTION_ACCEPTED = "PREDICTION_ACCEPTED"
    REVIEW_REQUIRED = "REVIEW_REQUIRED"
    INVALID_INPUT = "INVALID_INPUT"
    MODEL_ERROR = "MODEL_ERROR"


@dataclass
class ThresholdPolicy:
    """
    Configurable safety threshold policy.

    All default thresholds are PROVISIONAL because of small dataset size (20 images).
    In accordance with academic integrity guidelines, thresholds are NOT optimized
    on the holdout test set, and defaults intentionally bias toward human review.
    """
    min_xgb_confidence: float = 0.70
    """Provisional threshold for XGBoost top softmax probability. Below this, human review is requested."""

    max_entropy: float = 1.50
    """Provisional threshold in bits for Shannon entropy across 5 classes (max entropy = log2(5) ~= 2.322 bits)."""

    min_ridge_margin_gap: float = 0.10
    """Provisional threshold for margin difference between highest and second-highest Ridge decision scores."""

    require_agreement: bool = True
    """If True, any divergence between XGBoost and Ridge predictions immediately forces REVIEW_REQUIRED."""

    policy_name: str = "PROVISIONAL_CONSERVATIVE_V1"
    rationale: str = (
        "Thresholds configured conservatively to prioritize agricultural biosecurity. "
        "Because test evaluation set is small (5 samples), thresholds are exploratory "
        "and route ambiguous or discordant scans to agricultural extension experts."
    )


@dataclass
class DecisionResult:
    """Consolidated decision payload returned by the DecisionEngine."""
    decision_status: str
    accepted: bool
    models_agreed: bool
    final_class: Optional[str]
    xgb_prediction: Optional[str]
    xgb_confidence: Optional[float]
    xgb_entropy_bits: Optional[float]
    ridge_prediction: Optional[str]
    ridge_top_score: Optional[float]
    ridge_margin_gap: Optional[float]
    rejection_reasons: List[str] = field(default_factory=list)
    thresholds_applied: Dict[str, Any] = field(default_factory=dict)
    safety_advisory_warning: str = (
        "SAFETY MANDATE: Model predictions provide computer vision assistance and do NOT "
        "constitute an automatic chemical or pesticide prescription. Always consult an authorized "
        "ICAR-NRCP or state agricultural officer before applying chemical treatments."
    )
    diagnostics: Dict[str, Any] = field(default_factory=dict)

    def to_dict(self) -> Dict[str, Any]:
        return {
            "decision_status": self.decision_status,
            "accepted": self.accepted,
            "models_agreed": self.models_agreed,
            "final_class": self.final_class,
            "xgb_prediction": self.xgb_prediction,
            "xgb_confidence": self.xgb_confidence,
            "xgb_entropy_bits": self.xgb_entropy_bits,
            "ridge_prediction": self.ridge_prediction,
            "ridge_top_score": self.ridge_top_score,
            "ridge_margin_gap": self.ridge_margin_gap,
            "rejection_reasons": self.rejection_reasons,
            "thresholds_applied": self.thresholds_applied,
            "safety_advisory_warning": self.safety_advisory_warning,
            "diagnostics": self.diagnostics
        }


class DecisionEngine:
    """
    Evaluates predictions from XGBoost and Ridge against input integrity,
    classifier agreement, and provisional uncertainty thresholds.
    """

    def __init__(self, policy: Optional[ThresholdPolicy] = None):
        self.policy = policy or ThresholdPolicy()

    @staticmethod
    def compute_shannon_entropy(probs: np.ndarray, eps: float = 1e-12) -> float:
        """Computes predictive entropy H(P) = -sum(p * log2(p)) in bits."""
        p_safe = np.clip(probs, eps, 1.0)
        return float(-np.sum(p_safe * np.log2(p_safe)))

    @staticmethod
    def validate_xgb_probabilities(probs: np.ndarray, num_classes: int = 5) -> Tuple[bool, str]:
        """Validates that XGBoost output is a mathematically well-formed probability distribution."""
        if not isinstance(probs, np.ndarray):
            return False, "XGBoost probabilities must be a numpy ndarray"
        if probs.ndim != 1 or probs.shape[0] != num_classes:
            return False, f"Expected 1D probability vector of length {num_classes}, got shape {probs.shape}"
        if not np.all(np.isfinite(probs)):
            return False, "Non-finite (NaN or Inf) values found in XGBoost probabilities"
        if np.any(probs < 0.0) or np.any(probs > 1.0):
            return False, "Probabilities outside [0.0, 1.0] interval"
        if abs(np.sum(probs) - 1.0) > 1e-3:
            return False, f"Probabilities do not sum to 1.0 (sum = {np.sum(probs):.6f})"
        return True, "Valid probability distribution"

    @staticmethod
    def validate_ridge_scores(scores: np.ndarray, num_classes: int = 5) -> Tuple[bool, str]:
        """Validates that Ridge decision scores are well-formed linear margins."""
        if not isinstance(scores, np.ndarray):
            return False, "Ridge scores must be a numpy ndarray"
        if scores.ndim != 1 or scores.shape[0] != num_classes:
            return False, f"Expected 1D score vector of length {num_classes}, got shape {scores.shape}"
        if not np.all(np.isfinite(scores)):
            return False, "Non-finite (NaN or Inf) values found in Ridge decision scores"
        return True, "Valid Ridge decision scores"

    def evaluate(
        self,
        xgb_predicted_class: str,
        xgb_probabilities: np.ndarray,
        ridge_predicted_class: str,
        ridge_decision_scores: np.ndarray,
        classes: List[str],
        input_validation_error: Optional[str] = None
    ) -> DecisionResult:
        """
        Coordinates dual model outputs, checks agreement and safety thresholds,
        and produces an actionable decision result.
        """
        thresholds_meta = {
            "policy_name": self.policy.policy_name,
            "min_xgb_confidence": self.policy.min_xgb_confidence,
            "max_entropy_bits": self.policy.max_entropy,
            "min_ridge_margin_gap": self.policy.min_ridge_margin_gap,
            "require_agreement": self.policy.require_agreement,
            "policy_status": "PROVISIONAL"
        }

        # 1. Input Validation Failure Gate
        if input_validation_error:
            return DecisionResult(
                decision_status=DecisionStatus.INVALID_INPUT.value,
                accepted=False,
                models_agreed=False,
                final_class=None,
                xgb_prediction=None,
                xgb_confidence=None,
                xgb_entropy_bits=None,
                ridge_prediction=None,
                ridge_top_score=None,
                ridge_margin_gap=None,
                rejection_reasons=[f"Input validation failed: {input_validation_error}"],
                thresholds_applied=thresholds_meta
            )

        # 2. Model Output Validation Gates
        num_classes = len(classes)
        xgb_valid, xgb_err = self.validate_xgb_probabilities(xgb_probabilities, num_classes)
        ridge_valid, ridge_err = self.validate_ridge_scores(ridge_decision_scores, num_classes)

        if not xgb_valid or not ridge_valid:
            reasons = []
            if not xgb_valid:
                reasons.append(f"XGBoost output malformed: {xgb_err}")
            if not ridge_valid:
                reasons.append(f"Ridge output malformed: {ridge_err}")
            return DecisionResult(
                decision_status=DecisionStatus.MODEL_ERROR.value,
                accepted=False,
                models_agreed=False,
                final_class=None,
                xgb_prediction=xgb_predicted_class,
                xgb_confidence=None,
                xgb_entropy_bits=None,
                ridge_prediction=ridge_predicted_class,
                ridge_top_score=None,
                ridge_margin_gap=None,
                rejection_reasons=reasons,
                thresholds_applied=thresholds_meta
            )

        # 3. Compute Analytical Metrics
        xgb_conf = float(np.max(xgb_probabilities))
        xgb_entropy = self.compute_shannon_entropy(xgb_probabilities)

        # Ridge margins and gap
        sorted_margins = np.sort(ridge_decision_scores)
        ridge_top_margin = float(sorted_margins[-1])
        ridge_runner_up_margin = float(sorted_margins[-2])
        margin_gap = float(ridge_top_margin - ridge_runner_up_margin)

        # Heuristic (uncalibrated) softmax distribution for Ridge (T=2.0)
        ridge_heuristic_dist = softmax(ridge_decision_scores / 2.0)

        # 4. Agreement Check
        models_agreed = bool(xgb_predicted_class == ridge_predicted_class)

        # 5. Abstention & Threshold Evaluation
        rejection_reasons = []

        if self.policy.require_agreement and not models_agreed:
            rejection_reasons.append(
                f"Model Disagreement: XGBoost predicted '{xgb_predicted_class}' but Ridge predicted '{ridge_predicted_class}'."
            )

        if xgb_conf < self.policy.min_xgb_confidence:
            rejection_reasons.append(
                f"Low XGBoost Confidence: Top probability {xgb_conf:.3f} is below provisional threshold {self.policy.min_xgb_confidence:.3f}."
            )

        if xgb_entropy > self.policy.max_entropy:
            rejection_reasons.append(
                f"High Predictive Entropy: Shannon entropy {xgb_entropy:.3f} bits exceeds provisional bound {self.policy.max_entropy:.3f} bits."
            )

        if margin_gap < self.policy.min_ridge_margin_gap:
            rejection_reasons.append(
                f"Narrow Ridge Margin Gap: Top margin gap {margin_gap:.3f} is below provisional threshold {self.policy.min_ridge_margin_gap:.3f}."
            )

        # 6. Formulate Outcome
        is_accepted = len(rejection_reasons) == 0
        status = DecisionStatus.PREDICTION_ACCEPTED.value if is_accepted else DecisionStatus.REVIEW_REQUIRED.value
        final_class = xgb_predicted_class if is_accepted else None

        diagnostics = {
            "xgb_probabilities_by_class": {
                cls: round(float(xgb_probabilities[idx]), 4)
                for idx, cls in enumerate(classes)
            },
            "ridge_decision_scores_by_class": {
                cls: round(float(ridge_decision_scores[idx]), 4)
                for idx, cls in enumerate(classes)
            },
            "ridge_heuristic_scores_by_class": {
                cls: round(float(ridge_heuristic_dist[idx]), 4)
                for idx, cls in enumerate(classes)
            },
            "ridge_heuristic_note": "Uncalibrated temperature-scaled softmax (T=2.0); NOT a true probability."
        }

        return DecisionResult(
            decision_status=status,
            accepted=is_accepted,
            models_agreed=models_agreed,
            final_class=final_class,
            xgb_prediction=xgb_predicted_class,
            xgb_confidence=round(xgb_conf, 4),
            xgb_entropy_bits=round(xgb_entropy, 4),
            ridge_prediction=ridge_predicted_class,
            ridge_top_score=round(ridge_top_margin, 4),
            ridge_margin_gap=round(margin_gap, 4),
            rejection_reasons=rejection_reasons,
            thresholds_applied=thresholds_meta,
            diagnostics=diagnostics
        )

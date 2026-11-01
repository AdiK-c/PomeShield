"""
schemas.py
----------
Pydantic Request & Response Schemas for the FastAPI AI Microservice.
"""

from typing import Dict, Any, List, Optional
from pydantic import BaseModel, Field


class HealthResponse(BaseModel):
    status: str = Field(..., description="Overall service status (HEALTHY / DEGRADED)")
    model_loading_status: str = Field(..., description="AI model loading state (LOADED / FAILED)")
    model_versions: Dict[str, str] = Field(default_factory=dict, description="Component framework and model versions")
    supported_input_types: List[str] = Field(default_factory=list, description="Accepted MIME media types")
    supported_disease_classes: List[str] = Field(default_factory=list, description="List of recognized disease classes")
    advisory_content_available: bool = Field(..., description="Availability of bilingual advisory catalog")
    database_connected: bool = Field(..., description="PostgreSQL persistence connectivity")
    timestamp: str = Field(..., description="UTC ISO timestamp of health probe")


class InfoResponse(BaseModel):
    service_name: str
    version: str
    supported_classes: List[Dict[str, Any]]
    accepted_image_types: List[str]
    max_upload_size_mb: int
    model_metadata: Dict[str, Any]
    available_explanation_methods: List[str]
    explicit_limitations: List[str]


class XGBoostPredictionDetails(BaseModel):
    class_name: str
    probabilities: Dict[str, float]
    max_probability: float
    entropy_bits: float


class RidgePredictionDetails(BaseModel):
    class_name: str
    decision_scores: Dict[str, float]
    margin_gap: float
    heuristic_scores: Dict[str, float]
    note: str = "Linear margin scores; heuristic scores are uncalibrated softmax (T=2.0)"


class DecisionDetails(BaseModel):
    models_agreed: bool
    decision_status: str
    final_class: Optional[str] = None
    review_required: bool
    rejection_reasons: List[str] = Field(default_factory=list)


class SeverityDetails(BaseModel):
    status: str
    affected_area_percentage: Optional[float] = None
    severity_grade: Optional[str] = None
    reason: str


class ExplainabilitySummary(BaseModel):
    status: str
    target_class: Optional[str] = None
    heatmap_shape: Optional[List[int]] = None
    top_contributing_features: Optional[List[Dict[str, Any]]] = None


class AdvisorySummary(BaseModel):
    status: str
    disease_id: Optional[str] = None
    common_name: Optional[str] = None
    symptoms: Optional[str] = None
    source_organization: Optional[str] = None


class PredictionResponse(BaseModel):
    request_id: str
    status: str
    predictions: Dict[str, Any]
    decision: DecisionDetails
    severity: SeverityDetails
    explainability: Optional[ExplainabilitySummary] = None
    advisory: Optional[AdvisorySummary] = None
    warnings: List[str] = Field(default_factory=list)
    latency_ms: float


class ExplainResponse(BaseModel):
    request_id: str
    explanation_method: str
    explanation_status: str
    target_class: str
    image_dimensions: List[int]
    gradcam_heatmap_shape: List[int]
    gradcam_heatmap_base64: Optional[str] = None
    diagnostics: Dict[str, Any]
    important_limitations: List[str]


class AdvisoryCatalogResponse(BaseModel):
    total_classes: int
    supported_languages: List[str]
    classes: List[Dict[str, Any]]
    catalog_title: str


class ReviewCasesResponse(BaseModel):
    persistence_available: bool
    mode: str
    message: str
    total_count: int
    reviews: List[Dict[str, Any]]


class ErrorResponse(BaseModel):
    error_code: str
    message: str
    details: Optional[Any] = None
    request_id: Optional[str] = None

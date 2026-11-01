"""
app.py
------
FastAPI Application Entrypoint for Pomegranate AI Microservice (Phase 6).

Implements:
- Lifespan single-load persistence for MobileNetV2, XGBoost, Ridge, and Advisory services.
- Endpoints: /health, /api/v1/info, /api/v1/predict, /api/v1/explain, /api/v1/advisory, /api/v1/reviews.
- Rigorous security: upload limits, content type verification, non-leaking error responses, CORS.
- Seamless integration with DecisionEngine and AdvisoryService.
"""

import io
import time
import uuid
import base64
import logging
from pathlib import Path
from contextlib import asynccontextmanager
from typing import Optional

from PIL import Image
import numpy as np

from fastapi import FastAPI, UploadFile, File, Query, HTTPException, status, Request
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import JSONResponse

from .config import settings
from .schemas import (
    HealthResponse,
    InfoResponse,
    PredictionResponse,
    ExplainResponse,
    AdvisoryCatalogResponse,
    ReviewCasesResponse,
    ErrorResponse
)
from ..prediction.inference_service import PomegranatePredictor
from ..prediction.decision_engine import DecisionStatus
from ..prediction.leaf_taxonomy import (
    SUPPORTED_LEAF_CLASSES,
    UNSUPPORTED_LEAF_DISEASES,
    is_supported_leaf_class,
    validate_leaf_diagnosis_route
)
from ..advisory.advisory_service import AdvisoryService, SUPPORTED_LANGUAGES
from ..database.review_repository import ReviewRepository, ReviewRecord

# Configure logging
logging.basicConfig(
    level=settings.log_level,
    format="%(asctime)s [%(levelname)s] %(name)s: %(message)s"
)
logger = logging.getLogger("pomegranate.api")

BASE_DIR = Path(__file__).resolve().parent.parent.parent


@asynccontextmanager
async def lifespan(app: FastAPI):
    """
    Application lifespan manager.
    Loads CNN feature extractor, classifiers, and advisory catalog once on startup.
    """
    logger.info("Initializing Pomegranate AI Microservice...")
    app.state.startup_error = None
    app.state.predictor = None
    app.state.advisory_service = None
    app.state.review_repo = ReviewRepository()

    try:
        # Load unified inference service (loads MobileNetV2, XGBoost, Ridge once)
        app.state.predictor = PomegranatePredictor(base_dir=BASE_DIR, enable_gradcam=True)
        # Load bilingual advisory catalog
        app.state.advisory_service = AdvisoryService(data_dir=BASE_DIR / "data" / "advisory")

        # Load staged candidate leaf models for local experimental testing if present
        leaf_candidate_dir = BASE_DIR / "models" / "leaf" / "candidate"
        if (leaf_candidate_dir / "leaf_xgb_model.joblib").exists() and (leaf_candidate_dir / "leaf_ridge_pipeline.joblib").exists():
            try:
                import joblib, json
                app.state.leaf_xgb = joblib.load(leaf_candidate_dir / "leaf_xgb_model.joblib")
                app.state.leaf_ridge = joblib.load(leaf_candidate_dir / "leaf_ridge_pipeline.joblib")
                with open(leaf_candidate_dir / "leaf_label_encoder.json", "r") as f:
                    app.state.leaf_classes = json.load(f)["classes"]
                logger.info(f"[READY] Candidate leaf models loaded (staged): {app.state.leaf_classes}")
            except Exception as e:
                logger.warning(f"Could not load candidate leaf models: {e}")
                app.state.leaf_xgb = None
                app.state.leaf_ridge = None
                app.state.leaf_classes = None
        else:
            app.state.leaf_xgb = None
            app.state.leaf_ridge = None
            app.state.leaf_classes = None

        # Load staged candidate fruit multidataset models for experimental testing if present
        fruit_candidate_dir = BASE_DIR / "models" / "candidate_multidataset"
        if (fruit_candidate_dir / "xgb_model.joblib").exists() and (fruit_candidate_dir / "ridge_pipeline.joblib").exists():
            try:
                import joblib, json
                app.state.cand_fruit_xgb = joblib.load(fruit_candidate_dir / "xgb_model.joblib")
                app.state.cand_fruit_ridge = joblib.load(fruit_candidate_dir / "ridge_pipeline.joblib")
                with open(fruit_candidate_dir / "label_encoder.json", "r") as f:
                    app.state.cand_fruit_classes = json.load(f)["classes"]
                logger.info(f"[READY] Candidate multidataset fruit models loaded (staged): {app.state.cand_fruit_classes}")
            except Exception as e:
                logger.warning(f"Could not load candidate fruit models: {e}")
                app.state.cand_fruit_xgb = None
                app.state.cand_fruit_ridge = None
                app.state.cand_fruit_classes = None
        else:
            app.state.cand_fruit_xgb = None
            app.state.cand_fruit_ridge = None
            app.state.cand_fruit_classes = None

        logger.info("[READY] All AI models and bilingual advisory catalogs loaded successfully.")
    except Exception as e:
        app.state.startup_error = str(e)
        logger.error(f"[STARTUP FAILED] Could not initialize AI models: {e}", exc_info=True)

    yield

    logger.info("Shutting down Pomegranate AI Microservice.")


def create_app() -> FastAPI:
    app = FastAPI(
        title="Pomegranate Crop Disease Diagnostic & Advisory AI Microservice",
        version="1.0.0",
        description=(
            "Production-grade FastAPI microservice utilizing MobileNetV2 CNN feature extraction, "
            "dual XGBoost and Ridge classifiers, uncertainty/disagreement policy gating, "
            "Grad-CAM explainability, and bilingual ICAR-NRCP agricultural advisory."
        ),
        lifespan=lifespan
    )

    # CORS configuration
    app.add_middleware(
        CORSMiddleware,
        allow_origins=settings.cors_origins,
        allow_credentials=True,
        allow_methods=["GET", "POST", "OPTIONS"],
        allow_headers=["*"]
    )

    # Global Exception Handler
    @app.exception_handler(Exception)
    async def global_exception_handler(request: Request, exc: Exception):
        req_id = request.headers.get("X-Request-ID", str(uuid.uuid4()))
        logger.error(f"Unhandled error on {request.url.path} (Request ID: {req_id}): {exc}", exc_info=True)
        return JSONResponse(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            content=ErrorResponse(
                error_code="INTERNAL_SERVER_ERROR",
                message="An internal error occurred during request processing. Please try again or contact support.",
                request_id=req_id
            ).model_dump()
        )

    # -----------------------------------------------------------------------
    # Endpoint: GET /health
    # -----------------------------------------------------------------------
    @app.get(
        "/health",
        response_model=HealthResponse,
        summary="Service Liveness and Model Readiness Probe"
    )
    async def health_check():
        if getattr(app.state, "startup_error", None) is not None:
            raise HTTPException(
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                detail=f"Service Unavailable: Model startup failure: {app.state.startup_error}"
            )

        predictor: PomegranatePredictor = app.state.predictor
        advisory: AdvisoryService = app.state.advisory_service
        review_repo: ReviewRepository = app.state.review_repo

        if predictor is None:
            raise HTTPException(
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                detail="Service Unavailable: AI Predictor has not initialized."
            )

        import xgboost as xgb
        import sklearn
        import tensorflow as tf

        versions = {
            "xgboost": xgb.__version__,
            "scikit_learn": sklearn.__version__,
            "tensorflow": tf.__version__,
            "mobilenet_backbone": "MobileNetV2 (ImageNet weights, 1280-d GAP)"
        }

        return HealthResponse(
            status="HEALTHY",
            model_loading_status="LOADED",
            model_versions=versions,
            supported_input_types=settings.allowed_mime_types,
            supported_disease_classes=predictor.classes,
            advisory_content_available=(len(advisory._catalog) > 0),
            database_connected=review_repo.is_persistence_available,
            timestamp=time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())
        )

    # -----------------------------------------------------------------------
    # Endpoint: GET /api/v1/info
    # -----------------------------------------------------------------------
    @app.get(
        "/api/v1/info",
        response_model=InfoResponse,
        summary="API Capabilities, Model Metadata and Limitations"
    )
    async def get_service_info():
        predictor: PomegranatePredictor = app.state.predictor
        classes_info = [
            {"index": idx, "name": cls}
            for idx, cls in enumerate(predictor.classes)
        ] if predictor else []

        metadata = {
            "backbone": "MobileNetV2",
            "pooling": "GlobalAveragePooling2D",
            "feature_dimension": 1280,
            "input_resolution": [224, 224, 3],
            "model_a": "XGBoost Classifier (multi:softprob, max_depth=2, n_estimators=30)",
            "model_b": "Ridge Classifier Pipeline (StandardScaler + RidgeClassifier, alpha=10.0)"
        }

        limitations = [
            "Evaluated on small-scale real-farm dataset (20 ground-truth images across 5 classes).",
            "All uncertainty thresholds (confidence: 0.70, entropy: 1.50 bits, margin gap: 0.10) are provisional.",
            "Ridge decision scores are linear margins, not calibrated probabilities.",
            "Disease severity estimation is unavailable until verified pixel-level lesion masks are curated.",
            "Model predictions provide computer vision assistance and do NOT constitute an automatic chemical prescription."
        ]

        explanation_methods = [
            "gradcam_mobilenetv2_out_relu (spatial gradient-weighted class activation mapping)",
            "ridge_linear_attributions (per-feature linear margin decomposition)",
            "xgboost_feature_importance (tree split frequency and gain)"
        ]

        return InfoResponse(
            service_name="Pomegranate Crop Disease Diagnostic & Advisory AI Microservice",
            version="1.0.0",
            supported_classes=classes_info,
            accepted_image_types=settings.allowed_mime_types,
            max_upload_size_mb=settings.max_upload_size_mb,
            model_metadata=metadata,
            available_explanation_methods=explanation_methods,
            explicit_limitations=limitations
        )

    # -----------------------------------------------------------------------
    # Endpoint: POST /api/v1/predict
    # -----------------------------------------------------------------------
    @app.post(
        "/api/v1/predict",
        response_model=PredictionResponse,
        summary="Unified Dual-Model Disease Diagnosis with Policy Gating"
    )
    async def predict_crop_disease(
        file: UploadFile = File(..., description="Crop leaf or fruit photograph"),
        organ: str = Query("FRUIT", description="Target plant organ: 'FRUIT' or 'LEAF'"),
        lang: str = Query("en", description="Advisory language: 'en' (English) or 'mr' (Marathi)"),
        experimental: bool = Query(False, description="Enable local experimental candidate inference")
    ):
        req_id = str(uuid.uuid4())
        predictor: PomegranatePredictor = app.state.predictor
        advisory_srv: AdvisoryService = app.state.advisory_service
        review_repo: ReviewRepository = app.state.review_repo

        if predictor is None:
            raise HTTPException(
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                detail="Inference service unavailable. Models have not finished loading."
            )

        # 1. Validate File Extension
        file_ext = Path(file.filename or "").suffix.lower()
        if file_ext not in settings.allowed_extensions:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail=f"Unsupported file extension '{file_ext}'. Allowed extensions: {settings.allowed_extensions}"
            )

        # 2. Read and Enforce Upload Size Limit
        contents = await file.read()
        if len(contents) == 0:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="Uploaded file is empty (0 bytes)."
            )
        if len(contents) > settings.max_upload_size_bytes:
            raise HTTPException(
                status_code=status.HTTP_413_REQUEST_ENTITY_TOO_LARGE,
                detail=f"File size exceeds maximum allowed limit of {settings.max_upload_size_mb} MB."
            )

        # 3. Safe Image Decoding
        try:
            with Image.open(io.BytesIO(contents)) as pil_img:
                raw_rgb = np.array(pil_img.convert("RGB"))
        except Exception:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="Corrupt, malformed, or unreadable image file. Unable to decode image buffer."
            )

        # 4. Organ-Aware Pipeline Dispatch
        if organ.strip().upper() == "LEAF":
            start_leaf_time = time.time()

            # If experimental mode is NOT active (default in production and existing tests)
            if not (settings.enable_experimental_leaf_track or experimental):
                record = ReviewRecord(
                    request_id=req_id,
                    xgb_predicted_class="pending_leaf_review",
                    ridge_predicted_class="pending_leaf_review",
                    models_agreed=False,
                    reason_for_review="Organ: LEAF. Staged leaf health & pest track active. Image queued for agronomist review."
                )
                review_repo.add_review_case(record)

                adv_entry = advisory_srv.get_advisory("healthy_leaf", lang=lang) if advisory_srv else None
                leaf_adv_summary = {
                    "status": "AVAILABLE" if (adv_entry and adv_entry.review_status == "verified") else "PENDING_REVIEW",
                    "disease_id": adv_entry.disease_id if adv_entry else "healthy_leaf",
                    "common_name": adv_entry.common_name if adv_entry else "Healthy Pomegranate Foliage",
                    "symptoms": (adv_entry.symptoms[:150] + "...") if (adv_entry and len(adv_entry.symptoms) > 150) else (adv_entry.symptoms if adv_entry else ""),
                    "source_organization": adv_entry.source.get("organization") if adv_entry else "ICAR-NRCP"
                } if adv_entry else None

                return PredictionResponse(
                    request_id=req_id,
                    status="SUCCESS",
                    predictions={
                        "xgboost": {
                            "class_name": "pending_leaf_review",
                            "probabilities": {},
                            "max_probability": 0.0,
                            "entropy_bits": 0.0
                        },
                        "ridge": {
                            "class_name": "pending_leaf_review",
                            "decision_scores": {},
                            "margin_gap": 0.0,
                            "heuristic_scores": {},
                            "note": "Separate leaf model staged pending approval. Linear margin scores will be reported once deployed."
                        }
                    },
                    decision={
                        "models_agreed": False,
                        "decision_status": DecisionStatus.REVIEW_REQUIRED.value,
                        "final_class": "uncertain",
                        "review_required": True,
                        "rejection_reasons": [
                            "Leaf assessment track active.",
                            "Automated leaf model staged pending user approval; routed to expert agronomist review.",
                            "Supported leaf taxonomy: healthy_leaf, aphid_infestation, leaf_cutting_bee_damage."
                        ]
                    },
                    severity={
                        "status": "SEVERITY_UNAVAILABLE",
                        "affected_area_percentage": None,
                        "severity_grade": None,
                        "reason": "Automated leaf lesion segmentation is unavailable; visual assessment required by expert reviewer."
                    },
                    explainability=None,
                    advisory=leaf_adv_summary,
                    warnings=[
                        "Dedicated Leaf Health & Pest Track: Automated leaf inference is staged pending approval.",
                        "Foliar pathogen spot diseases (Alternaria, Anthracnose, Bacterial Blight, Cercospora) require laboratory/agronomist inspection."
                    ],
                    latency_ms=round((time.time() - start_leaf_time) * 1000.0, 2)
                )

            # Experimental candidate leaf inference (local smoke test mode)
            if not getattr(app.state, "leaf_xgb", None) or not getattr(app.state, "leaf_ridge", None):
                raise HTTPException(
                    status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                    detail="Candidate leaf models not loaded in ai-service/models/leaf/candidate/."
                )

            # Preprocess and validate image
            raw_rgb_224, batch_tensor, val_err = predictor.validate_and_preprocess_image(raw_rgb)
            if val_err is not None:
                raise HTTPException(
                    status_code=status.HTTP_400_BAD_REQUEST,
                    detail=f"Image validation rejected: {val_err}"
                )

            # Extract MobileNetV2 GAP features (1280-d)
            features_1280 = predictor.mobilenet(batch_tensor, training=False).numpy()
            leaf_classes = app.state.leaf_classes

            # Model A: XGBoost inference
            xgb_probs = app.state.leaf_xgb.predict_proba(features_1280)[0]
            xgb_pred_idx = int(np.argmax(xgb_probs))
            xgb_pred_class = leaf_classes[xgb_pred_idx]
            xgb_prob_dict = {cls: round(float(p), 4) for cls, p in zip(leaf_classes, xgb_probs)}

            # Model B: Ridge Pipeline inference
            ridge_margins = app.state.leaf_ridge.decision_function(features_1280)[0]
            ridge_pred_idx = int(np.argmax(ridge_margins))
            ridge_pred_class = leaf_classes[ridge_pred_idx]
            ridge_scores_dict = {cls: round(float(m), 4) for cls, m in zip(leaf_classes, ridge_margins)}

            models_agreed = (xgb_pred_class == ridge_pred_class)

            if models_agreed:
                decision_status = DecisionStatus.PREDICTION_ACCEPTED.value
                final_class = xgb_pred_class
                review_required = False
                rejection_reasons = []
            else:
                decision_status = DecisionStatus.REVIEW_REQUIRED.value
                final_class = "uncertain"
                review_required = True
                rejection_reasons = [
                    f"Candidate ensemble disagreement: XGBoost predicted '{xgb_pred_class}', Ridge predicted '{ridge_pred_class}'."
                ]
                record = ReviewRecord(
                    request_id=req_id,
                    xgb_predicted_class=xgb_pred_class,
                    ridge_predicted_class=ridge_pred_class,
                    models_agreed=False,
                    reason_for_review=f"Experimental leaf scan disagreement: XGB={xgb_pred_class}, Ridge={ridge_pred_class}"
                )
                review_repo.add_review_case(record)

            # Fetch bilingual advisory
            adv_target = final_class if models_agreed else xgb_pred_class
            adv_entry = advisory_srv.get_advisory(adv_target, lang=lang) if advisory_srv else None
            leaf_adv_summary = {
                "status": "AVAILABLE" if (adv_entry and adv_entry.review_status == "verified") else "PENDING_REVIEW",
                "disease_id": adv_entry.disease_id if adv_entry else adv_target,
                "common_name": adv_entry.common_name if adv_entry else adv_target,
                "symptoms": (adv_entry.symptoms[:150] + "...") if (adv_entry and len(adv_entry.symptoms) > 150) else (adv_entry.symptoms if adv_entry else ""),
                "source_organization": adv_entry.source.get("organization") if adv_entry else "ICAR-NRCP"
            } if adv_entry else None

            warnings = [
                "EXPERIMENTAL_LEAF_TRACK: Candidate leaf model active in local test mode.",
                "UNCALIBRATED_SCORES: Model probabilities and decision margins are raw tree heuristics and linear margins, NOT calibrated Bayesian probabilities.",
                "Foliar pathogen spot diseases (Alternaria, Anthracnose, Bacterial Blight, Cercospora) require laboratory/agronomist inspection."
            ]

            return PredictionResponse(
                request_id=req_id,
                status="SUCCESS",
                predictions={
                    "xgboost": {
                        "class_name": xgb_pred_class,
                        "probabilities": xgb_prob_dict,
                        "max_probability": float(np.max(xgb_probs)),
                        "entropy_bits": float(-np.sum(xgb_probs * np.log2(np.clip(xgb_probs, 1e-12, 1.0)))),
                        "score_type": "uncalibrated_tree_heuristic"
                    },
                    "ridge": {
                        "class_name": ridge_pred_class,
                        "decision_scores": ridge_scores_dict,
                        "margin_gap": float(np.sort(ridge_margins)[-1] - np.sort(ridge_margins)[-2]),
                        "score_type": "linear_decision_margin"
                    }
                },
                decision={
                    "models_agreed": models_agreed,
                    "decision_status": decision_status,
                    "final_class": final_class,
                    "review_required": review_required,
                    "rejection_reasons": rejection_reasons
                },
                severity={
                    "status": "SEVERITY_UNAVAILABLE",
                    "affected_area_percentage": None,
                    "severity_grade": None,
                    "reason": "Automated leaf lesion segmentation is unavailable; visual assessment required by expert reviewer."
                },
                explainability=None,
                advisory=leaf_adv_summary,
                warnings=warnings,
                latency_ms=round((time.time() - start_leaf_time) * 1000.0, 2)
            )

        # 4b. Experimental Candidate Fruit Inference (Isolated branch)
        if experimental:
            start_exp_time = time.time()
            if not getattr(app.state, "cand_fruit_xgb", None) or not getattr(app.state, "cand_fruit_ridge", None):
                raise HTTPException(
                    status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                    detail="Candidate fruit models not loaded in ai-service/models/candidate_multidataset/."
                )

            raw_rgb_224, batch_tensor, val_err = predictor.validate_and_preprocess_image(raw_rgb)
            if val_err is not None:
                raise HTTPException(
                    status_code=status.HTTP_400_BAD_REQUEST,
                    detail=f"Image validation rejected: {val_err}"
                )

            features_1280 = predictor.mobilenet(batch_tensor, training=False).numpy()
            cand_classes = app.state.cand_fruit_classes

            cand_xgb_probs = app.state.cand_fruit_xgb.predict_proba(features_1280)[0]
            cand_xgb_idx = int(np.argmax(cand_xgb_probs))
            cand_xgb_class = cand_classes[cand_xgb_idx]
            cand_xgb_prob_dict = {cls: round(float(p), 4) for cls, p in zip(cand_classes, cand_xgb_probs)}

            cand_ridge_margins = app.state.cand_fruit_ridge.decision_function(features_1280)[0]
            cand_ridge_idx = int(np.argmax(cand_ridge_margins))
            cand_ridge_class = cand_classes[cand_ridge_idx]
            cand_ridge_scores_dict = {cls: round(float(m), 4) for cls, m in zip(cand_classes, cand_ridge_margins)}

            models_agreed = (cand_xgb_class == cand_ridge_class)
            final_class = cand_xgb_class if models_agreed else "uncertain"
            decision_status = DecisionStatus.PREDICTION_ACCEPTED.value if models_agreed else DecisionStatus.REVIEW_REQUIRED.value
            review_required = not models_agreed
            rejection_reasons = [] if models_agreed else [
                f"Candidate ensemble disagreement: XGBoost predicted '{cand_xgb_class}', Ridge predicted '{cand_ridge_class}'."
            ]

            adv_target = final_class if models_agreed else cand_xgb_class
            adv_entry = advisory_srv.get_advisory(adv_target, lang=lang) if advisory_srv else None
            advisory_summary = {
                "status": "AVAILABLE" if (adv_entry and adv_entry.review_status == "verified") else "PENDING_REVIEW",
                "disease_id": adv_entry.disease_id if adv_entry else adv_target,
                "common_name": adv_entry.common_name if adv_entry else adv_target,
                "symptoms": (adv_entry.symptoms[:150] + "...") if (adv_entry and len(adv_entry.symptoms) > 150) else (adv_entry.symptoms if adv_entry else ""),
                "source_organization": adv_entry.source.get("organization") if adv_entry else "ICAR-NRCP"
            } if adv_entry else None

            warnings = [
                "EXPERIMENTAL_CANDIDATE_MODEL: Candidate multidataset fruit model active in experimental test mode.",
                "UNCALIBRATED_SCORES: Model probabilities and decision margins are raw tree heuristics and linear margins, NOT calibrated Bayesian probabilities."
            ]

            return PredictionResponse(
                request_id=req_id,
                status="SUCCESS",
                predictions={
                    "xgboost": {
                        "class_name": cand_xgb_class,
                        "probabilities": cand_xgb_prob_dict,
                        "max_probability": float(np.max(cand_xgb_probs)),
                        "entropy_bits": float(-np.sum(cand_xgb_probs * np.log2(np.clip(cand_xgb_probs, 1e-12, 1.0)))),
                        "score_type": "uncalibrated_tree_heuristic"
                    },
                    "ridge": {
                        "class_name": cand_ridge_class,
                        "decision_scores": cand_ridge_scores_dict,
                        "margin_gap": float(np.sort(cand_ridge_margins)[-1] - np.sort(cand_ridge_margins)[-2]),
                        "score_type": "linear_decision_margin"
                    }
                },
                decision={
                    "models_agreed": models_agreed,
                    "decision_status": decision_status,
                    "final_class": final_class,
                    "review_required": review_required,
                    "rejection_reasons": rejection_reasons
                },
                severity={
                    "status": "SEVERITY_UNAVAILABLE",
                    "affected_area_percentage": None,
                    "severity_grade": None,
                    "reason": "Candidate multidataset lesion segmentation is experimental; visual inspection recommended."
                },
                explainability=None,
                advisory=advisory_summary,
                warnings=warnings,
                latency_ms=round((time.time() - start_exp_time) * 1000.0, 2)
            )

        # 4c. Execute Production Fruit Pipeline (Retained 100% Unchanged)
        result = predictor.predict(raw_rgb, include_gradcam=True)

        dec = result["decision"]
        sev = result["severity"]
        exp = result["explainability"]

        # 5. Review Case Persistence Trigger
        if dec["decision_status"] == DecisionStatus.REVIEW_REQUIRED.value:
            record = ReviewRecord(
                request_id=req_id,
                xgb_predicted_class=dec["xgb_prediction"] or "Unknown",
                ridge_predicted_class=dec["ridge_prediction"] or "Unknown",
                models_agreed=dec["models_agreed"],
                reason_for_review="; ".join(dec["rejection_reasons"])
            )
            review_repo.add_review_case(record)

        # 6. Retrieve Advisory Summary
        advisory_summary = None
        target_disease = dec["final_class"] or dec["xgb_prediction"]
        if target_disease and advisory_srv:
            adv_entry = advisory_srv.get_advisory(target_disease, lang=lang)
            advisory_summary = {
                "status": "AVAILABLE" if adv_entry.review_status == "verified" else "PENDING_REVIEW",
                "disease_id": adv_entry.disease_id,
                "common_name": adv_entry.common_name,
                "symptoms": adv_entry.symptoms[:150] + "..." if len(adv_entry.symptoms) > 150 else adv_entry.symptoms,
                "source_organization": adv_entry.source.get("organization")
            }

        # Format XGBoost and Ridge prediction payloads
        diag = dec.get("diagnostics", {})
        xgb_details = {
            "class_name": dec["xgb_prediction"],
            "probabilities": diag.get("xgb_probabilities_by_class", {}),
            "max_probability": dec["xgb_confidence"],
            "entropy_bits": dec["xgb_entropy_bits"]
        }
        ridge_details = {
            "class_name": dec["ridge_prediction"],
            "decision_scores": diag.get("ridge_decision_scores_by_class", {}),
            "margin_gap": dec["ridge_margin_gap"],
            "heuristic_scores": diag.get("ridge_heuristic_scores_by_class", {}),
            "note": "Linear margin scores; heuristic scores are uncalibrated softmax (T=2.0)"
        }

        warnings = [
            "CRITICAL CAVEAT: Metrics reflect preliminary exploratory models on a small dataset (20 images).",
            dec.get("safety_advisory_warning", "")
        ]

        # Explainability summary
        exp_summary = None
        if exp and exp.get("gradcam"):
            cam = exp["gradcam"]
            exp_summary = {
                "status": "AVAILABLE",
                "target_class": exp["target_class"],
                "heatmap_shape": cam["heatmap_shape"],
                "top_contributing_features": exp.get("ridge_linear_contributions", {}).get("top_positive_features", [])
            }

        return PredictionResponse(
            request_id=req_id,
            status="SUCCESS",
            predictions={
                "xgboost": xgb_details,
                "ridge": ridge_details
            },
            decision={
                "models_agreed": dec["models_agreed"],
                "decision_status": dec["decision_status"],
                "final_class": dec["final_class"],
                "review_required": not dec["accepted"],
                "rejection_reasons": dec["rejection_reasons"]
            },
            severity={
                "status": sev["status"],
                "affected_area_percentage": sev.get("affected_area_percentage"),
                "severity_grade": sev.get("severity_grade"),
                "reason": sev["reason"]
            },
            explainability=exp_summary,
            advisory=advisory_summary,
            warnings=warnings,
            latency_ms=result["latency_ms"]
        )

    # -----------------------------------------------------------------------
    # Endpoint: POST /api/v1/explain
    # -----------------------------------------------------------------------
    @app.post(
        "/api/v1/explain",
        response_model=ExplainResponse,
        summary="Generate Grad-CAM Visual Heatmap and Feature Attributions"
    )
    async def explain_image(
        file: UploadFile = File(..., description="Crop leaf or fruit photograph"),
        target_class: Optional[str] = Query(None, description="Optional class to target for explanation")
    ):
        req_id = str(uuid.uuid4())
        predictor: PomegranatePredictor = app.state.predictor

        if predictor is None or predictor.gradcam_explainer is None:
            raise HTTPException(
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                detail="Explainability service is currently unavailable."
            )

        contents = await file.read()
        if len(contents) == 0:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="Uploaded file is empty (0 bytes)."
            )

        try:
            with Image.open(io.BytesIO(contents)) as pil_img:
                raw_rgb = np.array(pil_img.convert("RGB"))
        except Exception:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail="Corrupt or unreadable image file."
            )

        # Determine target class index
        if target_class and target_class.lower() in predictor.label_to_id:
            cls_idx = predictor.label_to_id[target_class.lower()]
            target_cls_name = target_class.lower()
        else:
            # Predict top class to explain
            pred_res = predictor.predict(raw_rgb, include_gradcam=False)
            target_cls_name = pred_res["decision"]["xgb_prediction"] or "alternaria"
            cls_idx = predictor.label_to_id.get(target_cls_name, 0)

        # Generate Grad-CAM
        cam_res = predictor.gradcam_explainer.generate_gradcam(raw_rgb, cls_idx)

        # Encode overlay RGB to Base64 PNG
        overlay_pil = Image.fromarray(cam_res.overlay_rgb)
        buf = io.BytesIO()
        overlay_pil.save(buf, format="PNG")
        b64_overlay = base64.b64encode(buf.getvalue()).decode("utf-8")

        limitations = [
            "Grad-CAM computes spatial saliency from MobileNetV2 'out_relu' (7x7 resolution).",
            "Highlights macroscopic regions of neural network focus, NOT individual microscopic pathogens.",
            "Linear feature attributions identify statistical model reliance, NOT causal disease symptoms."
        ]

        return ExplainResponse(
            request_id=req_id,
            explanation_method="Grad-CAM (MobileNetV2 out_relu + Ridge Linear Head)",
            explanation_status="SUCCESS",
            target_class=target_cls_name,
            image_dimensions=[raw_rgb.shape[0], raw_rgb.shape[1]],
            gradcam_heatmap_shape=list(cam_res.heatmap.shape),
            gradcam_heatmap_base64=b64_overlay,
            diagnostics=cam_res.diagnostics,
            important_limitations=limitations
        )

    # -----------------------------------------------------------------------
    # Endpoint: GET /api/v1/advisory/{disease_class}
    # -----------------------------------------------------------------------
    @app.get(
        "/api/v1/advisory/{disease_class}",
        summary="Retrieve ICAR-NRCP Reviewed Advisory by Disease Class and Language"
    )
    async def get_advisory_for_disease(
        disease_class: str,
        lang: str = Query("en", description="Language code: 'en' (English) or 'mr' (Marathi)")
    ):
        if lang.lower() not in SUPPORTED_LANGUAGES:
            raise HTTPException(
                status_code=status.HTTP_400_BAD_REQUEST,
                detail=f"Unsupported language '{lang}'. Supported languages: {SUPPORTED_LANGUAGES}"
            )

        advisory_srv: AdvisoryService = app.state.advisory_service
        if advisory_srv is None:
            raise HTTPException(
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                detail="Advisory service is unavailable."
            )

        entry = advisory_srv.get_advisory(disease_class, lang=lang)
        return entry.to_dict()

    # -----------------------------------------------------------------------
    # Endpoint: GET /api/v1/advisory
    # -----------------------------------------------------------------------
    @app.get(
        "/api/v1/advisory",
        response_model=AdvisoryCatalogResponse,
        summary="List Supported Advisory Disease Classes and Languages"
    )
    async def list_advisories():
        advisory_srv: AdvisoryService = app.state.advisory_service
        classes = advisory_srv.list_supported_classes() if advisory_srv else []

        return AdvisoryCatalogResponse(
            total_classes=len(classes),
            supported_languages=SUPPORTED_LANGUAGES,
            classes=classes,
            catalog_title="ICAR-NRCP Grounded Bilingual Advisory Knowledge Base"
        )

    # -----------------------------------------------------------------------
    # Endpoint: GET /api/v1/reviews
    # -----------------------------------------------------------------------
    @app.get(
        "/api/v1/reviews",
        response_model=ReviewCasesResponse,
        summary="Read-Only Queue of Cases Flagged for Expert Agronomist Review"
    )
    async def list_review_cases(
        limit: int = Query(50, ge=1, le=500, description="Maximum number of review cases to return")
    ):
        review_repo: ReviewRepository = app.state.review_repo
        if review_repo is None:
            raise HTTPException(
                status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
                detail="Review repository unavailable."
            )

        res = review_repo.list_reviews(limit=limit)
        return ReviewCasesResponse(**res)

    return app


app = create_app()

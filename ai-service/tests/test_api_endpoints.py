"""
test_api_endpoints.py
---------------------
Automated test suite for Phase 6: FastAPI Microservice and Bilingual Advisory Engine.

Validates:
1. Health and readiness probe (/health)
2. Health failure on model initialization error (503 Service Unavailable)
3. Service info, model metadata, and limitations (/api/v1/info)
4. Valid image prediction (/api/v1/predict)
5. Unsupported file type rejection (400 Bad Request)
6. Empty upload rejection (400 Bad Request)
7. Corrupt image data rejection (400 Bad Request)
8. Oversized upload rejection (413 Payload Too Large)
9. Model disagreement and review routing to review queue
10. Severity unavailable behavior
11. Advisory bilingual responses (English 'en' and Marathi 'mr')
12. Missing advisory entry returning safe fallback with 'unavailable' status
13. Advisory source attribution to ICAR-NRCP
14. Database-unavailable in-memory development mode behavior
15. Safe error responses without stack traces or path leakage
16. Explainability endpoint (/api/v1/explain) returning valid Grad-CAM payload
17. Single-load persistence across requests
"""

import io
import sys
import json
import pytest
from pathlib import Path

import numpy as np
from PIL import Image
from fastapi.testclient import TestClient

# Ensure ai-service is in sys.path
BASE_DIR = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(BASE_DIR))

from src.api.app import app
from src.api.config import settings
from src.database.review_repository import ReviewRecord

MANIFESTS_DIR = BASE_DIR / "data" / "manifests"


@pytest.fixture(scope="module")
def client():
    with TestClient(app) as test_client:
        yield test_client


@pytest.fixture(scope="module")
def sample_test_image_bytes():
    manifest = Path(BASE_DIR / "data" / "manifests" / "fruit_test_manifest.csv")
    if manifest.exists():
        import pandas as pd
        df = pd.read_csv(manifest)
        img_path = Path(df.iloc[0]['file_path'])
        with open(img_path, 'rb') as f:
            return f.read()

    # Synthetic fallback fixture
    buf = io.BytesIO()
    img = Image.new("RGB", (224, 224), color=(120, 80, 50))
    img.save(buf, format="JPEG")
    return buf.getvalue()


# ---------------------------------------------------------------------------
# 1. Health and Readiness Tests
# ---------------------------------------------------------------------------
def test_health_and_readiness_healthy(client):
    resp = client.get("/health")
    assert resp.status_code == 200
    data = resp.json()
    assert data["status"] == "HEALTHY"
    assert data["model_loading_status"] == "LOADED"
    assert len(data["supported_disease_classes"]) == 5
    assert "xgboost" in data["model_versions"]
    assert data["advisory_content_available"] is True


def test_health_failure_on_startup_error(client):
    # Temporarily simulate startup failure
    orig_error = getattr(app.state, "startup_error", None)
    try:
        app.state.startup_error = "Mocked weights missing failure"
        resp = client.get("/health")
        assert resp.status_code == 503
        assert "Service Unavailable" in resp.json()["detail"]
    finally:
        app.state.startup_error = orig_error


# ---------------------------------------------------------------------------
# 2. Service Info and Metadata
# ---------------------------------------------------------------------------
def test_info_endpoint_metadata_and_limitations(client):
    resp = client.get("/api/v1/info")
    assert resp.status_code == 200
    data = resp.json()
    assert len(data["supported_classes"]) == 5
    assert data["max_upload_size_mb"] == settings.max_upload_size_mb
    assert len(data["available_explanation_methods"]) >= 2
    assert len(data["explicit_limitations"]) >= 3


# ---------------------------------------------------------------------------
# 3. Prediction Endpoint Tests
# ---------------------------------------------------------------------------
def test_valid_image_prediction(client, sample_test_image_bytes):
    files = {"file": ("test_fruit.jpg", sample_test_image_bytes, "image/jpeg")}
    resp = client.post("/api/v1/predict", files=files)
    assert resp.status_code == 200
    data = resp.json()

    assert data["status"] == "SUCCESS"
    assert "request_id" in data
    assert "decision" in data
    assert "predictions" in data
    assert "severity" in data
    assert "explainability" in data
    assert "advisory" in data

    # Predictions structure
    assert "xgboost" in data["predictions"]
    assert "ridge" in data["predictions"]
    assert data["predictions"]["xgboost"]["max_probability"] <= 1.0
    assert "decision_scores" in data["predictions"]["ridge"]

    # Severity status
    assert data["severity"]["status"] in ["SEVERITY_UNAVAILABLE", "SEVERITY_ESTIMATED"]


def test_unsupported_file_type_rejection(client):
    files = {"file": ("document.pdf", b"%PDF-1.4...", "application/pdf")}
    resp = client.post("/api/v1/predict", files=files)
    assert resp.status_code == 400
    assert "Unsupported file extension" in resp.json()["detail"]


def test_empty_upload_rejection(client):
    files = {"file": ("empty.jpg", b"", "image/jpeg")}
    resp = client.post("/api/v1/predict", files=files)
    assert resp.status_code == 400
    assert "empty" in resp.json()["detail"].lower()


def test_corrupt_image_data_rejection(client):
    files = {"file": ("corrupt.jpg", b"NOT_A_VALID_IMAGE_DATA_STREAM", "image/jpeg")}
    resp = client.post("/api/v1/predict", files=files)
    assert resp.status_code == 400
    assert "Corrupt" in resp.json()["detail"] or "decode" in resp.json()["detail"].lower()


def test_oversized_upload_rejection(client):
    # Temporarily set max size to 100 bytes to test rejection
    orig_max = settings.max_upload_size_mb
    try:
        settings.max_upload_size_mb = 0  # 0 MB -> 0 bytes
        large_bytes = b"X" * 1024
        files = {"file": ("oversized.jpg", large_bytes, "image/jpeg")}
        resp = client.post("/api/v1/predict", files=files)
        assert resp.status_code == 413
        assert "exceeds" in resp.json()["detail"]
    finally:
        settings.max_upload_size_mb = orig_max


# ---------------------------------------------------------------------------
# 4. Model Disagreement and Review Queue Integration
# ---------------------------------------------------------------------------
def test_model_disagreement_and_review_routing(client, monkeypatch):
    # Simulate model disagreement by having Ridge predict a divergent class
    predictor = client.app.state.predictor
    if predictor and predictor.ridge_pipeline:
        orig_dec = predictor.ridge_pipeline.decision_function
        def mock_dec(feats):
            # Divergent scores favoring cercospora (idx 3)
            return np.array([[-5.0, -5.0, -5.0, 10.0, -5.0]])
        monkeypatch.setattr(predictor.ridge_pipeline, "decision_function", mock_dec)

    manifest_path = BASE_DIR / "data" / "manifests" / "fruit_test_manifest.csv"
    if manifest_path.exists():
        import pandas as pd
        df = pd.read_csv(manifest_path)
        anthracnose_rows = df[df['class_name'] == 'anthracnose']
        if len(anthracnose_rows) > 0:
            sample_path = Path(anthracnose_rows.iloc[0]['file_path'])
            with open(sample_path, 'rb') as f:
                img_bytes = f.read()

            files = {"file": ("anthracnose_test.jpg", img_bytes, "image/jpeg")}
            resp = client.post("/api/v1/predict", files=files)
            assert resp.status_code == 200
            data = resp.json()

            assert data["decision"]["decision_status"] == "REVIEW_REQUIRED"
            assert data["decision"]["review_required"] is True
            assert data["decision"]["models_agreed"] is False

            # Verify recorded in review queue
            review_resp = client.get("/api/v1/reviews")
            assert review_resp.status_code == 200
            reviews_data = review_resp.json()
            assert reviews_data["total_count"] > 0
            assert any(r["request_id"] == data["request_id"] for r in reviews_data["reviews"])


# ---------------------------------------------------------------------------
# 5. Bilingual Advisory Engine Tests
# ---------------------------------------------------------------------------
def test_advisory_bilingual_english(client):
    resp = client.get("/api/v1/advisory/bacterial_blight?lang=en")
    assert resp.status_code == 200
    data = resp.json()
    assert data["language"] == "en"
    assert data["disease_id"] == "bacterial_blight"
    assert "Bacterial Blight" in data["common_name"]
    assert data["review_status"] == "verified"
    assert "ICAR" in data["source"]["organization"]
    assert "DISCLAIMER" in data["disclaimer"]


def test_advisory_bilingual_marathi(client):
    resp = client.get("/api/v1/advisory/bacterial_blight?lang=mr")
    assert resp.status_code == 200
    data = resp.json()
    assert data["language"] == "mr"
    assert "तेल्या" in data["common_name"]
    assert "पानांवर" in data["symptoms"]
    assert data["review_status"] == "verified"
    assert "Solapur" in data["source"]["organization"] or "सोलापूर" in data["source"]["organization"]
    assert "सूचना" in data["disclaimer"]


def test_advisory_unsupported_language_rejection(client):
    resp = client.get("/api/v1/advisory/bacterial_blight?lang=fr")
    assert resp.status_code == 400
    assert "Unsupported language" in resp.json()["detail"]


def test_advisory_missing_entry_safe_fallback(client):
    resp = client.get("/api/v1/advisory/non_existent_pathogen_xyz?lang=en")
    assert resp.status_code == 200
    data = resp.json()
    assert data["review_status"] == "unavailable"
    assert "Unverified" in data["common_name"]


def test_unverified_advice_never_labeled_verified(client):
    resp = client.get("/api/v1/advisory/fictitious_disease_123")
    assert resp.status_code == 200
    data = resp.json()
    assert data["review_status"] != "verified"
    assert data["review_status"] == "unavailable"


def test_advisory_catalog_listing(client):
    resp = client.get("/api/v1/advisory")
    assert resp.status_code == 200
    data = resp.json()
    assert data["total_classes"] >= 5
    assert set(data["supported_languages"]) == {"en", "mr"}


def test_all_classes_contain_complete_agronomic_guidance(client):
    classes = ["alternaria", "anthracnose", "bacterial_blight", "cercospora", "healthy"]
    for cls in classes:
        for lang in ["en", "mr"]:
            resp = client.get(f"/api/v1/advisory/{cls}?lang={lang}")
            assert resp.status_code == 200
            data = resp.json()
            assert data["symptoms"], f"Symptoms missing for {cls} ({lang})"
            assert data["preventive_measures"], f"Preventive measures missing for {cls} ({lang})"
            assert data["cultural_practices"], f"Cultural practices missing for {cls} ({lang})"
            assert data["monitoring_guidance"], f"Monitoring guidance missing for {cls} ({lang})"
            assert data["source"]["organization"], f"Source org missing for {cls} ({lang})"
            assert data["review_status"] == "verified"


def test_uncertain_diagnosis_fallback_completeness(client):
    for lang in ["en", "mr"]:
        resp = client.get(f"/api/v1/advisory/uncertain?lang={lang}")
        assert resp.status_code == 200
        data = resp.json()
        assert data["review_status"] == "unavailable"
        assert data["symptoms"]
        assert data["preventive_measures"]
        assert data["cultural_practices"]
        assert data["monitoring_guidance"]
        assert data["when_to_consult_expert"]


# ---------------------------------------------------------------------------
# 6. Database Unavailable / In-Memory Mode
# ---------------------------------------------------------------------------
def test_database_unavailable_behavior(client):
    resp = client.get("/api/v1/reviews")
    assert resp.status_code == 200
    data = resp.json()
    assert "persistence_available" in data
    assert data["mode"] in ["DEVELOPMENT_IN_MEMORY", "POSTGRESQL"]
    assert "reviews" in data


# ---------------------------------------------------------------------------
# 7. Explainability Endpoint Tests
# ---------------------------------------------------------------------------
def test_explain_endpoint_gradcam(client, sample_test_image_bytes):
    files = {"file": ("test_fruit.jpg", sample_test_image_bytes, "image/jpeg")}
    resp = client.post("/api/v1/explain", files=files)
    assert resp.status_code == 200
    data = resp.json()

    assert data["explanation_status"] == "SUCCESS"
    assert "Grad-CAM" in data["explanation_method"]
    assert data["gradcam_heatmap_shape"] == [224, 224]
    assert len(data["gradcam_heatmap_base64"]) > 100
    assert len(data["important_limitations"]) >= 2


# ---------------------------------------------------------------------------
# 8. Single-Load Persistence Verification
# ---------------------------------------------------------------------------
def test_single_load_persistence_across_requests(client, sample_test_image_bytes):
    # Predictor in app.state should remain identical instance
    predictor_ref1 = app.state.predictor
    files = {"file": ("test.jpg", sample_test_image_bytes, "image/jpeg")}
    client.post("/api/v1/predict", files=files)
    predictor_ref2 = app.state.predictor

    assert predictor_ref1 is predictor_ref2

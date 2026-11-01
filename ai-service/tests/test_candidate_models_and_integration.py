"""
test_candidate_models_and_integration.py
----------------------------------------
Integration test suite for experimental candidate models and FastAPI integration:
1. Validates candidate fruit models (XGBoost, Ridge, label encoder, config) in candidate_multidataset/.
2. Validates candidate leaf models (XGBoost, Ridge, label encoder) in leaf/candidate/.
3. Tests experimental inference endpoint path with experimental=True for both fruit and leaf.
4. Verifies production endpoint behavior (experimental=False) remains 100% intact.
5. Verifies zero leakage between train, validation, and test split manifests.
6. Asserts production model hashes remain strictly untouched.
"""

import os
import io
import json
import hashlib
import pytest
import numpy as np
import pandas as pd
from PIL import Image
from pathlib import Path
from fastapi.testclient import TestClient

from src.api.app import app

BASE_DIR = Path(__file__).resolve().parent.parent
PROD_MODELS_DIR = BASE_DIR / "models" / "fruit"
PROD_BACKUP_DIR = BASE_DIR / "models" / "production_backup_stable"
CAND_FRUIT_DIR = BASE_DIR / "models" / "candidate_multidataset"
CAND_LEAF_DIR = BASE_DIR / "models" / "leaf" / "candidate"
MANIFEST_DIR = BASE_DIR / "data" / "multi_dataset_audit"


@pytest.fixture(scope="module")
def client():
    with TestClient(app) as test_client:
        yield test_client


def create_test_image_bytes(color=(180, 50, 40), size=(224, 224)):
    img = Image.new("RGB", size, color=color)
    buf = io.BytesIO()
    img.save(buf, format="JPEG")
    return buf.getvalue()


def test_candidate_fruit_artifacts_exist():
    """Verify all expected candidate fruit model artifacts are present in versioned dir."""
    assert (CAND_FRUIT_DIR / "xgb_model.joblib").exists()
    assert (CAND_FRUIT_DIR / "xgb_model.json").exists()
    assert (CAND_FRUIT_DIR / "ridge_pipeline.joblib").exists()
    assert (CAND_FRUIT_DIR / "label_encoder.json").exists()
    assert (CAND_FRUIT_DIR / "training_config.json").exists()

    with open(CAND_FRUIT_DIR / "label_encoder.json", "r") as f:
        le = json.load(f)
        assert le["classes"] == ["alternaria", "anthracnose", "bacterial_blight", "cercospora", "healthy"]


def test_candidate_leaf_artifacts_exist():
    """Verify all expected candidate leaf model artifacts are present in versioned dir."""
    assert (CAND_LEAF_DIR / "leaf_xgb_model.joblib").exists()
    assert (CAND_LEAF_DIR / "leaf_ridge_pipeline.joblib").exists()
    assert (CAND_LEAF_DIR / "leaf_label_encoder.json").exists()

    with open(CAND_LEAF_DIR / "leaf_label_encoder.json", "r") as f:
        le = json.load(f)
        assert le["classes"] == ["healthy_leaf", "aphid_infestation", "leaf_cutting_bee_damage"]


def test_experimental_fruit_inference_endpoint(client):
    """Test calling /api/v1/predict with experimental=True and organ=FRUIT."""
    img_bytes = create_test_image_bytes()
    response = client.post(
        "/api/v1/predict?organ=FRUIT&experimental=true",
        files={"file": ("fruit_test.jpg", img_bytes, "image/jpeg")}
    )
    assert response.status_code == 200
    data = response.json()
    assert data["status"] == "SUCCESS"
    assert "predictions" in data
    assert "xgboost" in data["predictions"]
    assert "ridge" in data["predictions"]
    assert any("EXPERIMENTAL_CANDIDATE_MODEL" in w for w in data["warnings"])


def test_experimental_leaf_inference_endpoint(client):
    """Test calling /api/v1/predict with experimental=True and organ=LEAF."""
    img_bytes = create_test_image_bytes(color=(34, 139, 34))
    response = client.post(
        "/api/v1/predict?organ=LEAF&experimental=true",
        files={"file": ("leaf_test.jpg", img_bytes, "image/jpeg")}
    )
    assert response.status_code == 200
    data = response.json()
    assert data["status"] == "SUCCESS"
    assert "predictions" in data
    assert any("EXPERIMENTAL_LEAF_TRACK" in w for w in data["warnings"])


def test_production_fruit_inference_remains_default(client):
    """Verify that default call (experimental=False) uses production model without candidate warning."""
    img_bytes = create_test_image_bytes()
    response = client.post(
        "/api/v1/predict?organ=FRUIT",
        files={"file": ("fruit_test.jpg", img_bytes, "image/jpeg")}
    )
    assert response.status_code == 200
    data = response.json()
    assert data["status"] == "SUCCESS"
    # Ensure candidate warning is NOT present on production call
    assert not any("EXPERIMENTAL_CANDIDATE_MODEL" in w for w in data.get("warnings", []))


def test_manifest_zero_leakage():
    """Verify that train, validation, and test manifests have zero group or hash overlap."""
    train_df = pd.read_csv(MANIFEST_DIR / "train_manifest.csv")
    val_df = pd.read_csv(MANIFEST_DIR / "validation_manifest.csv")
    test_df = pd.read_csv(MANIFEST_DIR / "test_manifest.csv")

    train_groups = set(train_df["capture_group_id"])
    val_groups = set(val_df["capture_group_id"])
    test_groups = set(test_df["capture_group_id"])

    assert len(train_groups.intersection(val_groups)) == 0
    assert len(train_groups.intersection(test_groups)) == 0
    assert len(val_groups.intersection(test_groups)) == 0

    train_shas = set(train_df["sha256"])
    val_shas = set(val_df["sha256"])
    test_shas = set(test_df["sha256"])

    assert len(train_shas.intersection(val_shas)) == 0
    assert len(train_shas.intersection(test_shas)) == 0
    assert len(val_shas.intersection(test_shas)) == 0


def test_production_model_hashes_strictly_unchanged():
    """Verify all 6 production model files match their baseline hashes."""
    for fname in os.listdir(PROD_MODELS_DIR):
        prod_path = PROD_MODELS_DIR / fname
        backup_path = PROD_BACKUP_DIR / fname
        if prod_path.is_file() and backup_path.is_file():
            with open(prod_path, "rb") as f:
                h_prod = hashlib.sha256(f.read()).hexdigest()
            with open(backup_path, "rb") as f:
                h_backup = hashlib.sha256(f.read()).hexdigest()
            assert h_prod == h_backup, f"Production file {fname} altered!"

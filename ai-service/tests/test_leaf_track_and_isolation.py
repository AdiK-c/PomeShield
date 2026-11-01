"""
test_leaf_track_and_isolation.py
---------------------------------
Comprehensive test suite verifying:
1. Fruit inference remains 100% unchanged on the original 5-class taxonomy.
2. Leaf inference uses strictly the separate leaf taxonomy.
3. Unsupported leaf diseases (alternaria_leaf, anthracnose_leaf, bacterial_blight_leaf, cercospora_leaf) route to review.
4. Jujube and Barberry images are completely excluded from the leaf dataset and manifests.
5. Advisory labels cannot be confused with fruit disease labels.
"""

import os
import json
import pytest
import pandas as pd
from pathlib import Path
from fastapi.testclient import TestClient
from PIL import Image
import io

from src.api.app import create_app
from src.prediction.leaf_taxonomy import (
    SUPPORTED_LEAF_CLASSES,
    UNSUPPORTED_LEAF_DISEASES,
    FRUIT_DISEASE_CLASSES,
    is_supported_leaf_class,
    is_unsupported_leaf_disease,
    is_fruit_disease_class,
    validate_leaf_diagnosis_route,
    CATEGORY_MAPPING
)

PROJECT_ROOT = Path(__file__).resolve().parent.parent.parent
LEAF_DATA_DIR = PROJECT_ROOT / "data" / "leaf_dataset"
REPORTS_DIR = PROJECT_ROOT / "reports"
FRUIT_MODELS_DIR = PROJECT_ROOT / "ai-service" / "models" / "fruit"


@pytest.fixture(scope="module")
def client():
    app = create_app()
    with TestClient(app) as test_client:
        yield test_client


def create_dummy_jpeg():
    img = Image.new("RGB", (224, 224), color=(60, 140, 60))
    buf = io.BytesIO()
    img.save(buf, format="JPEG")
    buf.seek(0)
    return buf


class TestLeafTrackAndTaxonomicIsolation:

    def test_fruit_label_encoder_remains_unchanged(self):
        """Confirm that existing fruit model taxonomy retains its exact 5 classes."""
        label_enc_path = FRUIT_MODELS_DIR / "label_encoder.json"
        assert label_enc_path.exists(), "Fruit label encoder must exist"
        with open(label_enc_path) as f:
            data = json.load(f)

        expected_fruit_classes = [
            "alternaria",
            "anthracnose",
            "bacterial_blight",
            "cercospora",
            "healthy"
        ]
        assert data["classes"] == expected_fruit_classes, (
            f"Fruit classes modified! Expected {expected_fruit_classes}, got {data['classes']}"
        )
        assert len(data["classes"]) == 5

    def test_fruit_inference_endpoint_is_unchanged(self, client):
        """Confirm that default organ='FRUIT' executes fruit model unchanged."""
        buf = create_dummy_jpeg()
        response = client.post(
            "/api/v1/predict?organ=FRUIT&lang=en",
            files={"file": ("test_fruit.jpg", buf, "image/jpeg")}
        )
        assert response.status_code == 200
        data = response.json()
        assert data["status"] == "SUCCESS"
        assert "xgboost" in data["predictions"]
        assert "ridge" in data["predictions"]
        # Validates that predicted class belongs to fruit taxonomy
        xgb_class = data["predictions"]["xgboost"]["class_name"]
        assert xgb_class in FRUIT_DISEASE_CLASSES

    def test_leaf_inference_uses_separate_leaf_taxonomy(self, client):
        """Confirm that organ='LEAF' activates dedicated leaf assessment route."""
        buf = create_dummy_jpeg()
        response = client.post(
            "/api/v1/predict?organ=LEAF&lang=en",
            files={"file": ("test_leaf.jpg", buf, "image/jpeg")}
        )
        assert response.status_code == 200
        data = response.json()
        assert data["status"] == "SUCCESS"
        assert data["decision"]["decision_status"] == "REVIEW_REQUIRED"
        assert data["decision"]["review_required"] is True
        # Check that rejection reason identifies leaf track
        rejection_str = " ".join(data["decision"]["rejection_reasons"])
        assert "Leaf assessment track active" in rejection_str
        assert "healthy_leaf" in rejection_str
        assert "aphid_infestation" in rejection_str
        assert "leaf_cutting_bee_damage" in rejection_str

    def test_unsupported_leaf_diseases_route_to_review(self):
        """Confirm that alternaria_leaf, anthracnose_leaf, bacterial_blight_leaf, cercospora_leaf route to review."""
        for unsupported_disease in UNSUPPORTED_LEAF_DISEASES:
            is_valid, msg = validate_leaf_diagnosis_route(unsupported_disease)
            assert is_valid is False, f"Expected {unsupported_disease} to be rejected for automated diagnosis"
            assert "physical expert review required" in msg or "unvalidated" in msg
            assert is_unsupported_leaf_disease(unsupported_disease) is True

    def test_fruit_labels_rejected_on_leaf_track(self):
        """Confirm that fruit disease labels cannot be assigned to leaf diagnosis."""
        for fruit_label in FRUIT_DISEASE_CLASSES:
            is_valid, msg = validate_leaf_diagnosis_route(fruit_label)
            assert is_valid is False
            assert "Cross-organ taxonomic violation" in msg

    def test_jujube_and_barberry_images_are_strictly_excluded(self):
        """Confirm that zero Jujube or Barberry files exist in data/leaf_dataset or manifests."""
        assert LEAF_DATA_DIR.exists(), "Target leaf dataset directory must exist"

        # 1. Check directory names in leaf_dataset
        subdirs = [d.name.lower() for d in LEAF_DATA_DIR.iterdir() if d.is_dir()]
        assert "jujube" not in " ".join(subdirs)
        assert "barberry" not in " ".join(subdirs)
        assert set(subdirs) == set(SUPPORTED_LEAF_CLASSES)

        # 2. Check all filenames in leaf_dataset
        for root, dirs, files in os.walk(LEAF_DATA_DIR):
            for fname in files:
                lower_fname = fname.lower()
                assert "zereshk" not in lower_fname, f"Barberry file {fname} leaked into dataset!"
                assert "annab" not in lower_fname, f"Jujube file {fname} leaked into dataset!"
                assert "barberry" not in lower_fname
                assert "jujube" not in lower_fname

        # 3. Check manifests
        for split in ["train", "val", "test"]:
            manifest_file = REPORTS_DIR / f"leaf_{split}_manifest.csv"
            assert manifest_file.exists(), f"Manifest missing: {manifest_file}"
            df = pd.read_csv(manifest_file)
            for fname in df["filename"]:
                l_fname = fname.lower()
                assert "zereshk" not in l_fname
                assert "annab" not in l_fname

    def test_total_unique_leaf_count_matches_1178(self):
        """Confirm that deduplicated leaf dataset contains exactly 1,178 unique images."""
        train_df = pd.read_csv(REPORTS_DIR / "leaf_train_manifest.csv")
        val_df = pd.read_csv(REPORTS_DIR / "leaf_val_manifest.csv")
        test_df = pd.read_csv(REPORTS_DIR / "leaf_test_manifest.csv")

        total_manifest_images = len(train_df) + len(val_df) + len(test_df)
        assert total_manifest_images == 1178, f"Expected 1178 unique images, got {total_manifest_images}"

        # Confirm zero SHA-256 overlap across splits
        train_shas = set(train_df["sha256"])
        val_shas = set(val_df["sha256"])
        test_shas = set(test_df["sha256"])
        assert len(train_shas & val_shas) == 0, "Data leakage between train and val!"
        assert len(train_shas & test_shas) == 0, "Data leakage between train and test!"
        assert len(val_shas & test_shas) == 0, "Data leakage between val and test!"

    def test_advisory_labels_distinct_from_fruit_disease_labels(self, client):
        """Confirm that leaf advisory content is distinct from fruit advisory content."""
        # 1. Healthy Leaf vs Healthy Fruit
        res_leaf_healthy = client.get("/api/v1/advisory/healthy_leaf?lang=en")
        assert res_leaf_healthy.status_code == 200
        adv_leaf = res_leaf_healthy.json()

        res_fruit_healthy = client.get("/api/v1/advisory/healthy?lang=en")
        assert res_fruit_healthy.status_code == 200
        adv_fruit = res_fruit_healthy.json()

        assert adv_leaf["disease_id"] == "healthy_leaf"
        assert adv_fruit["disease_id"] == "healthy"
        assert adv_leaf["common_name"] != adv_fruit["common_name"]
        assert "foliage" in adv_leaf["common_name"].lower() or "leaf" in adv_leaf["common_name"].lower()

        # 2. Entomological pest advisory
        res_aphid = client.get("/api/v1/advisory/aphid_infestation?lang=en")
        assert res_aphid.status_code == 200
        adv_aphid = res_aphid.json()
        assert "aphid" in adv_aphid["common_name"].lower()
        assert "Aphis punicae" in (adv_aphid.get("causal_organism") or "")

        # 3. Beneficial pollinator leaf-cutting bee advisory
        res_bee = client.get("/api/v1/advisory/leaf_cutting_bee_damage?lang=en")
        assert res_bee.status_code == 200
        adv_bee = res_bee.json()
        assert "pollinator" in adv_bee["common_name"].lower()
        # Verify that pesticide warning is present
        assert "do not spray" in adv_bee["preventive_measures"].lower()

    def test_bilingual_marathi_advisory_for_leaf_classes(self, client):
        """Confirm that verified Marathi translations exist for leaf classes."""
        for leaf_class in ["healthy_leaf", "aphid_infestation", "leaf_cutting_bee_damage"]:
            res_mr = client.get(f"/api/v1/advisory/{leaf_class}?lang=mr")
            assert res_mr.status_code == 200
            adv_mr = res_mr.json()
            assert len(adv_mr["common_name"]) > 0
            assert len(adv_mr["symptoms"]) > 0
            assert len(adv_mr["preventive_measures"]) > 0
            assert len(adv_mr["cultural_practices"]) > 0
            assert len(adv_mr["monitoring_guidance"]) > 0
            assert len(adv_mr["when_to_consult_expert"]) > 0

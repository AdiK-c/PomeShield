"""
smoke_test_leaf_integration.py
-------------------------------
End-to-end local integration smoke test for PomeShield Experimental Leaf Model.
Runs all verification cases mandated in the audit specification.
"""

import io
import sys
import json
import hashlib
from pathlib import Path

# Add ai-service to sys.path
PROJECT_ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str((PROJECT_ROOT / "ai-service").resolve()))
LEAF_DATA_DIR = Path(os.environ.get("POMESHIELD_LEAF_DATASET", PROJECT_ROOT / "data" / "leaf_dataset"))

from PIL import Image
from fastapi.testclient import TestClient

from src.api.app import create_app
from src.prediction.decision_engine import DecisionStatus
from src.prediction.leaf_taxonomy import (
    SUPPORTED_LEAF_CLASSES,
    UNSUPPORTED_LEAF_DISEASES,
    FRUIT_DISEASE_CLASSES,
    validate_leaf_diagnosis_route
)

def compute_sha256(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        while chunk := f.read(65536):
            h.update(chunk)
    return h.hexdigest()

def run_all_smoke_tests():
    app = create_app()
    with TestClient(app) as client:
        results = []

        print("=================================================================")
        print("POMESHIELD LOCAL LEAF MODEL INTEGRATION SMOKE TEST")
        print("=================================================================\n")

        # -------------------------------------------------------------
        # Test 1: Healthy Leaf Prediction (Experimental Mode)
        # -------------------------------------------------------------
        p_healthy = LEAF_DATA_DIR / "healthy_leaf" / "Salem_Anar (1).JPG"
        with open(p_healthy, "rb") as f:
            resp = client.post(
                "/api/v1/predict?organ=LEAF&lang=en&experimental=true",
                files={"file": (p_healthy.name, f.read(), "image/jpeg")}
            )
        assert resp.status_code == 200, f"Expected 200, got {resp.status_code}: {resp.text}"
        d_healthy = resp.json()
        assert d_healthy["status"] == "SUCCESS"
        assert d_healthy["decision"]["decision_status"] == DecisionStatus.PREDICTION_ACCEPTED.value
        assert d_healthy["decision"]["final_class"] == "healthy_leaf"
        assert d_healthy["decision"]["models_agreed"] is True
        assert d_healthy["decision"]["review_required"] is False
        assert d_healthy["advisory"]["disease_id"] == "healthy_leaf"
        assert any("UNCALIBRATED_SCORES" in w for w in d_healthy["warnings"])
        results.append({
            "test": "Healthy Leaf Prediction",
            "fixture": str(p_healthy),
            "status_code": resp.status_code,
            "final_class": d_healthy["decision"]["final_class"],
            "models_agreed": d_healthy["decision"]["models_agreed"],
            "decision_status": d_healthy["decision"]["decision_status"],
            "review_required": d_healthy["decision"]["review_required"],
            "passed": True
        })
        print("[PASS] 1. Healthy Leaf Prediction: ACCEPTED as 'healthy_leaf', models agreed.")

        # -------------------------------------------------------------
        # Test 2: Aphid Infestation Prediction (Experimental Mode)
        # -------------------------------------------------------------
        p_aphid = LEAF_DATA_DIR / "aphid_infestation" / "Shate_Anar (1).JPG"
        with open(p_aphid, "rb") as f:
            resp = client.post(
                "/api/v1/predict?organ=LEAF&lang=en&experimental=true",
                files={"file": (p_aphid.name, f.read(), "image/jpeg")}
            )
        assert resp.status_code == 200
        d_aphid = resp.json()
        assert d_aphid["status"] == "SUCCESS"
        assert d_aphid["decision"]["decision_status"] == DecisionStatus.PREDICTION_ACCEPTED.value
        assert d_aphid["decision"]["final_class"] == "aphid_infestation"
        assert d_aphid["decision"]["models_agreed"] is True
        assert d_aphid["decision"]["review_required"] is False
        assert d_aphid["advisory"]["disease_id"] == "aphid_infestation"
        results.append({
            "test": "Aphid Infestation Prediction",
            "fixture": str(p_aphid),
            "status_code": resp.status_code,
            "final_class": d_aphid["decision"]["final_class"],
            "models_agreed": d_aphid["decision"]["models_agreed"],
            "decision_status": d_aphid["decision"]["decision_status"],
            "review_required": d_aphid["decision"]["review_required"],
            "passed": True
        })
        print("[PASS] 2. Aphid Infestation Prediction: ACCEPTED as 'aphid_infestation', models agreed.")

        # -------------------------------------------------------------
        # Test 3: Leaf-Cutting Bee Damage Prediction (Experimental Mode)
        # -------------------------------------------------------------
        p_bee = LEAF_DATA_DIR / "leaf_cutting_bee_damage" / "Borande_Anar (1).jpg"
        with open(p_bee, "rb") as f:
            resp = client.post(
                "/api/v1/predict?organ=LEAF&lang=en&experimental=true",
                files={"file": (p_bee.name, f.read(), "image/jpeg")}
            )
        assert resp.status_code == 200
        d_bee = resp.json()
        assert d_bee["status"] == "SUCCESS"
        assert d_bee["decision"]["decision_status"] == DecisionStatus.PREDICTION_ACCEPTED.value
        assert d_bee["decision"]["final_class"] == "leaf_cutting_bee_damage"
        assert d_bee["decision"]["models_agreed"] is True
        assert d_bee["decision"]["review_required"] is False
        assert d_bee["advisory"]["disease_id"] == "leaf_cutting_bee_damage"
        results.append({
            "test": "Leaf-Cutting Bee Damage Prediction",
            "fixture": str(p_bee),
            "status_code": resp.status_code,
            "final_class": d_bee["decision"]["final_class"],
            "models_agreed": d_bee["decision"]["models_agreed"],
            "decision_status": d_bee["decision"]["decision_status"],
            "review_required": d_bee["decision"]["review_required"],
            "passed": True
        })
        print("[PASS] 3. Leaf-Cutting Bee Damage Prediction: ACCEPTED as 'leaf_cutting_bee_damage', models agreed.")

        # -------------------------------------------------------------
        # Test 4: Disagreement Routing to REVIEW_REQUIRED
        # -------------------------------------------------------------
        p_disagree = LEAF_DATA_DIR / "aphid_infestation" / "Shate_Anar (68).JPG"
        with open(p_disagree, "rb") as f:
            resp = client.post(
                "/api/v1/predict?organ=LEAF&lang=en&experimental=true",
                files={"file": (p_disagree.name, f.read(), "image/jpeg")}
            )
        assert resp.status_code == 200
        d_disagree = resp.json()
        assert d_disagree["decision"]["models_agreed"] is False
        assert d_disagree["decision"]["decision_status"] == DecisionStatus.REVIEW_REQUIRED.value
        assert d_disagree["decision"]["final_class"] == "uncertain"
        assert d_disagree["decision"]["review_required"] is True
        assert len(d_disagree["decision"]["rejection_reasons"]) > 0
        results.append({
            "test": "Ensemble Disagreement Routing",
            "fixture": str(p_disagree),
            "status_code": resp.status_code,
            "final_class": d_disagree["decision"]["final_class"],
            "models_agreed": d_disagree["decision"]["models_agreed"],
            "decision_status": d_disagree["decision"]["decision_status"],
            "review_required": d_disagree["decision"]["review_required"],
            "passed": True
        })
        print("[PASS] 4. Disagreement Routing: Safely routed to REVIEW_REQUIRED (final_class='uncertain').")

        # -------------------------------------------------------------
        # Test 5: Unsupported Foliar Leaf Disease Routing
        # -------------------------------------------------------------
        for unf in UNSUPPORTED_LEAF_DISEASES:
            is_val, msg = validate_leaf_diagnosis_route(unf)
            assert is_val is False
            assert "physical expert review required" in msg or "unvalidated" in msg
            # Check advisory exists
            adv_res = client.get(f"/api/v1/advisory/{unf}?lang=en")
            assert adv_res.status_code == 200
            adv_json = adv_res.json()
            assert "unvalidated" in adv_json["symptoms"].lower() or "unsupported" in adv_json["common_name"].lower()
        results.append({
            "test": "Unsupported Foliar Spot Rejection & Advisory",
            "fixture": str(UNSUPPORTED_LEAF_DISEASES),
            "status_code": 200,
            "final_class": "N/A",
            "models_agreed": False,
            "decision_status": "EXPERT_REVIEW_MANDATED",
            "review_required": True,
            "passed": True
        })
        print("[PASS] 5. Unsupported Foliar Diseases: All 4 diseases rejected from automated route and point to lab advisories.")

        # -------------------------------------------------------------
        # Test 6: Safe Error Handling (Corrupt, Empty, Non-Image, Oversized)
        # -------------------------------------------------------------
        # 6a. Empty file
        resp_empty = client.post("/api/v1/predict?organ=LEAF&experimental=true", files={"file": ("empty.jpg", b"", "image/jpeg")})
        assert resp_empty.status_code == 400

        # 6b. Corrupt file
        resp_corrupt = client.post("/api/v1/predict?organ=LEAF&experimental=true", files={"file": ("corrupt.jpg", b"NOT_AN_IMAGE_DATA_XYZ", "image/jpeg")})
        assert resp_corrupt.status_code == 400

        # 6c. Invalid extension
        resp_ext = client.post("/api/v1/predict?organ=LEAF&experimental=true", files={"file": ("test.pdf", b"%PDF-1.4...", "application/pdf")})
        assert resp_ext.status_code == 400

        # 6d. Oversized file (>10 MB)
        oversized_bytes = b"0" * (11 * 1024 * 1024)
        resp_large = client.post("/api/v1/predict?organ=LEAF&experimental=true", files={"file": ("huge.jpg", oversized_bytes, "image/jpeg")})
        assert resp_large.status_code == 413

        results.append({
            "test": "Safe Input Rejections (Empty, Corrupt, Ext, Oversized)",
            "fixture": "Synthetic invalid buffers",
            "status_code": "400, 400, 400, 413",
            "final_class": "N/A",
            "models_agreed": False,
            "decision_status": "REJECTED",
            "review_required": True,
            "passed": True
        })
        print("[PASS] 6. Safe Error Handling: Empty (400), Corrupt (400), Non-image (400), Oversized (413).")

        # -------------------------------------------------------------
        # Test 7: Bilingual Advisory Availability (English and Marathi)
        # -------------------------------------------------------------
        for c in SUPPORTED_LEAF_CLASSES:
            res_en = client.get(f"/api/v1/advisory/{c}?lang=en")
            assert res_en.status_code == 200
            assert len(res_en.json()["symptoms"]) > 20
            res_mr = client.get(f"/api/v1/advisory/{c}?lang=mr")
            assert res_mr.status_code == 200
            assert len(res_mr.json()["symptoms"]) > 20
        results.append({
            "test": "Bilingual Leaf Advisories (EN & MR)",
            "fixture": "JSON advisory catalog",
            "status_code": 200,
            "final_class": "N/A",
            "models_agreed": True,
            "decision_status": "VERIFIED_ADVISORY",
            "review_required": False,
            "passed": True
        })
        print("[PASS] 7. Bilingual Advisories: All 3 leaf classes have complete English and Marathi guidance.")

        # -------------------------------------------------------------
        # Test 8: Uncalibrated Score Notice & Structure
        # -------------------------------------------------------------
        assert "score_type" in d_healthy["predictions"]["xgboost"]
        assert d_healthy["predictions"]["xgboost"]["score_type"] == "uncalibrated_tree_heuristic"
        assert d_healthy["predictions"]["ridge"]["score_type"] == "linear_decision_margin"
        results.append({
            "test": "Uncalibrated Score Transparency",
            "fixture": "Prediction payload",
            "status_code": 200,
            "final_class": "N/A",
            "models_agreed": True,
            "decision_status": "TRANSPARENT_SCORES",
            "review_required": False,
            "passed": True
        })
        print("[PASS] 8. Score Transparency: Disclosed as 'uncalibrated_tree_heuristic' and 'linear_decision_margin'.")

        # -------------------------------------------------------------
        # Test 9: Existing Fruit Prediction Unchanged (organ=FRUIT)
        # -------------------------------------------------------------
        buf = io.BytesIO()
        Image.new("RGB", (224, 224), (180, 50, 50)).save(buf, format="JPEG")
        buf.seek(0)
        resp_fruit = client.post("/api/v1/predict?organ=FRUIT&lang=en", files={"file": ("test_fruit.jpg", buf.read(), "image/jpeg")})
        assert resp_fruit.status_code == 200
        d_fruit = resp_fruit.json()
        assert d_fruit["status"] == "SUCCESS"
        assert d_fruit["predictions"]["xgboost"]["class_name"] in FRUIT_DISEASE_CLASSES
        results.append({
            "test": "Fruit Model Preservation",
            "fixture": "Synthetic fruit image",
            "status_code": resp_fruit.status_code,
            "final_class": d_fruit["predictions"]["xgboost"]["class_name"],
            "models_agreed": d_fruit["decision"]["models_agreed"],
            "decision_status": d_fruit["decision"]["decision_status"],
            "review_required": d_fruit["decision"]["review_required"],
            "passed": True
        })
        print(f"[PASS] 9. Fruit Model Preservation: organ=FRUIT outputs fruit class '{d_fruit['predictions']['xgboost']['class_name']}'.")

        # -------------------------------------------------------------
        # Test 10: Default Non-Experimental Leaf Scan (Safe Fallback)
        # -------------------------------------------------------------
        with open(p_healthy, "rb") as f:
            resp_def = client.post("/api/v1/predict?organ=LEAF&lang=en", files={"file": (p_healthy.name, f.read(), "image/jpeg")})
        assert resp_def.status_code == 200
        d_def = resp_def.json()
        assert d_def["decision"]["decision_status"] == DecisionStatus.REVIEW_REQUIRED.value
        assert d_def["decision"]["review_required"] is True
        assert "pending_leaf_review" in d_def["predictions"]["xgboost"]["class_name"]
        results.append({
            "test": "Default Leaf Route Isolation (Non-Experimental)",
            "fixture": str(p_healthy),
            "status_code": resp_def.status_code,
            "final_class": d_def["decision"]["final_class"],
            "models_agreed": False,
            "decision_status": "REVIEW_REQUIRED",
            "review_required": True,
            "passed": True
        })
        print("[PASS] 10. Default Leaf Route: Without experimental flag, routes safely to review queue.")

        print("\n=================================================================")
        print("ALL 10 SMOKE TEST SCENARIOS PASSED WITH EXIT CODE 0!")
        print("=================================================================")
        return results

if __name__ == "__main__":
    run_all_smoke_tests()

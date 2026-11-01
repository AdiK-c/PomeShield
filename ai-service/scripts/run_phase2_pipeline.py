"""
run_phase2_pipeline.py
----------------------
End-to-end automated orchestrator for Phase 2:
1. Extracts downloaded archive to data/raw/
2. Standardizes class folder names
3. Runs verification and quality audit (verify_dataset.py)
4. Detects exact and near duplicates (detect_duplicates.py)
5. Generates reproducible 70/15/15 stratified splits (create_splits.py)
6. Preprocesses images to 224x224 RGB with training-only augmentation (preprocess_images.py)
7. Generates comprehensive audit report and visual charts (generate_dataset_report.py)
"""

import os
import sys
import subprocess
import shutil
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent.parent.parent
DOWNLOAD_DIR = BASE_DIR / "ai-service" / "data" / "downloads"
RAW_DIR = BASE_DIR / "ai-service" / "data" / "raw"
PROCESSED_DIR = BASE_DIR / "ai-service" / "data" / "processed"
MANIFESTS_DIR = BASE_DIR / "ai-service" / "data" / "manifests"
REPORTS_DIR = BASE_DIR / "ai-service" / "data" / "reports"
SCRIPTS_DIR = BASE_DIR / "ai-service" / "scripts"

env_unrar = os.environ.get("POMESHIELD_UNRAR_PATH")
if env_unrar:
    UNRAR_PATH = Path(env_unrar)
elif shutil.which("unrar"):
    UNRAR_PATH = Path(shutil.which("unrar"))
else:
    UNRAR_PATH = None

def extract_archive(archive_path: Path, extract_to: Path):
    print(f"\n--- [Step 1] Extracting {archive_path.name} ---")
    extract_to.mkdir(parents=True, exist_ok=True)

    if archive_path.suffix.lower() == '.rar':
        if UNRAR_PATH and UNRAR_PATH.exists():
            cmd = [str(UNRAR_PATH), "x", "-y", str(archive_path), str(extract_to)]
            res = subprocess.run(cmd, capture_output=True, text=True)
            if res.returncode == 0:
                print("[OK] UnRAR extraction succeeded.")
                return True
            else:
                print(f"[ERROR] UnRAR extraction failed: {res.stderr}")
                return False
        else:
            print(
                "[ERROR] No unrar utility found to extract .rar archive.\n"
                "Please install unrar and add it to PATH, or set the POMESHIELD_UNRAR_PATH environment variable.",
                file=sys.stderr
            )
            return False
    else:
        # Fallback to tar
        cmd = ["tar", "-xf", str(archive_path), "-C", str(extract_to)]
        res = subprocess.run(cmd, capture_output=True, text=True)
        if res.returncode == 0:
            print("[OK] Tar extraction succeeded.")
            return True
        else:
            print(f"[ERROR] Tar extraction failed: {res.stderr}")
            return False

def standardize_folders(source_extracted: Path, target_raw: Path):
    """
    Scans the extracted folder, identifies class subfolders, maps them to clean snake_case
    standardized names, and moves images into target_raw/fruit/<clean_class>/.
    """
    print("\n--- [Step 2] Standardizing Class Hierarchy ---")
    class_map = {
        'healthy': 'healthy',
        'alternaria': 'alternaria',
        'anthracnose': 'anthracnose',
        'bacterial blight': 'bacterial_blight',
        'bacterial_blight': 'bacterial_blight',
        'cercospora': 'cercospora'
    }

    found_classes = set()
    for root, dirs, files in os.walk(source_extracted):
        folder_name = Path(root).name.lower().strip()
        matched_class = None
        for key, val in class_map.items():
            if key in folder_name:
                matched_class = val
                break

        if matched_class and files:
            dest_dir = target_raw / "fruit" / matched_class
            dest_dir.mkdir(parents=True, exist_ok=True)
            for file in files:
                ext = Path(file).suffix.lower()
                if ext in {'.jpg', '.jpeg', '.png', '.webp', '.bmp'}:
                    src_file = Path(root) / file
                    dest_file = dest_dir / file
                    if not dest_file.exists():
                        shutil.copy2(src_file, dest_file)
            found_classes.add(matched_class)

    print(f"[OK] Standardized {len(found_classes)} classes in {target_raw / 'fruit'}: {found_classes}")
    return True

def run_pipeline():
    archive_file = DOWNLOAD_DIR / "Real_Field_Data_Of_Pomogranate_crop.rar"
    extracted_temp = DOWNLOAD_DIR / "extracted_temp"

    if not archive_file.exists():
        print(f"[ERROR] Archive not found at: {archive_file}")
        return False

    # 1. Extract
    if not extract_archive(archive_file, extracted_temp):
        return False

    # 2. Standardize
    standardize_folders(extracted_temp, RAW_DIR)

    # 3. Verification & Quality Check
    print("\n--- [Step 3] Running verify_dataset.py ---")
    subprocess.run([sys.executable, str(SCRIPTS_DIR / "verify_dataset.py"), "--data_dir", str(RAW_DIR / "fruit")], check=True)

    # 4. Duplicate Detection
    print("\n--- [Step 4] Running detect_duplicates.py ---")
    dup_csv = str(MANIFESTS_DIR / "duplicates_report.csv")
    subprocess.run([sys.executable, str(SCRIPTS_DIR / "detect_duplicates.py"), "--data_dir", str(RAW_DIR / "fruit"), "--output_csv", dup_csv], check=True)

    # 5. Reproducible Splits (70/15/15)
    print("\n--- [Step 5] Running create_splits.py ---")
    subprocess.run([
        sys.executable, str(SCRIPTS_DIR / "create_splits.py"),
        "--data_dir", str(RAW_DIR / "fruit"),
        "--output_dir", str(MANIFESTS_DIR),
        "--train_ratio", "0.70",
        "--val_ratio", "0.15",
        "--test_ratio", "0.15",
        "--seed", "42",
        "--organ", "FRUIT",
        "--source", "Real-Farm Pomegranate Crop Dataset"
    ], check=True)

    # 6. Preprocessing to 224x224 RGB
    print("\n--- [Step 6] Running preprocess_images.py ---")
    manifest_csv = str(MANIFESTS_DIR / "fruit_master_manifest.csv")
    subprocess.run([
        sys.executable, str(SCRIPTS_DIR / "preprocess_images.py"),
        "--manifest", manifest_csv,
        "--output_dir", str(PROCESSED_DIR),
        "--seed", "42"
    ], check=True)

    # 7. Generate Quality Report & Summary
    print("\n--- [Step 7] Running generate_dataset_report.py ---")
    subprocess.run([
        sys.executable, str(SCRIPTS_DIR / "generate_dataset_report.py"),
        "--manifest", manifest_csv,
        "--duplicates", dup_csv,
        "--output_dir", str(REPORTS_DIR)
    ], check=True)

    print("\n==================================================================")
    print("  PHASE 2 PIPELINE EXECUTION COMPLETED SUCCESSFULLY!")
    print("==================================================================")
    return True

if __name__ == "__main__":
    run_pipeline()

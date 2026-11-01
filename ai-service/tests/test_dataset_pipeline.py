"""
test_dataset_pipeline.py
------------------------
Automated tests validating dataset manifests, image integrity, split purity,
and non-leaking reproducibility for Phase 2.
"""

import os
from pathlib import Path
import pandas as pd
from PIL import Image

BASE_DIR = Path(__file__).resolve().parent.parent
MANIFEST_DIR = BASE_DIR / "data" / "manifests"
PROCESSED_DIR = BASE_DIR / "data" / "processed"
RAW_DIR = BASE_DIR / "data" / "raw"

EXPECTED_CLASSES = {'alternaria', 'anthracnose', 'bacterial_blight', 'cercospora', 'healthy'}

def test_manifest_files_exist():
    assert (MANIFEST_DIR / "fruit_master_manifest.csv").exists()
    assert (MANIFEST_DIR / "fruit_train_manifest.csv").exists()
    assert (MANIFEST_DIR / "fruit_val_manifest.csv").exists()
    assert (MANIFEST_DIR / "fruit_test_manifest.csv").exists()

def test_manifest_image_paths_exist_on_disk():
    df = pd.read_csv(MANIFEST_DIR / "fruit_master_manifest.csv")
    assert len(df) == 20
    for _, row in df.iterrows():
        path = Path(row['file_path'])
        assert path.exists(), f"Image path does not exist on disk: {path}"
        assert row['class_name'] in EXPECTED_CLASSES
        assert row['organ_type'] == 'FRUIT'

def test_zero_data_leakage_across_splits():
    train_df = pd.read_csv(MANIFEST_DIR / "fruit_train_manifest.csv")
    val_df = pd.read_csv(MANIFEST_DIR / "fruit_val_manifest.csv")
    test_df = pd.read_csv(MANIFEST_DIR / "fruit_test_manifest.csv")

    train_hashes = set(train_df['sha256'])
    val_hashes = set(val_df['sha256'])
    test_hashes = set(test_df['sha256'])

    assert len(train_hashes.intersection(val_hashes)) == 0, "Train-Val hash leakage detected!"
    assert len(train_hashes.intersection(test_hashes)) == 0, "Train-Test hash leakage detected!"
    assert len(val_hashes.intersection(test_hashes)) == 0, "Val-Test hash leakage detected!"

def test_preprocessed_images_shape_and_color_mode():
    df = pd.read_csv(MANIFEST_DIR / "fruit_master_manifest.csv")
    for _, row in df.iterrows():
        src_stem = Path(row['file_path']).stem
        cls = row['class_name']
        split = row['split']
        processed_file = PROCESSED_DIR / "fruit" / split / cls / f"{src_stem}_224.jpg"

        assert processed_file.exists(), f"Processed file missing: {processed_file}"
        with Image.open(processed_file) as img:
            assert img.size == (224, 224), f"Expected (224, 224), got {img.size}"
            assert img.mode == "RGB", f"Expected RGB mode, got {img.mode}"

def test_validation_and_test_unaugmented():
    val_dir = PROCESSED_DIR / "fruit" / "val"
    test_dir = PROCESSED_DIR / "fruit" / "test"

    val_augs = list(val_dir.rglob("*_aug_*.jpg"))
    test_augs = list(test_dir.rglob("*_aug_*.jpg"))

    assert len(val_augs) == 0, f"Found unexpected augmented images in validation set: {val_augs}"
    assert len(test_augs) == 0, f"Found unexpected augmented images in test set: {test_augs}"

def test_quality_reports_generated():
    report_json = BASE_DIR / "data" / "reports" / "dataset_quality_report.json"
    report_md = BASE_DIR / "data" / "reports" / "dataset_summary.md"
    chart_png = BASE_DIR / "data" / "reports" / "class_distribution.png"

    assert report_json.exists()
    assert report_md.exists()
    assert chart_png.exists()

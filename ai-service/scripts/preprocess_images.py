"""
preprocess_images.py
--------------------
Standardizes images into 224x224 RGB format suitable for MobileNetV2.
Applies training-only data augmentation (strictly preserving clean, untouched validation/test sets).
Part of Phase 2: Dataset Verification and Quality Auditing.
"""

import os
import argparse
from pathlib import Path
import pandas as pd
from PIL import Image, ImageEnhance
import numpy as np

TARGET_SIZE = (224, 224)

def augment_image(img: Image.Image, rng: np.random.Generator) -> list:
    """
    Generates training-only augmented variations:
    1. Horizontal flip
    2. Rotation (-15 to +15 deg)
    3. Slight brightness jitter (0.85 to 1.15)
    """
    augmented = []

    # 1. Horizontal Flip
    if rng.random() > 0.5:
        augmented.append(img.transpose(Image.Transpose.FLIP_LEFT_RIGHT))

    # 2. Random rotation
    angle = rng.uniform(-15, 15)
    rot = img.rotate(angle, resample=Image.Resampling.BILINEAR, expand=False)
    augmented.append(rot)

    # 3. Brightness adjustment
    factor = rng.uniform(0.85, 1.15)
    enhancer = ImageEnhance.Brightness(img)
    bright = enhancer.enhance(factor)
    augmented.append(bright)

    return augmented

def preprocess_images(
    manifest_csv: str,
    output_dir: str = "ai-service/data/processed",
    augment_train: bool = True,
    seed: int = 42
):
    rng = np.random.default_rng(seed)
    df = pd.read_csv(manifest_csv)
    if df.empty or 'split' not in df.columns or 'file_path' not in df.columns:
        print("[ERROR] Invalid manifest CSV format.")
        return False

    print(f"==================================================================")
    print(f"  PREPROCESSING IMAGES TO 224x224 RGB (MobileNetV2 Specification)")
    print(f"  Manifest: {manifest_csv} ({len(df)} images)")
    print(f"  Destination: {output_dir}")
    print(f"==================================================================")

    processed_count = 0
    augmented_count = 0

    for idx, row in df.iterrows():
        src_path = Path(row['file_path'])
        split = row['split']
        cls = row['class_name']
        organ = row.get('organ_type', 'fruit').lower()
        base_name = src_path.stem

        # Target directory: data/processed/{organ}/{split}/{class}/
        target_dir = Path(output_dir) / organ / split / cls
        target_dir.mkdir(parents=True, exist_ok=True)

        if not src_path.exists():
            print(f"[WARN] File missing: {src_path}")
            continue

        try:
            with Image.open(src_path) as img:
                # 1. Convert to RGB
                rgb_img = img.convert('RGB')
                # 2. Resize with Lanczos interpolation
                resized = rgb_img.resize(TARGET_SIZE, Image.Resampling.LANCZOS)

                # Save base preprocessed image
                dest_file = target_dir / f"{base_name}_224.jpg"
                resized.save(dest_file, "JPEG", quality=95)
                processed_count += 1

                # 3. Training-only augmentation
                if split == 'train' and augment_train:
                    augs = augment_image(resized, rng)
                    for i, aug_img in enumerate(augs):
                        aug_file = target_dir / f"{base_name}_aug_{i}.jpg"
                        aug_img.save(aug_file, "JPEG", quality=90)
                        augmented_count += 1

        except Exception as e:
            print(f"[ERROR] Failed to preprocess {src_path}: {e}")

    print(f"\nPreprocessing Complete:")
    print(f" - Standardized 224x224 RGB base images: {processed_count}")
    print(f" - Augmented training variations:        {augmented_count} (strictly in 'train' split)")
    print(f" - Validation & Test sets kept pure:    100% clean, unaugmented")
    return True

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Preprocess and resize images to 224x224 RGB.")
    parser.add_argument("--manifest", type=str, required=True, help="Path to manifest CSV")
    parser.add_argument("--output_dir", type=str, default="ai-service/data/processed", help="Output directory")
    parser.add_argument("--no_augment", action="store_true", help="Disable training augmentation")
    parser.add_argument("--seed", type=int, default=42)
    args = parser.parse_args()

    preprocess_images(
        manifest_csv=args.manifest,
        output_dir=args.output_dir,
        augment_train=not args.no_augment,
        seed=args.seed
    )

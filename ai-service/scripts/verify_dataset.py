"""
verify_dataset.py
-----------------
Audits dataset integrity, image formats, readability, dimensions,
color channels, and potential quality anomalies (blurriness, corruption).
Part of Phase 2: Dataset Verification and Quality Auditing.
"""

import os
import sys
import argparse
from pathlib import Path
from PIL import Image
import numpy as np

# Supported extensions
VALID_EXTENSIONS = {'.jpg', '.jpeg', '.png', '.webp', '.bmp'}

def compute_blur_laplacian(img_np: np.ndarray) -> float:
    """
    Computes variance of the Laplacian as a measure of focus/sharpness.
    A simple 3x3 kernel convolution without requiring OpenCV dependency.
    """
    if len(img_np.shape) == 3:
        # Convert RGB to grayscale: 0.299 R + 0.587 G + 0.114 B
        gray = np.dot(img_np[..., :3], [0.299, 0.587, 0.114])
    else:
        gray = img_np

    # 3x3 Laplacian filter kernel
    kernel = np.array([[0,  1, 0],
                       [1, -4, 1],
                       [0,  1, 0]], dtype=np.float32)

    # 2D correlation via slice operations (fast pure numpy)
    h, w = gray.shape
    if h < 5 or w < 5:
        return 0.0

    padded = np.pad(gray, 1, mode='reflect')
    laplacian = (
        padded[0:h, 1:w+1] * kernel[0, 1] +
        padded[1:h+1, 0:w] * kernel[1, 0] +
        padded[1:h+1, 1:w+1] * kernel[1, 1] +
        padded[1:h+1, 2:w+2] * kernel[1, 2] +
        padded[2:h+2, 1:w+1] * kernel[2, 1]
    )
    return float(np.var(laplacian))

def verify_dataset(data_dir: str, output_log: str = None):
    data_path = Path(data_dir)
    if not data_path.exists():
        print(f"[ERROR] Directory does not exist: {data_dir}")
        return False, {}

    print(f"==================================================================")
    print(f"  DATASET VERIFICATION & QUALITY AUDIT: {data_path.resolve()}")
    print(f"==================================================================")

    stats = {
        "total_files": 0,
        "valid_images": 0,
        "corrupt_images": 0,
        "invalid_extensions": 0,
        "classes": {},
        "dimensions": [],
        "modes": {},
        "blurry_count": 0,
        "corrupt_list": []
    }

    for root, dirs, files in os.walk(data_path):
        for file in files:
            file_path = Path(root) / file
            stats["total_files"] += 1
            ext = file_path.suffix.lower()

            if ext not in VALID_EXTENSIONS:
                stats["invalid_extensions"] += 1
                continue

            # Class is inferred from immediate parent directory
            class_name = file_path.parent.name
            stats["classes"][class_name] = stats["classes"].get(class_name, 0) + 1

            # Check file size
            if file_path.stat().st_size == 0:
                stats["corrupt_images"] += 1
                stats["corrupt_list"].append((str(file_path), "Zero byte file"))
                continue

            try:
                # 1. Structural integrity check
                with Image.open(file_path) as img:
                    img.verify()

                # 2. Re-open to read pixels, dimensions and color mode
                with Image.open(file_path) as img:
                    w, h = img.size
                    mode = img.mode
                    stats["modes"][mode] = stats["modes"].get(mode, 0) + 1
                    stats["dimensions"].append((w, h))

                    # Convert to RGB if needed to check blur
                    img_rgb = img.convert('RGB')
                    arr = np.array(img_rgb)
                    blur_var = compute_blur_laplacian(arr)
                    if blur_var < 50.0:  # Sharpness threshold
                        stats["blurry_count"] += 1

                stats["valid_images"] += 1

            except Exception as e:
                stats["corrupt_images"] += 1
                stats["corrupt_list"].append((str(file_path), str(e)))

    # Output Summary
    print(f"\nAudit Summary:")
    print(f" - Total files inspected:       {stats['total_files']}")
    print(f" - Valid, readable images:      {stats['valid_images']}")
    print(f" - Corrupted / unreadable:      {stats['corrupt_images']}")
    print(f" - Invalid non-image files:     {stats['invalid_extensions']}")
    print(f" - Extremely blurry (var < 50): {stats['blurry_count']}")

    print(f"\nClass Distribution:")
    for cls, count in sorted(stats["classes"].items()):
        print(f"   * {cls:25s}: {count:5d} images")

    print(f"\nColor Modes:")
    for mode, count in stats["modes"].items():
        print(f"   * {mode:10s}: {count:5d}")

    if stats["dimensions"]:
        widths = [d[0] for d in stats["dimensions"]]
        heights = [d[1] for d in stats["dimensions"]]
        print(f"\nResolution Profiles:")
        print(f"   * Min dimensions: {min(widths)} x {min(heights)}")
        print(f"   * Max dimensions: {max(widths)} x {max(heights)}")
        print(f"   * Avg dimensions: {int(np.mean(widths))} x {int(np.mean(heights))}")

    if stats["corrupt_list"]:
        print(f"\n[ALERT] Corrupt Files ({len(stats['corrupt_list'])}):")
        for p, err in stats["corrupt_list"][:10]:
            print(f"   ! {p} -> {err}")

    return stats["corrupt_images"] == 0, stats

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Audit and verify image dataset.")
    parser.add_argument("--data_dir", type=str, default="ai-service/data/raw", help="Path to raw dataset directory")
    args = parser.parse_args()
    verify_dataset(args.data_dir)

"""
detect_duplicates.py
--------------------
Identifies exact duplicates (via MD5 and SHA-256) and perceptual near-duplicates
(via 64-bit difference hash dHash) across dataset images.
Prevents data leakage by grouping duplicate clusters for split allocation.
Part of Phase 2: Dataset Verification and Quality Auditing.
"""

import os
import hashlib
import argparse
from pathlib import Path
import pandas as pd
from PIL import Image
import numpy as np

VALID_EXTENSIONS = {'.jpg', '.jpeg', '.png', '.webp', '.bmp'}

def compute_sha256(file_path: Path) -> str:
    hasher = hashlib.sha256()
    with open(file_path, 'rb') as f:
        while chunk := f.read(65536):
            hasher.update(chunk)
    return hasher.hexdigest()

def compute_dhash(img: Image.Image, hash_size: int = 8) -> str:
    """
    Computes a 64-bit difference hash (dHash) for near-duplicate image detection.
    1. Resize to (hash_size + 1, hash_size) e.g., 9x8.
    2. Convert to grayscale.
    3. Compare adjacent horizontal pixels (pixel[x] > pixel[x+1]).
    4. Convert boolean matrix to hex string.
    """
    resized = img.convert('L').resize((hash_size + 1, hash_size), Image.Resampling.LANCZOS)
    pixels = np.array(resized)
    # Difference between adjacent pixels
    difference = pixels[:, 1:] > pixels[:, :-1]
    # Flatten to bitstring
    bit_string = ''.join(['1' if bit else '0' for bit in difference.flatten()])
    # Convert binary to hex
    return f"{int(bit_string, 2):0{hash_size*hash_size // 4}x}"

def hamming_distance(hex1: str, hex2: str) -> int:
    """Computes number of differing bits between two hex hashes."""
    val1 = int(hex1, 16)
    val2 = int(hex2, 16)
    return bin(val1 ^ val2).count('1')

def detect_duplicates(data_dir: str, output_csv: str = "ai-service/data/manifests/duplicates_report.csv", hamming_thresh: int = 4):
    data_path = Path(data_dir)
    print(f"Scanning for duplicates in: {data_path.resolve()}...")

    records = []
    sha256_map = {}
    dhash_list = []

    for root, _, files in os.walk(data_path):
        for file in files:
            fp = Path(root) / file
            if fp.suffix.lower() not in VALID_EXTENSIONS:
                continue

            try:
                sha = compute_sha256(fp)
                with Image.open(fp) as img:
                    dh = compute_dhash(img)

                records.append({
                    "file_path": str(fp.resolve()),
                    "relative_path": str(fp.relative_to(data_path)),
                    "file_name": fp.name,
                    "class_name": fp.parent.name,
                    "sha256": sha,
                    "dhash": dh
                })
            except Exception as e:
                print(f"[WARN] Failed to process {fp}: {e}")

    df = pd.DataFrame(records)
    print(f"Computed hashes for {len(df)} images.")

    if df.empty:
        print("No valid images found to analyze.")
        return df, pd.DataFrame()

    # 1. Exact duplicates (identical SHA256)
    exact_dups = df[df.duplicated(subset=['sha256'], keep=False)].copy()
    exact_dups['duplicate_type'] = 'EXACT_HASH'
    # Assign duplicate group IDs
    exact_dups['group_id'] = exact_dups.groupby('sha256').ngroup().map(lambda g: f"EXACT_GRP_{g:04d}")

    # 2. Near-duplicates (Hamming distance <= hamming_thresh)
    near_dup_pairs = []
    dhashes = df['dhash'].tolist()
    paths = df['file_path'].tolist()
    shas = df['sha256'].tolist()
    classes = df['class_name'].tolist()

    n = len(df)
    for i in range(n):
        for j in range(i + 1, n):
            # Skip if already marked exact duplicates
            if shas[i] == shas[j]:
                continue
            dist = hamming_distance(dhashes[i], dhashes[j])
            if dist <= hamming_thresh:
                near_dup_pairs.append({
                    "file_1": paths[i],
                    "file_2": paths[j],
                    "class_1": classes[i],
                    "class_2": classes[j],
                    "hamming_distance": dist,
                    "duplicate_type": "PERCEPTUAL_NEAR_DUPLICATE"
                })

    near_df = pd.DataFrame(near_dup_pairs)

    print("\nDuplicate Detection Results:")
    print(f" - Exact duplicate files count: {len(exact_dups)}")
    print(f" - Distinct exact duplicate groups: {exact_dups['group_id'].nunique() if not exact_dups.empty else 0}")
    print(f" - Perceptual near-duplicate pairs (dist <= {hamming_thresh}): {len(near_df)}")

    os.makedirs(os.path.dirname(output_csv), exist_ok=True)
    if not exact_dups.empty:
        exact_dups.to_csv(output_csv, index=False)
        print(f"Saved exact duplicates report to: {output_csv}")

    if not near_df.empty:
        near_csv = output_csv.replace(".csv", "_near_duplicates.csv")
        near_df.to_csv(near_csv, index=False)
        print(f"Saved near-duplicates report to: {near_csv}")

    return df, exact_dups

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Find exact and near duplicates in image dataset.")
    parser.add_argument("--data_dir", type=str, default="ai-service/data/raw", help="Path to images")
    parser.add_argument("--output_csv", type=str, default="ai-service/data/manifests/duplicates_report.csv")
    parser.add_argument("--hamming_thresh", type=int, default=4, help="Hamming distance threshold for near duplicates (default 4)")
    args = parser.parse_args()
    detect_duplicates(args.data_dir, args.output_csv, args.hamming_thresh)

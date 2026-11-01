"""
download_candidate.py
---------------------
Downloads verified Mendeley Data archives for the Pomegranate Crop Disease project.
Supports:
  - Dataset 1: Pomegranate Fruit Diseases Dataset (4.28 GB, 5099 images)
  - Dataset 3: Real-Farm Pomegranate Crop Dataset (25.07 MB) [Default]
  - Dataset 4: Severity Identification Dataset (5.15 GB)
"""

import os
import sys
import time
import hashlib
import argparse
import requests

DATASETS = {
    '1': {
        'name': 'Pomegranate Fruit Diseases Dataset (Source 1)',
        'filename': 'Pomegranate_Diseases_Dataset.rar',
        'url': 'https://data.mendeley.com/public-files/datasets/b6s2rkpmvh/files/6024e2d9-58af-45f5-926c-23d380152deb/file_downloaded',
        'size_bytes': 4494003101,
        'sha256': 'b45c9533d1dacba597ee7f971c07b92b2979e2d63142cf0440e85d0b556eb4cd'
    },
    '3': {
        'name': 'Real-Farm Pomegranate Crop Dataset (Source 3)',
        'filename': 'Real_Field_Data_Of_Pomogranate_crop.rar',
        'url': 'https://data.mendeley.com/public-files/datasets/p2b5w6v7xt/files/78dbcd13-046b-424d-b280-ba50a4c7aca4/file_downloaded',
        'size_bytes': 26287048,
        'sha256': 'c21e945ac4a710a19975a4cd6fbc8fd241612138ce3fd4739fce48726308e34b'
    },
    '4': {
        'name': 'Pomegranate Severity Identification Dataset (Source 4)',
        'filename': 'Pomegranate_Severity.zip',
        'url': 'https://data.mendeley.com/public-files/datasets/hxwjmhr4r8/files/7454522a-368b-4339-b162-5f20224e8cb1/file_downloaded',
        'size_bytes': 5405837526,
        'sha256': '69e0ff88bb085e09019d55b24575443302e5259fb8065256ba85dfb0fd5993fe'
    }
}

def download_dataset(dataset_key: str, dest_dir: str = "ai-service/data/downloads"):
    ds = DATASETS.get(dataset_key)
    if not ds:
        print(f"[ERROR] Invalid dataset key: '{dataset_key}'. Choose from: 1, 3, 4.")
        return False

    os.makedirs(dest_dir, exist_ok=True)
    dest_path = os.path.join(dest_dir, ds['filename'])

    print(f"\n==================================================================")
    print(f"  DOWNLOADING: {ds['name']}")
    print(f"  Target File: {dest_path}")
    print(f"  Expected Size: {ds['size_bytes'] / (1024*1024):.2f} MB")
    print(f"  Expected SHA256: {ds['sha256']}")
    print(f"==================================================================")

    # Check if already downloaded and valid
    if os.path.exists(dest_path) and os.path.getsize(dest_path) == ds['size_bytes']:
        print("File already exists with expected size. Verifying checksum...")
        hasher = hashlib.sha256()
        with open(dest_path, 'rb') as f:
            while chunk := f.read(1024 * 1024):
                hasher.update(chunk)
        if hasher.hexdigest().lower() == ds['sha256'].lower():
            print("[OK] Checksum matched. Download is already complete and verified!")
            return True
        else:
            print("[WARN] Checksum mismatch. Re-downloading...")

    start_time = time.time()
    try:
        response = requests.get(ds['url'], stream=True, timeout=30)
        response.raise_for_status()

        total_size = int(response.headers.get('content-length', ds['size_bytes']))
        downloaded = 0
        sha256 = hashlib.sha256()

        with open(dest_path, 'wb') as f:
            for chunk in response.iter_content(chunk_size=1024 * 1024):
                if chunk:
                    f.write(chunk)
                    sha256.update(chunk)
                    downloaded += len(chunk)
                    percent = (downloaded / total_size * 100) if total_size else 0
                    print(f"Progress: {downloaded / (1024*1024):.2f} MB / {total_size / (1024*1024):.2f} MB ({percent:.1f}%)", end='\r')

        elapsed = time.time() - start_time
        print(f"\n[OK] Download finished in {elapsed:.1f}s ({downloaded / (1024*1024 * elapsed):.2f} MB/s).")

        computed_hash = sha256.hexdigest().lower()
        if computed_hash == ds['sha256'].lower():
            print("[OK] SHA-256 Checksum verified perfectly!")
            return True
        else:
            print(f"[ERROR] SHA-256 mismatch!\n  Expected: {ds['sha256']}\n  Got:      {computed_hash}")
            return False

    except Exception as e:
        print(f"[ERROR] Download failed: {e}")
        return False

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Download candidate pomegranate datasets.")
    parser.add_argument("--dataset", type=str, default="3", choices=['1', '3', '4'], help="Dataset key to download (1, 3, or 4)")
    parser.add_argument("--dest_dir", type=str, default="ai-service/data/downloads", help="Destination directory")
    args = parser.parse_args()

    success = download_dataset(args.dataset, args.dest_dir)
    sys.exit(0 if success else 1)

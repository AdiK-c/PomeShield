import os
import re
import sys
import hashlib
import shutil
import csv
from pathlib import Path
from collections import defaultdict
from PIL import Image
import numpy as np
try:
    from scipy.fftpack import dct
except ImportError:
    def dct(x, axis=0, norm=None):
        N = x.shape[axis]
        n = np.arange(N)
        k = n[:, None]
        cos_matrix = np.cos(np.pi * (2 * n + 1) * k / (2 * N))
        if norm == 'ortho':
            cos_matrix[0] *= 1 / np.sqrt(N)
            cos_matrix[1:] *= np.sqrt(2 / N)
        if axis == 0:
            return np.tensordot(cos_matrix, x, axes=([1], [0]))
        else:
            return np.tensordot(x, cos_matrix, axes=([1], [1]))

def compute_sha256(filepath):
    h = hashlib.sha256()
    with open(filepath, 'rb') as f:
        while chunk := f.read(65536):
            h.update(chunk)
    return h.hexdigest()

def compute_phash(img, hash_size=8, highfreq_factor=4):
    try:
        im = img.convert('L').resize((hash_size * highfreq_factor, hash_size * highfreq_factor), Image.Resampling.LANCZOS)
        pixels = np.asarray(im, dtype=np.float32)
        d1 = dct(pixels, axis=0, norm='ortho')
        d2 = dct(d1, axis=1, norm='ortho')
        dct_lowfreq = d2[:hash_size, :hash_size]
        med = np.median(dct_lowfreq)
        diff = dct_lowfreq > med
        return ''.join(f'{b:02x}' for b in np.packbits(diff.flatten()))
    except Exception as e:
        return '0' * 16

def hamming_distance(h1, h2):
    b1 = bytes.fromhex(h1)
    b2 = bytes.fromhex(h2)
    return sum(bin(x ^ y).count('1') for x, y in zip(b1, b2))

def parse_filename_group(filename):
    stem = os.path.splitext(filename)[0]
    m_double = re.match(r'^(.*?)\s*\((\d+)\)\s*\((\d+)\)$', stem)
    if m_double:
        prefix = m_double.group(1).strip()
        specimen_id = m_double.group(2)
        aug_id = m_double.group(3)
        return f"{prefix}_{specimen_id}", int(aug_id)

    m_single = re.match(r'^(.*?)\s*\((\d+)\)$', stem)
    if m_single:
        prefix = m_single.group(1).strip()
        specimen_id = m_single.group(2)
        return f"{prefix}_{specimen_id}", 0

    return stem, 0

def main():
    PROJECT_ROOT = Path(__file__).resolve().parents[1]

    target_root = Path(os.environ.get("POMESHIELD_LEAF_TARGET_DIR", PROJECT_ROOT / "data" / "leaf_dataset"))
    reports_dir = Path(os.environ.get("POMESHIELD_REPORTS_DIR", PROJECT_ROOT / "reports"))

    cli_source = sys.argv[1] if len(sys.argv) > 1 and not sys.argv[1].startswith("-") else None
    env_source = os.environ.get("POMESHIELD_LEAF_DATASET_ARCHIVE") or os.environ.get("POMESHIELD_LEAF_DATASET")

    if cli_source:
        source_path = Path(cli_source)
        if not source_path.exists():
            print(f"[ERROR] Specified command-line path does not exist: {source_path}", file=sys.stderr)
            sys.exit(1)
    elif env_source:
        source_path = Path(env_source)
        if not source_path.exists():
            print(f"[ERROR] Path specified in POMESHIELD_LEAF_DATASET does not exist: {source_path}", file=sys.stderr)
            sys.exit(1)
    else:
        candidates = [
            PROJECT_ROOT / "data" / "archive",
            Path.home() / "Downloads" / "archive",
        ]
        source_path = None
        for c in candidates:
            if c and c.exists():
                source_path = c
                break

        if source_path is None or not source_path.exists():
            checked = "\n".join(f"  - {c}" for c in candidates if c)
            print(
                f"[ERROR] Source leaf dataset directory not found.\n"
                f"Please set the POMESHIELD_LEAF_DATASET environment variable (or POMESHIELD_LEAF_DATASET_ARCHIVE),\n"
                f"or pass the directory as a CLI argument: python audit_leaf_dataset.py <path_to_archive>\n\n"
                f"Checked candidate locations:\n{checked}",
                file=sys.stderr,
            )
            sys.exit(1)

    source_root = str(source_path)
    target_root = str(target_root)
    reports_dir = str(reports_dir)

    source_resolved = Path(source_root).resolve()
    target_resolved = Path(target_root).resolve()
    if source_resolved == target_resolved:
        print(
            f"[ERROR] Source directory ({source_resolved}) and destination directory ({target_resolved}) resolve to the same path.\n"
            f"Source archive and target leaf dataset directory must be distinct to prevent self-copying or data corruption.",
            file=sys.stderr
        )
        sys.exit(1)

    os.makedirs(target_root, exist_ok=True)
    os.makedirs(reports_dir, exist_ok=True)

    folder_map = {
        '07-Pomegranate_Healthy': 'healthy_leaf',
        '08-Pomegranate_Aphis_Punicae': 'aphid_infestation',
        '09-Pomegranate_Leaf-Cutting_Bees': 'leaf_cutting_bee_damage'
    }

    records = []
    sha_map = defaultdict(list)
    corrupted_files = []

    print("Auditing source files from:", source_root)
    for folder_name, canonical_label in folder_map.items():
        folder_path = os.path.join(source_root, folder_name)
        if not os.path.exists(folder_path):
            print(f"ERROR: Missing folder {folder_path}")
            continue

        target_label_dir = os.path.join(target_root, canonical_label)
        os.makedirs(target_label_dir, exist_ok=True)

        filenames = sorted(os.listdir(folder_path))
        print(f"Folder '{folder_name}' -> canonical '{canonical_label}': {len(filenames)} files")

        for fname in filenames:
            src_file = os.path.join(folder_path, fname)
            if not os.path.isfile(src_file):
                continue

            file_size = os.path.getsize(src_file)
            sha256 = compute_sha256(src_file)

            is_valid = True
            width, height, channels, fmt = 0, 0, 0, ""
            try:
                with Image.open(src_file) as im:
                    im.verify()
                with Image.open(src_file) as im:
                    width, height = im.size
                    fmt = im.format
                    channels = len(im.getbands())
                    phash_val = compute_phash(im)
            except Exception as e:
                is_valid = False
                corrupted_files.append((src_file, str(e)))
                phash_val = "0" * 16

            group_id, aug_id = parse_filename_group(fname)

            record = {
                'source_folder': folder_name,
                'canonical_label': canonical_label,
                'filename': fname,
                'source_path': src_file,
                'file_size_bytes': file_size,
                'width': width,
                'height': height,
                'channels': channels,
                'format': fmt,
                'sha256': sha256,
                'phash': phash_val,
                'is_valid': is_valid,
                'group_id': group_id,
                'aug_id': aug_id
            }
            records.append(record)
            sha_map[sha256].append(record)

    print(f"\nTotal scanned images: {len(records)}")
    print(f"Corrupted images: {len(corrupted_files)}")

    # Check for exact duplicates
    exact_duplicates = []
    unique_sha_records = []

    for sha, items in sha_map.items():
        if len(items) > 1:
            exact_duplicates.append(items)
            # Pick canonical non-augmented filename if available
            preferred = min(items, key=lambda x: (x['aug_id'], len(x['filename'])))
            unique_sha_records.append(preferred)
        else:
            unique_sha_records.append(items[0])

    print(f"Unique SHA-256 images: {len(unique_sha_records)}")
    print(f"Exact duplicate clusters: {len(exact_duplicates)}")

    # Near duplicate check with pHash across unique images
    near_duplicates = []
    n = len(unique_sha_records)
    print(f"Computing pairwise pHash distances across {n} unique images...")
    for i in range(n):
        r1 = unique_sha_records[i]
        for j in range(i + 1, n):
            r2 = unique_sha_records[j]
            dist = hamming_distance(r1['phash'], r2['phash'])
            if dist <= 4:
                near_duplicates.append((r1, r2, dist))

    print(f"Near-duplicate pairs (Hamming distance <= 4): {len(near_duplicates)}")

    # Class counts
    class_counts = defaultdict(lambda: {'total': 0, 'unique_sha': 0, 'specimen_groups': set()})
    for r in records:
        lbl = r['canonical_label']
        class_counts[lbl]['total'] += 1

    for r in unique_sha_records:
        lbl = r['canonical_label']
        class_counts[lbl]['unique_sha'] += 1
        class_counts[lbl]['specimen_groups'].add(r['group_id'])

    # Write leaf_class_counts.csv
    counts_csv_path = os.path.join(reports_dir, 'leaf_class_counts.csv')
    with open(counts_csv_path, 'w', newline='', encoding='utf-8') as f:
        writer = csv.writer(f)
        writer.writerow(['canonical_label', 'source_folder', 'total_files', 'unique_sha256_files', 'specimen_groups'])
        for folder_name, canonical_label in folder_map.items():
            cc = class_counts[canonical_label]
            writer.writerow([canonical_label, folder_name, cc['total'], cc['unique_sha'], len(cc['specimen_groups'])])
    print(f"Saved: {counts_csv_path}")

    # Write leaf_duplicate_report.csv
    dup_csv_path = os.path.join(reports_dir, 'leaf_duplicate_report.csv')
    with open(dup_csv_path, 'w', newline='', encoding='utf-8') as f:
        writer = csv.writer(f)
        writer.writerow(['duplicate_type', 'file_1', 'label_1', 'file_2', 'label_2', 'metric', 'value', 'details'])
        for cluster in exact_duplicates:
            base = cluster[0]
            for dup in cluster[1:]:
                writer.writerow([
                    'EXACT_SHA256',
                    base['filename'], base['canonical_label'],
                    dup['filename'], dup['canonical_label'],
                    'SHA256', base['sha256'],
                    f"Identical bitwise copies in {base['source_folder']} and {dup['source_folder']}"
                ])
        for r1, r2, dist in near_duplicates:
            writer.writerow([
                'NEAR_PHASH',
                r1['filename'], r1['canonical_label'],
                r2['filename'], r2['canonical_label'],
                'HAMMING_DIST', dist,
                f"pHash1={r1['phash']}, pHash2={r2['phash']}, Group1={r1['group_id']}, Group2={r2['group_id']}"
            ])
    print(f"Saved: {dup_csv_path}")

    # Ensure target_root only contains unique images
    print("Populating data/leaf_dataset/ strictly with unique verified images...")
    # Clear and copy clean unique records
    for canonical_label in folder_map.values():
        lbl_dir = os.path.join(target_root, canonical_label)
        os.makedirs(lbl_dir, exist_ok=True)
        # remove existing files in lbl_dir
        for f in os.listdir(lbl_dir):
            fp = os.path.join(lbl_dir, f)
            if os.path.isfile(fp):
                os.remove(fp)

    for r in unique_sha_records:
        dst = os.path.join(target_root, r['canonical_label'], r['filename'])
        if os.path.abspath(r['source_path']) != os.path.abspath(dst):
            shutil.copy2(r['source_path'], dst)

    # Group-based split generation strictly on unique records
    np.random.seed(42)
    split_manifest = []

    for canonical_label in folder_map.values():
        class_records = [r for r in unique_sha_records if r['canonical_label'] == canonical_label]
        groups = defaultdict(list)
        for r in class_records:
            groups[r['group_id']].append(r)

        group_keys = sorted(list(groups.keys()))
        np.random.shuffle(group_keys)

        total_g = len(group_keys)
        n_train = int(round(total_g * 0.70))
        n_val = int(round(total_g * 0.15))
        n_test = total_g - n_train - n_val

        train_groups = set(group_keys[:n_train])
        val_groups = set(group_keys[n_train:n_train + n_val])
        test_groups = set(group_keys[n_train + n_val:])

        for gid in train_groups:
            for item in groups[gid]:
                split_manifest.append((item, 'train'))
        for gid in val_groups:
            for item in groups[gid]:
                split_manifest.append((item, 'val'))
        for gid in test_groups:
            for item in groups[gid]:
                split_manifest.append((item, 'test'))

    # Check split summary
    split_counts = defaultdict(lambda: defaultdict(int))
    for item, split in split_manifest:
        split_counts[item['canonical_label']][split] += 1

    split_summary_csv = os.path.join(reports_dir, 'leaf_split_summary.csv')
    with open(split_summary_csv, 'w', newline='', encoding='utf-8') as f:
        writer = csv.writer(f)
        writer.writerow(['canonical_label', 'train_count', 'val_count', 'test_count', 'total_count', 'train_pct', 'val_pct', 'test_pct'])
        for canonical_label in folder_map.values():
            tr = split_counts[canonical_label]['train']
            va = split_counts[canonical_label]['val']
            te = split_counts[canonical_label]['test']
            tot = tr + va + te
            writer.writerow([
                canonical_label, tr, va, te, tot,
                f"{tr/tot*100:.1f}%", f"{va/tot*100:.1f}%", f"{te/tot*100:.1f}%"
            ])
    print(f"Saved: {split_summary_csv}")

    # Write manifests
    for split_name in ['train', 'val', 'test']:
        manifest_path = os.path.join(reports_dir, f'leaf_{split_name}_manifest.csv')
        with open(manifest_path, 'w', newline='', encoding='utf-8') as f:
            writer = csv.writer(f)
            writer.writerow(['filename', 'canonical_label', 'group_id', 'width', 'height', 'sha256', 'phash'])
            for item, sp in split_manifest:
                if sp == split_name:
                    writer.writerow([
                        item['filename'], item['canonical_label'], item['group_id'],
                        item['width'], item['height'], item['sha256'], item['phash']
                    ])
        print(f"Saved: {manifest_path}")

    print("\nStrict deduplicated audit and manifests complete.")

if __name__ == '__main__':
    main()

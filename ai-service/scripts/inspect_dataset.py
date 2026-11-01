import os
import sys
import hashlib
from pathlib import Path
from collections import defaultdict
from PIL import Image

SCRIPT_DIR = Path(__file__).resolve().parent
AI_SERVICE_DIR = SCRIPT_DIR.parent
PROJECT_ROOT = AI_SERVICE_DIR.parent


def resolve_dataset_path() -> Path:
    cli_arg = sys.argv[1] if len(sys.argv) > 1 and not sys.argv[1].startswith("-") else None
    env_path = os.environ.get("POMESHIELD_FRUIT_DATASET")

    if cli_arg:
        p = Path(cli_arg)
        if not p.exists():
            print(f"[ERROR] Specified command-line path does not exist: {p}", file=sys.stderr)
            sys.exit(1)
        print(f"Using specified dataset path: {p}")
        return p

    if env_path:
        p = Path(env_path)
        if not p.exists():
            print(f"[ERROR] Path specified in POMESHIELD_FRUIT_DATASET does not exist: {p}", file=sys.stderr)
            sys.exit(1)
        print(f"Using environment dataset path: {p}")
        return p

    candidates = [
        AI_SERVICE_DIR / "data" / "downloads" / "extracted_temp" / "Real Field Data Of Pomogranate crop",
        AI_SERVICE_DIR / "data" / "raw" / "Real Field Data Of Pomogranate crop",
        PROJECT_ROOT / "data" / "fruit_dataset",
        Path.home() / "Downloads" / "Real Field Data Of Pomogranate crop" / "Real Field Data Of Pomogranate crop",
        Path.home() / "Downloads" / "Real Field Data Of Pomogranate crop",
        Path.home() / "Downloads" / "Real Field Data Of Pomegranate crop" / "Real Field Data Of Pomegranate crop",
        Path.home() / "Downloads" / "Real Field Data Of Pomegranate crop",
    ]

    for candidate in candidates:
        if candidate and candidate.exists():
            print(f"Found existing dataset path: {candidate}")
            return candidate

    checked = "\n".join(f"  - {c}" for c in candidates if c)
    print(
        f"[ERROR] Dataset directory not found.\n"
        f"Please set the POMESHIELD_FRUIT_DATASET environment variable to the dataset root,\n"
        f"or pass the directory as a command-line argument:\n"
        f"  python inspect_dataset.py /path/to/dataset\n\n"
        f"Checked candidate locations:\n{checked}",
        file=sys.stderr,
    )

    user_downloads = Path.home() / "Downloads"
    if user_downloads.exists():
        print(f"\nChecking user Downloads directory ({user_downloads}):", file=sys.stderr)
        found_any = False
        try:
            for item in user_downloads.iterdir():
                item_lower = item.name.lower()
                if any(k in item_lower for k in ["pomegranate", "pomogranate", "crop"]):
                    print(f"  Candidate folder in Downloads: {item}", file=sys.stderr)
                    found_any = True
        except Exception:
            pass
        if not found_any:
            print("  No pomegranate dataset folders found in Downloads.", file=sys.stderr)

    sys.exit(1)


def main():
    download_path = resolve_dataset_path()
    print(f"Target dataset path: {download_path}")

    print("\n--- Top-level Entries ---")
    items = list(download_path.iterdir())
    for item in sorted(items):
        if item.is_dir():
            count = len(list(item.glob("*.*")))
            print(f"  [DIR]  {item.name} ({count} files)")
        else:
            print(f"  [FILE] {item.name} ({item.stat().st_size} bytes)")

    print("\n--- Detailed Inspection Per Category ---")
    file_hashes = {}
    duplicates = []
    category_counts = defaultdict(int)
    corrupted_files = []
    image_resolutions = defaultdict(list)

    for root, dirs, files in os.walk(download_path):
        rel_root = Path(root).relative_to(download_path)
        for f in files:
            fpath = Path(root) / f
            ext = fpath.suffix.lower()
            if ext in [".jpg", ".jpeg", ".png", ".webp", ".bmp"]:
                category = rel_root.parts[0] if len(rel_root.parts) > 0 else "ROOT_LOOSE"
                category_counts[str(rel_root)] += 1

                # Check integrity and hash
                try:
                    with open(fpath, "rb") as fp:
                        content = fp.read()
                        h = hashlib.sha256(content).hexdigest()
                        if h in file_hashes:
                            duplicates.append((str(fpath), file_hashes[h]))
                        else:
                            file_hashes[h] = str(fpath)

                    with Image.open(fpath) as img:
                        img.verify()
                    with Image.open(fpath) as img:
                        w, h_dim = img.size
                        mode = img.mode
                        image_resolutions[category].append((w, h_dim, mode))
                except Exception as ex:
                    corrupted_files.append((str(fpath), str(ex)))

    print("\nFile counts per folder:")
    for k, v in sorted(category_counts.items()):
        print(f"  {k}: {v} images")

    print(f"\nTotal image files found: {sum(category_counts.values())}")
    print(f"Unique image files (by SHA256): {len(file_hashes)}")
    print(f"Duplicates detected: {len(duplicates)}")
    for d in duplicates[:10]:
        print(f"  DUP: {d[0]} == {d[1]}")
    if len(duplicates) > 10:
        print(f"  ... and {len(duplicates) - 10} more duplicates")

    print(f"\nCorrupted files: {len(corrupted_files)}")
    for c in corrupted_files:
        print(f"  CORRUPT: {c[0]} -> {c[1]}")


if __name__ == "__main__":
    main()

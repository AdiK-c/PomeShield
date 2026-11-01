import os
import sys
from pathlib import Path
from PIL import Image
import numpy as np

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
        return p

    if env_path:
        p = Path(env_path)
        if not p.exists():
            print(f"[ERROR] Path specified in POMESHIELD_FRUIT_DATASET does not exist: {p}", file=sys.stderr)
            sys.exit(1)
        return p

    candidates = [
        AI_SERVICE_DIR / "data" / "downloads" / "extracted_temp" / "Real Field Data Of Pomogranate crop",
        AI_SERVICE_DIR / "data" / "raw" / "Real Field Data Of Pomogranate crop",
        PROJECT_ROOT / "data" / "fruit_dataset",
        Path.home() / "Downloads" / "Real Field Data Of Pomogranate crop" / "Real Field Data Of Pomogranate crop",
        Path.home() / "Downloads" / "Real Field Data Of Pomogranate crop",
    ]

    for candidate in candidates:
        if candidate and candidate.exists():
            return candidate

    checked = "\n".join(f"  - {c}" for c in candidates if c)
    print(
        f"[ERROR] Fruit dataset directory not found.\n"
        f"Please set the POMESHIELD_FRUIT_DATASET environment variable to the dataset root,\n"
        f"or pass the directory as a command-line argument:\n"
        f"  python audit_all_images.py /path/to/dataset\n\n"
        f"Checked candidate locations:\n{checked}",
        file=sys.stderr,
    )
    sys.exit(1)


def main():
    dataset_path = resolve_dataset_path()
    print(f"Auditing images from: {dataset_path}")

    from tensorflow.keras.applications.mobilenet_v2 import MobileNetV2, preprocess_input, decode_predictions

    model = MobileNetV2(weights="imagenet")
    out_lines = []

    latest_data_dir = dataset_path / "Latest data"
    if latest_data_dir.exists():
        out_lines.append("=== LATEST DATA ===")
        for f in sorted(latest_data_dir.glob("*.*")):
            if f.suffix.lower() in [".jpg", ".jpeg", ".png", ".bmp", ".webp"]:
                with Image.open(f) as img:
                    rgb = img.convert("RGB").resize((224, 224))
                    x = preprocess_input(np.expand_dims(np.array(rgb, dtype=np.float32), 0))
                    preds = model.predict(x, verbose=0)
                    top3 = decode_predictions(preds, top=3)[0]
                    top_str = ", ".join([f"{name} ({prob:.2f})" for (_, name, prob) in top3])
                    out_lines.append(f"{f.name:25s} shape={img.size} -> {top_str}")

    out_lines.append("\n=== ROOT LOOSE IMAGES ===")
    root_files = [f for f in dataset_path.glob("*.*") if f.is_file() and f.suffix.lower() in [".jpg", ".jpeg", ".png", ".bmp", ".webp"]]
    for f in sorted(root_files):
        with Image.open(f) as img:
            rgb = img.convert("RGB").resize((224, 224))
            x = preprocess_input(np.expand_dims(np.array(rgb, dtype=np.float32), 0))
            preds = model.predict(x, verbose=0)
            top3 = decode_predictions(preds, top=3)[0]
            top_str = ", ".join([f"{name} ({prob:.2f})" for (_, name, prob) in top3])
            out_lines.append(f"{f.name:35s} shape={img.size} -> {top_str}")

    reports_dir = AI_SERVICE_DIR / "data" / "reports"
    reports_dir.mkdir(parents=True, exist_ok=True)
    report_file = reports_dir / "dataset_audit.txt"

    with open(report_file, "w", encoding="utf-8") as fp:
        fp.write("\n".join(out_lines))

    print(f"Audit written to {report_file}")


if __name__ == "__main__":
    main()

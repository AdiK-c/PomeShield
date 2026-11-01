import os
import sys
import json
from pathlib import Path

SCRIPT_DIR = Path(__file__).resolve().parent
AI_SERVICE_DIR = SCRIPT_DIR.parent
PROJECT_ROOT = AI_SERVICE_DIR.parent

if str(AI_SERVICE_DIR) not in sys.path:
    sys.path.insert(0, str(AI_SERVICE_DIR))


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
        f"  python eval_baseline_on_all.py /path/to/dataset\n\n"
        f"Checked candidate locations:\n{checked}",
        file=sys.stderr,
    )
    sys.exit(1)


def main():
    dataset_path = resolve_dataset_path()
    print(f"Evaluating baseline models on dataset: {dataset_path}")

    from src.prediction.inference_service import PomegranatePredictor

    predictor = PomegranatePredictor()
    folders = ["Alternaria", "Anthracnose", "Bacterial_Blight", "Cercospora", "Healthy"]

    results = []
    correct_xgb = 0
    correct_ridge = 0
    total = 0
    lines = []
    lines.append("=== Baseline Model Evaluation on Labeled Images ===")

    missing_folders = []
    evaluated_folders = []
    class_counts = {}

    for folder in folders:
        folder_dir = dataset_path / folder
        if not folder_dir.exists():
            missing_folders.append(folder)
            continue
        target_class = folder.lower()
        files = [f for f in sorted(folder_dir.glob("*.*")) if f.suffix.lower() in [".jpg", ".jpeg", ".png", ".bmp", ".webp"]]
        if not files:
            missing_folders.append(folder)
            continue

        evaluated_folders.append(folder)
        class_counts[target_class] = len(files)

        for f in files:
            res = predictor.predict(f, include_gradcam=False)
            xgb_pred = res["decision"]["xgb_prediction"]
            xgb_conf = res["decision"]["xgb_confidence"]
            ridge_pred = res["decision"]["ridge_prediction"]
            ridge_gap = res["decision"]["ridge_margin_gap"]
            status = res["decision"]["decision_status"]
            agreed = res["decision"]["models_agreed"]

            xgb_match = (xgb_pred == target_class)
            ridge_match = (ridge_pred == target_class)
            if xgb_match:
                correct_xgb += 1
            if ridge_match:
                correct_ridge += 1
            total += 1

            row = {
                "folder": folder,
                "filename": f.name,
                "true_label": target_class,
                "xgb_pred": xgb_pred,
                "xgb_conf": float(xgb_conf) if xgb_conf is not None else 0.0,
                "xgb_ok": xgb_match,
                "ridge_pred": ridge_pred,
                "ridge_gap": float(ridge_gap) if ridge_gap is not None else 0.0,
                "ridge_ok": ridge_match,
                "agreed": agreed,
                "status": status,
            }
            results.append(row)

            xgb_str = "MATCH" if xgb_match else "FAIL "
            ridge_str = "MATCH" if ridge_match else "FAIL "
            lines.append(
                f"[{folder:16s}] {f.name:25s} | XGB: {xgb_pred:16s} ({xgb_conf:.1%}) [{xgb_str}] | "
                f"Ridge: {ridge_pred:16s} (gap {ridge_gap:.2f}) [{ridge_str}] | Status: {status}"
            )

    if missing_folders:
        notice_line = f"Missing/Empty Classes ({len(missing_folders)}): {', '.join(missing_folders)}"
        lines.append(f"\n[WARNING] {notice_line}")
        lines.append(f"Incomplete Dataset Notice: Evaluation covers {len(evaluated_folders)}/{len(folders)} classes.")
        print(f"[WARNING] {notice_line}", file=sys.stderr)

    if total == 0:
        print("[WARNING] No evaluation images found in the target dataset folders.")
        return

    lines.append("\n==========================================")
    lines.append(f"Total Evaluated: {total}")
    lines.append(f"Evaluated Classes ({len(evaluated_folders)}/{len(folders)}): {', '.join(evaluated_folders)}")
    lines.append(f"XGBoost Baseline Accuracy: {correct_xgb}/{total} ({correct_xgb / total:.1%})")
    lines.append(f"Ridge Baseline Accuracy:   {correct_ridge}/{total} ({correct_ridge / total:.1%})")
    lines.append("==========================================")

    out_text = "\n".join(lines)
    reports_dir = AI_SERVICE_DIR / "data" / "reports"
    reports_dir.mkdir(parents=True, exist_ok=True)

    report_txt = reports_dir / "baseline_evaluation_report.txt"
    report_json = reports_dir / "baseline_evaluation_report.json"

    with open(report_txt, "w", encoding="utf-8") as fp:
        fp.write(out_text)

    with open(report_json, "w", encoding="utf-8") as fp:
        json.dump(
            {
                "total": total,
                "correct_xgb": correct_xgb,
                "xgb_accuracy": correct_xgb / total,
                "correct_ridge": correct_ridge,
                "ridge_accuracy": correct_ridge / total,
                "evaluated_classes": evaluated_folders,
                "missing_classes": missing_folders,
                "is_complete_evaluation": len(missing_folders) == 0,
                "results": results,
            },
            fp,
            indent=2,
        )

    print(f"Saved reports to {report_txt} and {report_json}", flush=True)


if __name__ == "__main__":
    main()

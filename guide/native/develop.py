"""Select independent Codex work without modifying or relaxing the acceptance ledger."""
import argparse
import csv
import importlib.util
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parent
spec = importlib.util.spec_from_file_location("native_acceptance", ROOT / "queue.py")
queue = importlib.util.module_from_spec(spec)
spec.loader.exec_module(queue)
FIELDS = ["id", "state", "build", "check", "remaining"]


def external(row):
    return row["evidence"] in {"DEVICE", "PLAY"} or row["id"].endswith(".30") or row["id"] == "N050.23"


def read_progress(path, rows):
    progress = {}
    with path.open(encoding="utf-8", newline="") as source:
        reader = csv.DictReader(source, strict=True)
        if reader.fieldnames != FIELDS:
            raise ValueError("Expected " + ",".join(FIELDS))
        for row in reader:
            if None in row or not all(v and queue.meaningful(v.strip()) for v in row.values()):
                raise ValueError(f"Missing development evidence near line {reader.line_num}")
            key, state = row["id"], row["state"]
            if key in progress or key not in rows or rows[key]["owner"] != "Codex":
                raise ValueError(f"Duplicate or unowned pocket {key}")
            if state not in {"checked", "partial", "waiting"} or not re.fullmatch("[0-9a-f]{8,40}", row["build"]):
                raise ValueError(f"Invalid state or revision for {key}")
            if external(rows[key]) and state == "checked":
                raise ValueError(f"{key} requires a separate review")
            progress[key] = state
    return progress


def candidates(rows, reviewed, progress):
    # Only the first unworked software step per phase. Actual API availability
    # still needs checking before choosing between independent phase fronts.
    offered = set()
    for key in sorted(rows):
        row = rows[key]
        if key in reviewed or key in progress or row["owner"] != "Codex" or external(row):
            continue
        if key[:4] not in offered:
            offered.add(key[:4])
            yield key


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--all", action="store_true", help="include phases beyond the first mission")
    args = parser.parse_args()
    plan = queue.load_plan(ROOT / "pockets.csv")
    reviewed = queue.load_reviewed(ROOT / "ledger", plan)
    with (ROOT / "pockets.csv").open(encoding="utf-8", newline="") as source:
        rows = {r["id"]: r for r in csv.DictReader(source)}
    progress = read_progress(ROOT / "development.csv", rows)
    print("Provisional Codex options. Check real inputs before starting. No acceptance credit.")
    for key in candidates(rows, reviewed, progress):
        if args.all or key[:4] <= "N050":
            missing = [p for p in plan[key].requires if p not in reviewed]
            note = f"  [review awaits {', '.join(missing)}]" if missing else ""
            print(key, rows[key]["title"] + note)


if __name__ == "__main__":
    main()

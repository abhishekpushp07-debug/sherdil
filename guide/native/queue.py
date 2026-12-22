"""Read the native implementation plan and reviewed ledger to report readiness."""

import argparse
from collections import Counter
import csv
from graphlib import CycleError, TopologicalSorter
from pathlib import Path
import re
import sys
from typing import NamedTuple


OWNERS = ("Codex", "Claude")
PHASE_COUNT = 150
POCKET_COUNT = 30
HEADER = ("id", "owner", "phase", "requires", "mode", "evidence", "title", "action", "check")
MODES = {"MAX", "STD"}
PROOFS = {"TEST", "RUN", "SEE", "WATCH", "HEAR", "DEVICE", "PLAY"}
LEDGER_FIELDS = {"Build", "Check", "Result", "Reviewer", "Review"}
PLACEHOLDER = re.compile(r"^(?:todo|tbd|pending|placeholder|example|n/?a|none|unknown|head)\b", re.I)


class Pocket(NamedTuple):
    owner: str
    phase: str
    requires: tuple[str, ...]
    title: str


def meaningful(value: str) -> bool:
    return any(char.isalnum() for char in value) and not PLACEHOLDER.match(value)


def load_plan(path: Path) -> dict[str, Pocket]:
    expected = {
        f"N{phase:03}.{pocket:02}"
        for phase in range(1, PHASE_COUNT + 1)
        for pocket in range(1, POCKET_COUNT + 1)
    }
    pockets = {}
    phases = {}
    with path.open(encoding="utf-8", newline="") as stream:
        reader = csv.DictReader(stream, strict=True)
        if tuple(reader.fieldnames or ()) != HEADER:
            raise ValueError("pockets.csv header must be " + ",".join(HEADER))
        for raw in reader:
            if None in raw or any(value is None for value in raw.values()):
                raise ValueError(f"Wrong number of fields on CSV line {reader.line_num}")
            row = {key: value.strip() for key, value in raw.items()}
            pocket_id = row["id"]
            if pocket_id not in expected:
                raise ValueError(f"Unknown implementation pocket {pocket_id!r}")
            if pocket_id in pockets:
                raise ValueError(f"Duplicate pocket {pocket_id}")
            owner, phase = row["owner"], row["phase"]
            if owner not in OWNERS:
                raise ValueError(f"Invalid owner for {pocket_id}: {owner!r}")
            if row["mode"] not in MODES or row["evidence"] not in PROOFS:
                raise ValueError(f"Invalid mode or evidence type for {pocket_id}")
            if not all(meaningful(row[key]) for key in ("phase", "title", "action", "check")):
                raise ValueError(f"Missing or placeholder plan text for {pocket_id}")
            phase_id = pocket_id[:4]
            if phases.setdefault(phase_id, (owner, phase)) != (owner, phase):
                raise ValueError(f"Inconsistent owner or phase title for {pocket_id}")
            requires = tuple(row["requires"].split())
            if len(requires) != len(set(requires)):
                raise ValueError(f"duplicate dependency for {pocket_id}")
            number = int(pocket_id[5:])
            if number == 1:
                if any(req not in expected or not req.endswith(".30") for req in requires):
                    raise ValueError(f"{pocket_id} may only require existing phase gates")
            elif requires != (f"{phase_id}.{number - 1:02}",):
                raise ValueError(f"{pocket_id} must require only its previous pocket")
            pockets[pocket_id] = Pocket(owner, phase, requires, row["title"])

    if pockets.keys() != expected:
        missing = min(expected - pockets.keys())
        raise ValueError(f"Expected 4500 implementation pockets, found {len(pockets)}. First missing: {missing}")
    counts = Counter(owner for owner, _ in phases.values())
    if counts != {owner: PHASE_COUNT // 2 for owner in OWNERS}:
        raise ValueError("Each owner must have 75 complete phases and 2250 pockets")
    owner_gate = "N050.30"
    gated = {owner_gate}
    try:
        graph = TopologicalSorter({key: pocket.requires for key, pocket in pockets.items()})
        for key in graph.static_order():
            # All prerequisites must pass, so one gated ancestor is sufficient.
            if not gated.isdisjoint(pockets[key].requires):
                gated.add(key)
            elif key > owner_gate:
                raise ValueError(f"{key} must depend directly or indirectly on {owner_gate}")
    except CycleError as exc:
        cycle = exc.args[1]
        raise ValueError(f"Dependency cycle near {cycle[0]} and {cycle[1]}") from None
    return pockets


def check_review(path: Path) -> None:
    fields = {}
    required = LEDGER_FIELDS
    if path.stem == "N050.23":
        required = required | {"Decision", "OwnerEvidence"}
    for line in path.read_text(encoding="utf-8").splitlines():
        if not line.strip():
            continue
        key, _, value = line.partition(":")
        if key not in required:
            raise ValueError(f"{path.name}: unknown ledger field {key!r}")
        if key in fields:
            raise ValueError(f"{path.name}: duplicate field {key}")
        fields[key] = value.strip()
    missing = required - fields.keys()
    if missing:
        raise ValueError(f"{path.name}: missing ledger fields {', '.join(sorted(missing))}")
    for key, value in fields.items():
        if not meaningful(value):
            raise ValueError(f"{path.name}: empty or placeholder {key}")
    if path.stem == "N050.23" and fields["Decision"].casefold() != "haan":
        raise ValueError("Expansion locked until the owner accepts this build")
    if fields["Result"] != "PASS":
        raise ValueError(f"{path.name}: Result must be PASS")
    if fields["Review"].casefold() in {fields["Build"].casefold(), fields["Check"].casefold()}:
        raise ValueError(f"{path.name}: review must cite a separate review record")


def load_reviewed(directory: Path, pockets: dict[str, Pocket]) -> set[str]:
    if directory.exists() and not directory.is_dir():
        raise ValueError("ledger must be a directory")
    reviewed = set()
    for record in sorted(directory.rglob("*.md")):
        parts = record.relative_to(directory).parts
        pocket_id = record.stem
        if len(parts) != 2 or pocket_id not in pockets:
            raise ValueError(f"Unexpected ledger path {'/'.join(parts)}")
        if parts[0] != pockets[pocket_id].owner:
            raise ValueError(f"Wrong owner for ledger entry {pocket_id}")
        if pocket_id in reviewed:
            raise ValueError(f"Duplicate ledger entry for {pocket_id}")
        check_review(record)
        reviewed.add(pocket_id)
    for pocket_id in sorted(reviewed):
        missing = set(pockets[pocket_id].requires) - reviewed
        if missing:
            raise ValueError(f"Ledger out of order for {pocket_id}: missing {', '.join(sorted(missing))}")
    return reviewed


def ready_by_owner(pockets: dict[str, Pocket], reviewed: set[str]) -> dict[str, str]:
    available = {}
    for pocket_id in sorted(pockets.keys() - reviewed):
        pocket = pockets[pocket_id]
        if pocket.owner not in available and all(req in reviewed for req in pocket.requires):
            available[pocket.owner] = pocket_id
    return available


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--all", action="store_true", help="also show all eligible phase fronts")
    args = parser.parse_args()
    folder = Path(__file__).resolve().parent
    try:
        pockets = load_plan(folder / "pockets.csv")
        reviewed = load_reviewed(folder / "ledger", pockets)
    except (OSError, ValueError, csv.Error) as exc:
        print(f"Queue invalid: {exc}", file=sys.stderr)
        return 2
    available = ready_by_owner(pockets, reviewed)
    counts = Counter(pockets[key].owner for key in reviewed)
    for owner in OWNERS:
        marker = f"{owner} [{counts[owner]}/{PHASE_COUNT * POCKET_COUNT // 2} reviewed]"
        if (pocket_id := available.get(owner)):
            print(f"{marker}: {pocket_id} {pockets[pocket_id].title}")
        else:
            print(f"{marker}: {'complete' if counts[owner] == 2250 else 'waiting for a reviewed prerequisite'}")
    if args.all:
        for key in sorted(pockets.keys() - reviewed):
            card = pockets[key]
            if all(dep in reviewed for dep in card.requires):
                print(f"{card.owner} {key} {card.title}")
    return 0


if __name__ == "__main__":
    sys.exit(main())

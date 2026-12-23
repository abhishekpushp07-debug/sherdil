#!/usr/bin/env python3
"""Reads evidence/Claude/status/N0xx.csv (pocket,state,commit,waits_for) and writes fleet/STATUS.md.

States: proved  = built, its check broken on purpose, accepted by a reviewer who did not write it
        built   = its check passes, but nobody else has broken or reviewed it yet
        waits   = done as far as a machine can go; waits_for names the person, the phone or the pocket
        open    = not built, or rejected
A state is a report of the machine that owns the phase. It is not an entry in the ledger."""
import csv, pathlib, re, subprocess, sys

root = pathlib.Path(__file__).resolve().parents[1]
STATES = ["proved", "built", "waits", "open"]
faults, table, waiting = [], [], []
for file in sorted((root / "evidence/Claude/status").glob("N*.csv")):
    phase = file.stem
    title = (root / f"phases/{phase}.md").read_text(encoding="utf-8").splitlines()[0].split("·")[-1].strip()
    rows = list(csv.DictReader(file.open(encoding="utf-8")))
    if [r["pocket"] for r in rows] != [f"{phase}.{n:02}" for n in range(1, 31)]:
        faults.append(f"{phase}: the pockets are not .01 to .30 in order")
    for r in rows:
        name = r["pocket"]
        if r["state"] not in STATES:
            faults.append(f"{name}: unknown state {r['state']}")
        if r["state"] == "waits" and not r["waits_for"]:
            faults.append(f"{name}: does not say what it waits for")
        if r["state"] in ("proved", "built"):
            known = re.fullmatch(r"[0-9a-f]{8,40}", r["commit"]) and not subprocess.run(
                ["git", "merge-base", "--is-ancestor", r["commit"], "HEAD"], cwd=root, capture_output=True).returncode
            if not known:
                faults.append(f"{name}: commit {r['commit'] or 'missing'} is not part of this branch")
        if r["state"] == "waits":
            waiting.append(f"| {name} | {r['waits_for']} |")
    table.append([phase, title] + [sum(r["state"] == s for r in rows) for s in STATES])

print("\n".join(faults) or "No faults")
total = [sum(row[i] for row in table) for i in range(2, 6)]
print(f"Phases: {len(table)}. " + ", ".join(f"{s}: {n}" for s, n in zip(STATES, total)))
if faults:
    sys.exit(1)
lines = ["# Where every phase stands", "", "Written by `python3 -B guide/native/fleet/status.py` from the table that each machine keeps. What the words mean stands at the top of that script.", "",
         "| Phase | Proved | Built | Waits | Open |", "|---|---|---|---|---|"]
lines += [f"| {p} {t} | {a} | {b} | {c} | {d} |" for p, t, a, b, c, d in table]
lines += [f"| **Together** | **{total[0]}** | **{total[1]}** | **{total[2]}** | **{total[3]}** |", "", "## What waits, and for whom", "", "| Pocket | Waits for |", "|---|---|", *waiting, ""]
(root / "fleet/STATUS.md").write_text("\n".join(lines), encoding="utf-8")

# Sherdil · 2,400 accepted pockets

This is the December 22, 2026 offline build for the 20-mission campaign and Endless mode. The technical checks below establish a development milestone. The [80 quality criteria](QUALITY.md) still need device and independent review evidence. No release score has been awarded.

| Build detail | Value |
|---|---|
| Source revision | `d27a0edde99055f2192583b3a29c1e8ea97130e0` |
| Branch | `codex/sherdil` |
| Single-file output | `out/sherdil.html` |
| SHA-256 | `3016d2c72a11ba7e23134b13f30bfea0f719b0f32db7817d445de510bf7e7f49` |
| Check environment | Linux, Node.js, Chromium with software WebGL 2 and a separate WebGL-disabled run |

The [subsequent integrated review](review/2400/README.md) records a complete offline mission, recovery after two WebGL interruptions, a clean reproduction of the HTML and the supporting evidence for all 80 criteria.

## What was counted

| Source | Count | Basis |
|---|---:|---|
| Original specification slots | 1,991 | Checked P entries numbered 01 through 25 in each phase |
| Additional specification slots | 132 | Checked P entries above 25 |
| Valley work | 277 | Distinct V identifiers in the branch history |
| **Total** | **2,400** | **One entry per identifier** |

The 23 conditional P008 tasks skipped by P007.24 are excluded. Two commits share V006.17 and count once. The count includes implementation, tests, verification and documentation specified by individual tasks. There are still open entries in the original 2,500-slot plan. See [Valley evidence](VALLEY.md) for the 3D work.

The following read-only commands reproduce the counts in a full clone.

```sh
rev=d27a0edde99055f2192583b3a29c1e8ea97130e0
git grep -h '^- \[x\] P' "$rev" -- 'specs/P*/tasks.md' |
  grep -v 'skipped by P007.24' | cut -d' ' -f3 | sort -u |
  awk -F. '{if ($2<=25) a++; else b++} END{print a,b,a+b}'
git log --format='%s' --grep='^V[0-9][0-9][0-9][.]' "$rev" |
  cut -d: -f1 | sort -u | wc -l
```

## Integrated checks

- All 100 phase files passed the specification checker. The TypeScript and architecture checks passed.
- The final focused suite passed 83 tests for briefing, camera, terrain contact, companions, bird motion, bridge decks, powder and tread. The separate seed 1999 replay matched the recorded fingerprints of all 20 missions.
- A 360 × 640 Chromium run opened the first briefing from a prepared home profile, switched to the map with M, tapped back to an identical resting frame and deployed into the valley. The animation stopped submitting draws after the move. With WebGL disabled, the map stayed usable and Enter deployed into the overhead view. Both runs disabled the network after the initial HTML load. Neither test covers a full campaign on a phone.
- At the earlier campaign balance checkpoint, 1,999 tests passed and the independent replay check passed. The first sweep finished in 148.5 seconds. A concurrent rendering workload extended the repeat to 307.9 seconds with the same results. See [the balance tables](BALANCE.md).

## Review still needed

The hero is a rigged, masked, procedural character. The world combines three-dimensional terrain, moving weather and animated characters with a distant panorama. The story includes illustrated stills. The evidence does not establish photorealism, physical handset speed, battery life, reviewer scores or store readiness. See [the device procedure](DEVICE.md).

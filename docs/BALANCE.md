# Balance report

Run `npm run sweep` at a balance phase gate or before release. The sweep plays
all 20 campaign missions with fixed seeds and skips Endless. The recruitment-first
pilot runs ten seeds per mission by default. The weapons-first pilot runs fewer
seeds to show how a different play style affects the results.

- `npm run sweep -- --second 0` runs only the recruitment-first pilot.
- `npm run sweep -- --verify --seeds 1 --second 0` checks that parallel and
  serial results agree. Use this for a quick implementation check and use ten
  seeds for the balance decision.

## Table columns

| Column | Meaning |
|---|---|
| ID and Mission | Campaign mission number and name. |
| Wins | Victories over seeds run. |
| Seconds | Median elapsed seconds per run, including losses. |
| Kills | Median enemies defeated per run. |
| Level | Median final level. |
| Pace | Median levels gained per minute, computed for each run as (level − 1) × 60 ÷ seconds. A zero-second run has pace zero. |
| Δ Wins | Change in the number of wins since the saved table. |
| Δ Time and Δ Pace | Signed percentage changes since the saved table. A missing row or a zero previous value has no percentage comparison. |

Medians use the upper middle value when the number of runs is even. The pilot
spread subtracts recruitment-first from weapons-first, with win share shown in
percentage points and elapsed time in seconds. An asterisk marks a win-share
gap greater than 30 percentage points.

## Failures and the baseline

Only the recruitment-first pilot applies the three balance rules.

1. A mission fails if fewer than 30% of runs are wins. Three wins in ten pass.
2. Median elapsed time fails if it moves more than 25% in either direction
   compared with the saved row.
3. Median level pace fails if it moves more than 20% in either direction
   compared with the saved row.

Time and pace comparisons require the same seed count and a positive saved
value for that metric. Threshold checks use the unrounded values. On failure,
read the mission ID and old and new values, inspect the affected mission or
balance change, and rerun with ten seeds to evaluate it. A single-seed loss
is a diagnostic result. The bot measures which missions these pilots can win.
Assess fairness and enjoyment in human playtests.

After the owner accepts an intended change and the sweep passes, run
`npm run sweep -- --save` to update `tools/sweep-last.json`. Normal sweeps leave
that file alone. Reserve `--force-save`, which writes even when balance rules
fail, for the recorded first-baseline procedure.

Run `node tools/card-odds.ts 10` to inspect the chance that each eligible card
appears in an offer at the start and after four and ten picks.

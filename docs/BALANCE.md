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

## First baseline · 22 December 2026

The first full run took 148.5 seconds on a four-CPU builder using three workers.
Each mission used seeds 1999–2008 with the recruitment-first pilot and
1999–2002 with weapons first. All 20 passed the win threshold. Missions 4
and 19 lost their single seed 1999 checks, then won 7 and 8 of 10 respectively.
The final mission had the fewest wins at 5 of 10. No gameplay values changed.

The repeat took 307.9 seconds. All 20 saved rows had zero changes in wins,
time and pace. Both sets of pilot results and the spread matched. The repeat
exceeded the three-minute performance target during concurrent rendering and
other checks. Compare times on an idle machine before drawing device conclusions.

```text
ID Mission           Wins  Seconds  Kills  Level    Pace
 1 Chowki Bachao    10/10      180    395     11    3.33
 2 Rasad Pahuchao   10/10    235.1    805     15    3.57
 3 Bunker Todo      10/10    183.8    382     12    3.68
 4 Saathi Ko Bachao  7/10    186.5    379     11    3.16
 5 Raat Ka Hamla    10/10      240    746     16    3.75
 6 Pul Par Kabza     8/10      210    492     14    3.71
 7 Top Wala Morcha  10/10      240    671     15    3.50
 8 Barf Ka Toofan   10/10      300   1217     20    3.80
 9 Aakhri Chadhai   10/10      362    527     13    2.01
10 Sher Choti        7/10    260.5    925     18    3.81
11 Sarhad Paar      10/10      240   1019     19    4.50
12 Raat Ki Rasad    10/10      273    873     16    3.39
13 Chaar Adde       10/10    239.2    692     15    3.76
14 Do Saathi        10/10    528.4   1176     19    2.31
15 Andheri Ghaati   10/10      270   1010     19    4.00
16 Aakhri Pul        6/10      270    552     15    3.33
17 Top Ka Jawab     10/10    206.8    585     15    4.16
18 Safed Andhera     9/10      300   1345     21    4.00
19 Kathin Chadhai    8/10    432.1    753     16    2.02
20 Sargana Ka Adda   5/10    325.5   1479     21    3.77
```

The verification mode is read-only. Its exit status reports agreement
between serial and worker results. An ordinary run checks the balance rules.

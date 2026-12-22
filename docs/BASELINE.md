# Sherdil development baseline

Measured on 2026-12-21 with Node.js v24.22.3 in the Linux cloud workspace. Each duration is elapsed wall time from `time -p`.

| Command | Seconds | Result |
| --- | ---: | --- |
| `npm run typecheck` | 0.69 | pass |
| `npm test` | 6.78 | pass, 153 tests |
| `npm run test:golden` | 14.11 | pass, 20 mission fingerprints |
| `npm run test:server` | 14.50 | pass, 5 tests |
| `npm run build` | 0.50 | pass, 1436 KB |

The test database runs in memory without a network connection or an account.

Chromium drew the opening tribute from the legacy path `out/sher-choti.html` over local HTTP. The offline file is byte-identical to `out/sherdil.html`.

AGENTS.md preloaded **no** on 2026-12-21. The session began in `/workspace` and the nested repository rules required a manual read.

Skills verified by `node tools/skills-check.ts` are cheap-tests, izzat-check, lean-context and pocket-runner.

## Rule timings on 2026-12-22

Node v24.22.3, AMD EPYC 7763 64-Core Processor, 5 logical cores

Results from different machines cannot be compared directly.

| Mission | Seconds | Mean ms | p99 ms | Peak enemies | Peak shots | Last 60 s p99 ms | Health |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| 1 | 180 | 0.026 | 0.188 | 36 | 15 | — | Normal |
| 8 | 300 | 0.133 | 0.570 | 64 | 17 | — | Normal |
| 18 | 300 | 0.155 | 0.666 | 67 | 19 | — | Kept alive |
| 20 | 420 | 0.118 | 0.455 | 72 | 26 | — | Kept alive |
| Endless (21) | 600 | 0.099 | 0.452 | 81 | 26 | 0.465 | Kept alive |

These timings cover the game rules only. Drawing, sound, bot decisions, upgrades and the first 90 warm-up ticks are excluded. Each row reports the run with the middle p99 of three attempts, including its mean and peak counts. The p99 is the time at or below which 99% of measured steps finished.

Mission 18 has both night and blizzard. Missions 18 and 20 used `--alive` to keep the soldier alive by refilling health before each step.

Endless also used `--alive`. Its final-minute p99 covers only the last 1,800 of the 18,000 measured ticks to show late crowd cost. The other rows predate this metric.

The simulation budget requires a whole-run p99 below 4 ms. With `--check`, a result of 4 ms or higher prints `OVER` and sets exit code 1.

## Cold start

On 2026-12-22 the offline P018 build at `f8de046` ran in Chromium 156.0.8078.79 on Linux x86-64 in the cloud workspace. Five fresh private contexts at 360 × 640 received the built HTML as a local Playwright response. Navigation to the first tribute draw took 783, 1253, 894, 817 and 834 ms. The median was **834 ms** against a budget of **2000 ms**. The release run logged no timing line.

These measurements include local delivery through the test harness. They exclude the three-second tribute hold and the 3D title load. Phone measurements follow the Android phase.

## Weapon crowd checks on 2026-12-22

Each row uses three 60-second runs of Mission 8 in Node 24.22.3 on the cloud AMD EPYC 7763, with the level-eight weapon selected, only sipahi and the stated peak limit of 200 or 12. The mean and peak counts come from the run with the lowest p99. Timings cover the rules after warm-up. They exclude rendering and phone performance.

| Weapon | Peak enemies | Mean ms | p99 ms | All three p99 values in ms |
| --- | ---: | ---: | ---: | --- |
| INSAS | 200 | 0.501 | 2.658 | 2.658, 2.790, 2.908 |
| LMG | 200 | 0.377 | 1.329 | 1.772, 3.773, 1.329 |
| Sniper | 200 | 0.545 | 3.067 | 5.867, 6.071, 3.067 |
| Grenade | 200 | 0.423 | 3.056 | 12.712, 6.058, 3.056 |
| Mortar | 200 | 0.503 | 3.974 | 3.974, 8.231, 6.384 |
| Bofors Top | 200 | 0.310 | 1.819 | 2.282, 2.840, 1.819 |
| Bayonet Ghera | 200 | 0.455 | 3.348 | 3.348, 3.688, 3.984 |

Before P031.27, p99 was 23.647, 14.968 and 29.905 ms. A CPU profile of the same crowd concentrated samples in enemy updates and separation. Reading each moving actor's radius once per step retained the pair order. Every enemy position and health value, plus the final world, matched the previous implementation for 1,890 steps with one enemy type and 290 steps with six types. Both reached 200 enemies.

### Walking cost under concurrent rendering

On the same Sniper case a second three-run series on CPUs 0 and 4 had p99 values of 6.432, 5.216 and 6.171 ms. The software renderer was assigned CPUs 1–3. These processes still shared the machine's CPU allowance. A 60-second CPU profile attributed 299 samples to walking, 155 to separation and 149 to other enemy updates.

P033.27 rejects obstacles outside a walker's possible overlap before looking up their type or measuring the exact distance. On CPUs 0 and 4, the three means fell from 0.791, 0.909 and 0.940 ms to 0.458, 0.641 and 0.576 ms. The corresponding p99 values were 2.467, 4.378 and 7.002 ms. The worst tail still missed the budget. Movement traces matched the earlier 1,890-step and 290-step trials exactly. These measurements do not establish a steady phone frame rate.

## Enemy crowd timings on 2026-12-22

Each row reports the best p99 from three 60-second, 1,800-tick mission 1 runs with a single enemy kind and the stated peak limit of 200 or 12. The mean comes from the same run. These are simulation costs on the cloud machine, excluding rendering. Each run used CPUs 0 and 4.

| Enemy | Peak alive | Mean ms | p99 ms | Three p99 readings in ms | Conditions |
| --- | ---: | ---: | ---: | --- | --- |
| Aam Sipahi | 200 | 0.610 | 4.528 | 6.646, 4.528, 13.570 | Over budget while rendering the squad shot on CPUs 1–3 |
| Aam Sipahi | 200 | 0.514 | 3.184 | 3.184, 3.297, 3.432 | After encoding finished, same code |
| Tez Wala | 200 | 0.473 | 3.653 | 11.651, 4.324, 3.653 | Two samples over budget, including concurrent 3D still capture |
| Bhaari Wala | 200 | 0.357 | 1.610 | 1.771, 7.190, 1.610 | Middle sample over budget |
| Bunker Wala | 12 | 0.013 | 0.067 | 0.108, 0.067, 0.210 | Stationary placement, peak shots 0. Measures idle overhead. |
| Sniper Wala | 200 | 0.635 | 3.551 | 7.177, 5.612, 22.187 then 4.631, 4.607, 3.551 | Nine shots at peak. Only one sample met budget. Long tails remain for P097. |
| Top Wala | 200 | 0.470 | 2.865 | 2.865, 4.816, 7.826 | Four shots at peak. Two samples over budget. |
| Drone | 200 | 0.423 | 2.484 | 8.279, 13.610, 16.066 then 3.449, 2.484, 3.983 | Peak shots 9. Second set after concurrent browser rendering eased. |
| Boss Commander | 12 | 0.102 | 0.743 | 0.969, 0.743, 0.937 | The uncapped wave probe was interrupted. Direct fill restored 12 bosses, with 39 shots at peak. |

## Campaign timing follow-up

After the full game tests ended, each mission with an earlier overrun through Mission 15 received one more 36,000-step sample. These values are independent of the original three-sample table. No changes to the simulation intervened. Mission 9 still missed 4 ms in its last minute. These wall-clock measurements include host scheduling delays and cannot certify handset performance.

| Mission | p99 ms | Last minute p99 ms | Maximum ms |
| --- | ---: | ---: | ---: |
| 1 | 1.381 | 0.389 | 75.268 |
| 4 | 1.853 | 0.211 | 66.659 |
| 9 | 2.689 | 5.238 | 149.491 |
| 10 | 3.043 | 1.245 | 215.448 |
| 15 | 3.018 | 0.655 | 101.907 |

## Campaign mission timings

Three 1,200-second runs per mission on the cloud CPU. The clock covers 36,000 rules steps after warm-up, restarting each time a mission ends. The mean and peaks belong to the sample with the lowest p99. These figures exclude the bot, rendering and real phone timing.

Mission 17 includes a second set of three runs, listed after the first three. All original samples exceeded 4 ms during concurrent rendering and test work. The repeat measured 1.184, 1.945 and 1.479 ms. The difference shows high variability on this shared machine.

| Mission | Peak enemies | Peak shots | Mean ms | Best p99 ms | All p99 samples, ms |
| --- | ---: | ---: | ---: | ---: | --- |
| 1 | 40 | 15 | 0.127 | 1.440 | 1.440, 3.171, 4.306 |
| 2 | 69 | 23 | 0.179 | 2.506 | 2.925, 2.506, 2.960 |
| 3 | 33 | 28 | 0.047 | 0.345 | 0.613, 0.409, 0.345 |
| 4 | 60 | 11 | 0.097 | 1.182 | 4.198, 1.532, 1.182 |
| 5 | 43 | 22 | 0.080 | 0.535 | 0.722, 0.713, 0.535 |
| 6 | 38 | 17 | 0.048 | 0.427 | 2.505, 0.444, 0.427 |
| 7 | 35 | 16 | 0.072 | 0.407 | 3.840, 3.326, 0.407 |
| 8 | 138 | 20 | 0.138 | 1.248 | 1.248, 3.100, 2.262 |
| 9 | 111 | 16 | 0.178 | 2.015 | 2.015, 4.206, 5.975 |
| 10 | 77 | 29 | 0.202 | 2.650 | 2.650, 4.282, 7.634 |
| 11 | 57 | 20 | 0.066 | 0.392 | 0.526, 0.392, 0.406 |
| 12 | 78 | 20 | 0.103 | 0.969 | 0.969, 1.537, 1.077 |
| 13 | 50 | 20 | 0.099 | 1.172 | 2.465, 1.172, 1.691 |
| 14 | 66 | 23 | 0.076 | 0.569 | 0.569, 0.588, 2.365 |
| 15 | 47 | 24 | 0.138 | 1.369 | 30.830, 4.830, 1.369 |
| 16 | 39 | 19 | 0.066 | 0.889 | 0.889, 3.385, 4.108 |
| 17 | 75 | 22 | 0.131 | 1.184 | 7.724, 7.916, 13.517, 1.184, 1.945, 1.479 |
| 18 | 138 | 24 | 0.163 | 1.601 | 1.601, 1.857, 15.580 |
| 19 | 80 | 21 | 0.206 | 2.732 | 2.732, 4.150, 11.586 |
| 20 | 99 | 34 | 0.128 | 0.929 | 1.793, 0.929, 1.002 |

## Endless bot baseline

The 2026-12-22 run of `node tools/endless-baseline.ts` used the simulated player. Five runs reached the 1,200-second cap while the soldier was still alive. Human survival times remain unmeasured.

| Seed | Seconds | Kills | Level | End |
| ---: | ---: | ---: | ---: | --- |
| 1999 | 1200.0 | 10485 | 45 | Time cap |
| 2000 | 591.0 | 2809 | 28 | Defeat |
| 2001 | 467.1 | 1826 | 22 | Defeat |
| 2002 | 1200.0 | 10664 | 45 | Time cap |
| 2003 | 1200.0 | 10617 | 45 | Time cap |
| 2004 | 1200.0 | 10540 | 45 | Time cap |
| 2005 | 384.4 | 1262 | 20 | Defeat |
| 2006 | 487.4 | 1966 | 24 | Defeat |
| 2007 | 1200.0 | 10556 | 45 | Time cap |
| 2008 | 540.8 | 2377 | 25 | Defeat |

Median survival was **895.5 seconds**.

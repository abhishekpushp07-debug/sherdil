# Where the work stopped

23 December 2026. The owner asked for a pause: everybody finished the pocket he was in, pushed and stopped. Nothing runs and nothing is scheduled.

- `claude/sherdil-native` holds the last state on which every build was green, plus the newest notes.
- `claude/sherdil-next` holds everything the twenty machines pushed, joined and compiling. It has red tests, so it is not published.
- `STATUS.md` counts the pockets on `claude/sherdil-next`, `README.md` holds the decisions, `AUDIT-1.md` and `AUDIT-2.md` the independent audits.

## Red on `claude/sherdil-next`

Tested as a whole at `4399cbb97`; after it only notes were added. Twelve tests fail in four builds: `ai` 1, `actors` 5, `firstnight` 5, `checkpoint-adapter` 1. `rules`, `rules/save` and `watch` are green, and `android-api` was green at `6fa88ed67`.

| Test | What it says | Owner |
|---|---|---|
| n027 RadioRun, seed 73 | A call for help went out and nobody answers it. New with the last two merges, in which M12 and M16 changed how men turn and make room | M17 with M12 and M16 |
| n041 OverlapTest, 4 cases | They do not know the new warning of the hut (HUT_THREAT) | M11 with M19 |
| n043 RealNightTest, "the radio and the fire do not wait for the last enemy" | Too few men are left alive, since men now go home | M04 with M19 |
| checkpoint-adapter FirstNightOnceTest, "the won night pays once" | Its player no longer wins the night on the newest rules, he still plays when the test expects a win | M18 with M19 |
| actors DrawnGunTest, "an empty gun is still seen" | A man who has given up still shows his gun | M18 (N018) with M02 |
| actors FrontTest, 3 cases | Ducked close to the bags, the sniper goes 10.5 cm into them, the khukri 1.1 cm, and no round leaves | M10 |
| actors StartTest, "a foe who gets up from the ground" | 14 of 960 starts hang in the air for up to 283 ms, 235 allowed | M09 |

## Known faults that no test shows yet

1. A night can still last for ever when the last attacker never comes to the hut. Decision 91, M19.
2. The first night is too easy. On Jawan a player without any device wins 29 of 30, and lying on the roof wins 20 of 20 on M07's map. Balance follows after 91 and the flankers' bounds: M19, M14, M17.
3. A roll from the belly leaves the drawn body up to 3.8 m behind. M01, repair in `evidence/Claude/review-bodies/long`.
4. Climbing with his back to the cover throws a boot 1.1 m in a tick. M09, red test in the same folder.
5. One tap of Aad lifts a prone man in 7 ticks instead of 18. Decision 85, M07.
6. The three wrong pockets of N021 in `AUDIT-2.md`. M11.

## To decide when work goes on

- Should the pistol come by itself in the first night? Decision 71 wants it, but `autoSidearm` is off by default there. `N046-cases.patch` has two cases that wait for the answer.
- M13 has not yet reviewed M16's repair of the man who steps to and fro (N023).

## Next step of each machine

Each one is written out in the evidence of its phase, `guide/native/evidence/Claude/N0xx.md`.

| Machine | First step |
|---|---|
| M01 N006 | Join `N019-slope.patch` and settle its one red ProneTest |
| M02 foe bodies | The man killed while getting up, then the shield that vanishes |
| M03 N008 | 89 with the gun's own settle time, then decision 65 from its patch |
| M04 N009, N043 | RealNightTest, then the open judgements |
| M05 films | 40 starts on Jawan with the honest beginner, on the joined state |
| M06 reviews | Tell the owners of faults 3 and 4, then the throw with M02 |
| M07 N012 | Four nights in which a guard climbed to the roof, then 76, the foes' speed, 85 |
| M08 N018 | 11 unexplained rays at the Golabaaz's collar, then N018.13 |
| M09 N019 | StartTest, then the height reads on raised ground |
| M10 N020 | The ducked reload from its patch, then FrontTest |
| M11 N021, N041 | OverlapTest, then the list of the audit |
| M12 N022 | GuardsTest of N041 with M11, one repair in .10, then `N022-waiting.patch.txt` |
| M13 N023 | The strict OpenTest and .09, then the two patches |
| M14 N024 | The flanker's count, .30, then the bounds; 80 and 87 stay parked |
| M15 N025 | `N025.17-place-in-cover`, then .11 |
| M16 N046 | Repair .05 (a log with an unknown item still opens), judge the 29 built pockets, and find out with M18 why nobody is tied in WildPlayTest any more |
| M17 N027 | CoverRun, the ladder and RadioRun once, now that 82 is in |
| M18 N034 | Four faults (187, 191, 194, 195), then the auditor's small tests |
| M19 N039 | 91, then the open review of 62 and 83 |
| M20 N044, N045 | The 8 breaker tests, then N045.08 |

## Only people can do these

The play decision at N050.23, the physical phone, listening to the two sound mixes (N021.26, N021.28), Hindi proof reading, and pictures that a stranger judges.

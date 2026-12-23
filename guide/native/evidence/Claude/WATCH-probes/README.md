# Probes of the motion judge

Not part of any build. Each belongs into `native/watch/src/test/kotlin/app/sherdil/watch/` of a throw-away worktree, without the ending `.txt`.

| File | What it measures | Was used on |
|---|---|---|
| `WallTest.kt.txt`, `WallTest2.kt.txt`, `wall.patch` | Soldier behind the wall: helmet, gun and hands over the edge or in the bags (M5, M14, M22, M23, M34, M35) | 18218676d with 634debdc8 and e0a9547d3 |
| `KindsTest.kt.txt`, `kinds-sheet.py` | The twelve kinds of foes: heads, backs, outlines at 20 and 40 m, run, crouch, fall (M29 to M31) | d6462c2b4 |
| `../WATCH-turns-probe.*` | 24 turns, standing and crouched (M18, M19) | 18218676d |

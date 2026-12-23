# Tools for N019, kept at the pause

None of this is part of the build. The test files go into `native/actors/src/test/kotlin/app/sherdil/actors/walk/` without `.off`; remove the sweeps again before a commit.

| File | What it is |
|---|---|
| `ProneOpenTest.kt.off` | 864 cases: prone taken back after he was moving. Three tests, red at e0a9547d. Not run on later commits |
| `ProneGuardTest.kt.off` | Four tests for breaks that `ProneTest` missed. Never compiled |
| `Down.kt.off` | The sweep of lying down and getting up in the open, copy as `DownTest.kt` |
| `Sweep.kt.off` | 1284 cases behind cover, copy as `SweepTest.kt`; `SWEEP_ONLY` and `SWEEP_OUT` in its head |
| `mutp.py`, `p1.txt` | The breaks of `Prone.kt`, `Descent.kt`, `Low.kt`, `Grounded.kt`, and the results so far: 91 of 131 run against `ProneTest` alone, 63 caught, 28 not |

`../N019-slope.patch` holds the slope, the softer start from crouch to prone and the face at the wall. It belongs on 61886e1e. One of 21 tests of `ProneTest` is red with it: behind his cover his helmet sinks a little more than 2 cm at tick 16.1, because hips, helmet and knee pull against each other there. No full run was made with it.

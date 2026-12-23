# Decision 76, half done: his height follows a change of stance

`N012-76-stance.patch` applies on ca8a09879. It holds the height for him and for foes, not the foes' speed limit and not decision 85. It is outside the build because no full run is green yet.

**Missing before it can be committed**
- n023 `BlindTest`, "a man who holds goes on firing blind…", is red since the warning waits until he is up. Not looked into.
- n023 `OpenTest`, seed 1: one skipped stop. Over 60 seeds 3 skips in 2651 moves with the height, 3 in 2635 without, so the old fault now meets seed 1.
- n026 `RealTest` was red on ca8a09879 without it too. Measure again on the newest join.
- Full runs of rules, save, ai, firstnight and actors, then deliberate breaks by somebody else. `ReferenceTest` now skips sight while the eyes move, so review that. M03's case, a running burst that stops when the eyes pass the edge, has no test.
- `actors` Prone.kt (77, 143), Crouch.kt (49, 50) and Behind.kt (133) read `change` only from Soldier and must read it from Body (M01).

**Design**
- `Eyes.kt`: `EyeCourse(to, from, ticks, done)` on Body beside `change`. `Body.eyes` stays the only source of a height, and `moveEyes` runs last in Stage.STANCE, so whatever begins, replaces or cancels a change goes on from the present height. No tick moves the eyes more than 0.18 m.
- `change` moved from Soldier to Body. Whoever moves a foe sets `Foe.wish`; stance and height flip at the end. In `look` the warning starts when he is up.
- His chance to be hit while he goes down is as before. On the first press of Aad foes now see him for about 4 ticks, where they lost him at once.

**After it, not begun**
1. Foes move at the slower speed of the two stances during a change: one function with `chooseGait`, with a test for a stance that flickers.
2. Decision 85: from prone Aad protects at once, but the body needs its 18 ticks, no peek and no shot before. `use` in TakeCover.kt sets `change = null`. `duckAfterRoll` uses the same function, so the same shortcut is likely after a roll; no test shows it yet.

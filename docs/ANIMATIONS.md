# Animation review

## Before

On 22 December 2026 the median mean was **101.686 ms** and the median p99 was **437.546 ms**. The three mean and p99 pairs in milliseconds were 101.686 and 437.546 / 98.985 and 371.378 / 153.552 and 622.860.

`taskset -c 0,2,4 node tools/draw-bench.ts` on Linux x86-64, AMD EPYC 7763, Node 24.22.3. Each run uses 30 warm-up frames followed by 300 full 720 × 1280 software frames. Mission 18 has 220 enemies, six simulated defeats, three blasts and one rail per tick, with a synchronous one-pixel readback. The timer excludes world creation and effect updates. This measures the overhead renderer under artificial load. It cannot establish phone or 3D frame rates.

## Review

| Verified | Animation | Evidence |
| --- | --- | --- |
| [x] | Walk | Mission 1 body height relative to the shadow changed by 0.975 px in motion and returned to zero when stopped. |
| [x] | Fire | The Mission 1 rifle tip moved from 24 to 21 px for two ticks, then back to 24. |
| [x] | Enemy hit | A heavy enemy flashed white and moved 2 px for two visible ticks. Its position in the world stayed fixed. |
| [x] | Enemy falls | At 0.2 s the model had 68% scale and 20% opacity. Tick eight left only the fading stain. |
| [x] | Blast | The Mission 2 grenade disc and core began at 36 and 28.8 px, measured 54 and 14.4 px at 0.2 s and cleared at 0.4 s. |
| [x] | Screen shake | A Mission 7 shell shifted the view by (−0.97, 1.56) px at impact and returned to (0, 0). |
| [x] | Hurt flash | A Mission 1 hit with shake and blood off changed only the edge glow. No pixels in the center changed. |
| [x] | Level-up | In a Mission 1 test with a staged Josh pickup, all 16 sparks moved while the simulation stayed at tick four. Touch and keyboard input were ignored before the three cards opened. |
| [x] | Card pick | The selected card grows by 6% while the other two slide and fade over 120 ms. See the card pose test and Mission 1 review. |
| [x] | Josh | A nearby diamond moved 42 px in three ticks in Mission 1, matching 420 px per second. |
| [x] | Crate | A supply crate moved 2.46 px between samples while its 13 px shadow stayed in place. |
| [x] | Warning circle | A Mission 7 fuse grew from zero to 38.13 to 74.53 px inside a fixed 78 px rim. |
| [x] | Sniper line | Mission 5 showed a 2.5 px sight line at 75% opacity followed by a 4 px flash for 0.18 s. |
| [x] | Flare | The Mission 5 shade fell from 1 to 0.556 to 0 and returned through 0.5. The 3D camera also faded the light and fog. |
| [x] | Blizzard | All 70 streaks in Mission 8 moved down and right with individual speeds. |
| [x] | Boss shield | The 42 px grey dashed ring around the Mission 10 Commander cleared into 24 sparks on shield loss. |
| [x] | Stars | The victory report showed 50.4 px stars peaking at 60.48 px in sequence. |
| [x] | Buttons | The screens test verifies 96% size at 20 ms and full size at 80 ms. |
| [x] | Coin count | The results test reaches the full amount after 0.8 s. A tap in Chromium took the win report from 0 to 1,250 coins in one frame. |

## After

The median mean was **80.716 ms** against **101.686 ms** before, a change of **-20.6%**. Median p99 was **392.316 ms**. The final mean and p99 pairs were 146.307 and 695.524 / 77.053 and 170.377 / 80.716 and 392.316.

The first implementation averaged 126.691 ms at the median, over the 10% limit. The pairs were 137.660 and 643.136 / 93.460 and 458.864 / 126.691 and 592.884. Profiling included frames with and without the new fall drawings. The machine showed long stalls even with falling enemies removed. The final renderer skips off-screen falls and stains, batches the four small stain marks into one fill, and avoids covering the whole canvas twice when the field already fills it.

Individual runs varied widely. The observed median meets the relative budget, but this software stress test is still slow. These results do not establish a consistent speedup or smooth play on a device. The animation samples used controlled game states. The sniper check used Mission 5, where the sniper actually spawns.

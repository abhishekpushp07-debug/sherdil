# Long random play that looks at every drawn body

Six seeds of one minute, 15 real foes, random thumbs, forced kills; two seeds flat, four on slopes up to about 0.3. Three moments of every tick. Counts are from `claude/sherdil-n007` at `364451ebb` unless it says otherwise. The soldier could not die, and rolling and climbing were off.

`LongTest`, `TwiceTest` and `ScenesTest` go into the tests of `native/watch`. `LowGunTest` and `LyingDeathTest` go into the tests of `native/actors`, package `foe`; each has one man, and they fail on `364451ebb`.

| # | Find | Owner |
|---|---|---|
| 1 | A foe who gets up and runs leaves his drawn body up to 3.0 m behind (1.6 m at `364451ebb`) and jumps to it in one frame. | N006, waits for the rules |
| 2 | A foe who dies on his belly gets the fall of a standing man: his legs kick at 53 m/s and his boots go into the ground, 0.20 m on the flat, up to 0.74 m on a slope. | N007 |
| 3 | A foe with a low gun who turns: ankles up to 33 degrees past their limit, and the gun swings 142 degrees in half a tick. | N007 |
| 4 | The soldier with random thumbs: about 30 % of the frames with his gun up are beyond what his arms reach, about 17 % have a palm more than 1 cm off the gun, at worst 83 cm. | N006, N019.10 |
| 5 | Men who lie on a slope lie level: toes up to 24 cm in the ground. | N006 |
| 6 | The soldier turns up to 166 degrees in one frame when he is back on his feet (`Prone.kt`, `handover`). Tried: `standing(Placement(end.body.at, end.body.turn.heading()), stance)`. | N006 |
| 7 | A boot goes into the ground on a sharp turn: 6 cm on the flat, up to 27 cm on slopes. | N019 |

For 2, tried on an older merge: `private val lies = (start.pose[Bone.PELVIS] * Vec3.UP).y < 0.5`, and `lies -> start` first in `at(seconds)`.

Sound: no NaN and no exception. Two runs of the same input are equal to the last bit, also at 60 frames, uneven frames and with pauses. An hour of ticks kept no growing memory, but all foes were dead long before its end.

## Again on `claude/sherdil-n006` at `e0a9547d3`

`Walker.observe(world, recent)` turns the soldier's hips after his aim there, but only when it gets the `Recent`, which must observe the tick first. The first runs did not pass it. The same six seeds, out of about 25,700 frames with his gun up:

| | Without `recent` | With it |
|---|---|---|
| His arms do not reach that far round | 6,663 | 2,647 |
| A palm more than 1 cm off the gun | 3,670 | 1,352 |

`Man.kt` in `native/watch` did not pass it at that commit; `claude/sherdil-next` does since `5629f93d7`. `LongTest` passes it now, so it needs `e0a9547d3` or later.

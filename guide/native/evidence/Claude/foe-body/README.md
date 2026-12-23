# Foe bodies: where the work stopped

The owner asked for a pause on 23 December 2026. Everything that works is on `claude/sherdil-n007`. This folder holds what does not belong in the build yet.

## Half done

| File | What it is | What is missing |
|---|---|---|
| `runner-fall.patch` | A running man falls forward over his knees onto his chest. Applies to `Fall.kt` of d3bde17d6 | A three-way merge onto today's `Fall.kt`, a test, a look at the sheet |
| `longer-legs.patch` | Straighter legs for men who lie. Applies to 7e64ad457 | An experiment only: it reads its numbers from a system property and crashes without it |
| `AttackProbe.kt.txt` | 18 scenes that do several things to a man at once | More than 2 seeds, turning at the speed of the real rules, and the four mistakes below |
| `RealFightProbe.kt.txt` | Men who give up in 30 real fights | Finished; kept for repeating |

Not to be believed in `attack-seeds-1-2.txt`: "left" for lying men (measured at the standing place), "gunInMan" for living men (their own hands), "slide" for lying men, and "fall kick" at f4 and f5 (one moment was put in twice).

## Known faults, in the order I would repair them

Figures of the attack are from 6d85c4f52, before the newest repairs, and from a man who turns faster than the rules may allow. Measure again before repairing.

1. **Killed while getting up:** a boot is still 58 mm in flat ground for one man of M06's long play (497 before 83a91b291). In the attack a toe moved at 42 m/s and a foot stayed 15 cm in the air.
2. **Shield:** it vanishes in the tick its bearer dies. It should tip over flat beside him: `FoeMoment.shield: Frame?`, agreed with M08.
3. **Hit while lying down or getting up:** a shin 17 cm in the ground; about 5 cm without the hit.
4. **Killed near a wall:** gun or forearm 20 cm inside a sandbag wall 45 cm away, in all 12 runs.
5. **Hit while walking, turning or changing stance:** boots 4 to 5 cm in the ground.
6. **Lying man on his gun when he dies:** up to 41 mm. He knows only one way to fall.
7. **Hills:** a dead man's toes 78 mm in the ground. The lying pose on slopes is with M01.
8. **Arriving at cover:** the gun up to 44 cm inside it for a few frames.
9. **Four men in 30 fights** jerk at 2.6 to 2.9 m/s two ticks before they give up (limit 2.5); cause unknown.

For M09, visible in the bare walk without the foe layer: a fast turn bends the trunk too far (waist 13.7 degrees, neck 16.9, head 11.9; we correct it for living foes only), and at the end of getting up the hips jump about 105 degrees in half a tick (M06's long play, seed 9, tick 1288, man 13).

M06's "flips" of dead men are no fault: the test takes the compass direction of a side that points up. The hips turn at most 5 degrees in half a tick.

## Then

- Falls that differ: legs, runner, direction of the round (`blow` is not used yet), men at walls.
- Kits: M08's `FoeKind.bulk` says how thick each man is. M08 fits the hanging gear once our lying poses are final.
- `Walker.sample(fraction, arms = !living.armed)` in `FoeBody.base`, proposed by M06 for speed. Check it with a man who gives up and takes up arms again.
- Shout with a hand signal, radio call, reload, the camp. M06 builds the throw, M10 the final lying hold, which replaces `Lying.kt`.

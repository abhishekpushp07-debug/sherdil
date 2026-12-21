# INSAS (`insas`)

Pattern: `aimed`. Range 400 px.

- **Feel:** The rifle you always have. It finds the nearest enemy and never stops. It should sound light and quick.
- **Role:** Single-target damage. The only weapon that reaches level 8 in most runs, so it carries the late game against the boss.
- **Rule:** Aims at the nearest living enemy inside range and inside what the soldier can see. From level 4 it fires two rounds side by side, from level 8 three. Rounds pierce at higher levels.
- **Edge cases:** If no enemy is in range it does not fire and tries again in 0.1 s; the cooldown is not wasted. Rounds fly over rocks: cover never blocks the soldier's own fire. The soldier's body turns to face the target when it fires. Nothing else turns him.
- **Look:** A short orange streak with a pale core, 5 px wide, trailing 22 px behind each round.
- **Sound:** fire (names from `design/sfx.json`)
- **Tuning range:** Level-8 damage 20 to 28; level-8 cooldown 0.18 to 0.24 s.

## Levels
| Level | Damage | Cooldown s | Count | Radius px | Damage a second on one enemy |
|---|---|---|---|---|---|
| 1 | 9 | 0.42 | 1 | - | 21 |
| 2 | 11 | 0.39 | 1 | - | 28 |
| 3 | 13 | 0.36 | 2 | - | 72 |
| 4 | 15 | 0.33 | 2 | - | 91 |
| 5 | 18 | 0.29 | 2 | - | 124 |
| 6 | 20 | 0.26 | 2 | - | 154 |
| 7 | 22 | 0.23 | 3 | - | 287 |
| 8 | 24 | 0.20 | 3 | - | 360 |

## Seconds to kill one enemy (base health, no growth)
| Level | Aam Sipahi | Tez Wala | Bhaari Wala |
|---|---|---|---|
| 1 | 0.6 | 0.3 | 3.3 |
| 2 | 0.4 | 0.2 | 2.5 |
| 3 | 0.2 | 0.1 | 1.0 |
| 4 | 0.1 | 0.1 | 0.8 |
| 5 | 0.1 | 0.1 | 0.6 |
| 6 | 0.1 | 0.0 | 0.5 |
| 7 | 0.0 | 0.0 | 0.2 |
| 8 | 0.0 | 0.0 | 0.2 |

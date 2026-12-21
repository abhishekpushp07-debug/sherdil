# LMG (`lmg`)

Pattern: `radial`. Range 300 px.

- **Feel:** A ring of bullets, like a firework going off around you. Each burst starts a little rotated from the last.
- **Role:** Crowd control close in. Weak against one big target, wonderful when surrounded.
- **Rule:** Fires `count` rounds evenly around the full circle. The first round points at half of the current blade angle, so the pattern turns over time. Fires only if any enemy is within 1.2 times its range.
- **Edge cases:** Rounds live for range divided by speed seconds, about 0.64 s. With 14 rounds at level 8 the gap between rounds at 150 px is 67 px: small enemies can slip between. That is intended.
- **Look:** The same streak as the INSAS, fired as a ring.
- **Sound:** fire_lmg (names from `design/sfx.json`)
- **Tuning range:** Count at level 8 from 12 to 16; cooldown at level 8 from 0.75 to 1.0 s.

## Levels
| Level | Damage | Cooldown s | Count | Radius px | Damage a second on one enemy |
|---|---|---|---|---|---|
| 1 | 6 | 1.50 | 5 | - | 4 |
| 2 | 7 | 1.41 | 6 | - | 5 |
| 3 | 9 | 1.31 | 8 | - | 7 |
| 4 | 10 | 1.22 | 9 | - | 8 |
| 5 | 11 | 1.13 | 10 | - | 10 |
| 6 | 12 | 1.04 | 11 | - | 12 |
| 7 | 14 | 0.94 | 13 | - | 15 |
| 8 | 15 | 0.85 | 14 | - | 18 |

## Seconds to kill one enemy (base health, no growth)
| Level | Aam Sipahi | Tez Wala | Bhaari Wala |
|---|---|---|---|
| 1 | 3.0 | 1.8 | 17.5 |
| 2 | 2.4 | 1.4 | 14.1 |
| 3 | 1.7 | 1.0 | 10.2 |
| 4 | 1.5 | 0.9 | 8.5 |
| 5 | 1.2 | 0.7 | 7.2 |
| 6 | 1.0 | 0.6 | 6.1 |
| 7 | 0.8 | 0.5 | 4.7 |
| 8 | 0.7 | 0.4 | 4.0 |

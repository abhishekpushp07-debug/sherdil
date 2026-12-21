# Bayonet Ghera (`bayonet`)

Pattern: `orbit`. Range 0 px.

- **Feel:** Blades circling the soldier like a fan. A soft metal swish each time they bite.
- **Role:** Personal space. Stops runners from touching you.
- **Rule:** `count` blades circle the soldier at radius `area`, 3.2 radians per second. Every `cooldown` seconds each blade damages every enemy within 18 px of it plus the enemy's own radius.
- **Edge cases:** Blades pass through rocks. The blade angle is also what turns the LMG pattern, so it advances even when the bayonet is not owned.
- **Look:** Pale steel bars 36 px long with a brown grip, circling the soldier.
- **Sound:** blade (names from `design/sfx.json`)
- **Tuning range:** Radius at level 8 from 80 to 96 px.

## Levels
| Level | Damage | Cooldown s | Count | Radius px | Damage a second on one enemy |
|---|---|---|---|---|---|
| 1 | 8 | 0.34 | 2 | 58 | 24 |
| 2 | 10 | 0.33 | 3 | 62 | 30 |
| 3 | 13 | 0.31 | 3 | 67 | 42 |
| 4 | 15 | 0.30 | 4 | 71 | 50 |
| 5 | 17 | 0.28 | 4 | 75 | 61 |
| 6 | 19 | 0.27 | 5 | 79 | 70 |
| 7 | 22 | 0.25 | 5 | 84 | 88 |
| 8 | 24 | 0.24 | 6 | 88 | 100 |

## Seconds to kill one enemy (base health, no growth)
| Level | Aam Sipahi | Tez Wala | Bhaari Wala |
|---|---|---|---|
| 1 | 0.5 | 0.3 | 3.0 |
| 2 | 0.4 | 0.2 | 2.3 |
| 3 | 0.3 | 0.2 | 1.7 |
| 4 | 0.2 | 0.1 | 1.4 |
| 5 | 0.2 | 0.1 | 1.2 |
| 6 | 0.2 | 0.1 | 1.0 |
| 7 | 0.1 | 0.1 | 0.8 |
| 8 | 0.1 | 0.1 | 0.7 |

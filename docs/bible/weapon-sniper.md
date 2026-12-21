# Sniper (`sniper`)

Pattern: `rail`. Range 640 px.

- **Feel:** One hard crack and a pale line across the screen. Everything on the line is hit.
- **Role:** Kills heavies and gun crews. Opens on total stars, not on a mission, so careful players get it earlier.
- **Rule:** Picks the enemy with the most health inside range, draws a straight line from the soldier through it to full range, and damages every enemy within 6 px of that line. Higher levels fire at the two or three toughest at once.
- **Edge cases:** Ties in health are broken by lower enemy id, so the result is the same on every device. A bunker in its armoured state still takes only 10 percent. The line is instant; there is no bullet to dodge or block.
- **Look:** A pale yellow line 4 px wide from the soldier to full range, fading in 0.18 s.
- **Sound:** rail (names from `design/sfx.json`)
- **Tuning range:** Level-1 damage 40 to 55; cooldown 2.0 to 2.6 s.

## Levels
| Level | Damage | Cooldown s | Count | Radius px | Damage a second on one enemy |
|---|---|---|---|---|---|
| 1 | 48 | 2.40 | 1 | - | 20 |
| 2 | 65 | 2.24 | 1 | - | 29 |
| 3 | 83 | 2.09 | 2 | - | 40 |
| 4 | 100 | 1.93 | 2 | - | 52 |
| 5 | 118 | 1.77 | 2 | - | 67 |
| 6 | 135 | 1.61 | 2 | - | 84 |
| 7 | 153 | 1.46 | 3 | - | 105 |
| 8 | 170 | 1.30 | 3 | - | 131 |

## Seconds to kill one enemy (base health, no growth)
| Level | Aam Sipahi | Tez Wala | Bhaari Wala |
|---|---|---|---|
| 1 | 0.6 | 0.3 | 3.5 |
| 2 | 0.4 | 0.2 | 2.4 |
| 3 | 0.3 | 0.2 | 1.8 |
| 4 | 0.2 | 0.1 | 1.4 |
| 5 | 0.2 | 0.1 | 1.0 |
| 6 | 0.1 | 0.1 | 0.8 |
| 7 | 0.1 | 0.1 | 0.7 |
| 8 | 0.1 | 0.1 | 0.5 |

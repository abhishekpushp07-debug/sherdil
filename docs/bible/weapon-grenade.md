# Grenade (`grenade`)

Pattern: `lob`. Range 340 px.

- **Feel:** A lob, a short breath, a thump. The amber circle shows where it will land.
- **Role:** First area weapon. Teaches the player to read circles.
- **Rule:** Marks an amber circle on the nearest enemy; after 0.55 s everything inside takes damage. Extra grenades at higher levels land on random enemies in range, each 0.12 s after the last.
- **Edge cases:** The circle stays where the enemy was. Fast enemies may run out of it. The soldier is never hurt by his own blasts.
- **Look:** An amber circle outline at the target; a filled amber disc grows inside it as the fuse burns; then the blast.
- **Sound:** lob, then boom (names from `design/sfx.json`)
- **Tuning range:** Radius at level 1 from 64 to 80 px; fuse 0.45 to 0.65 s.

## Levels
| Level | Damage | Cooldown s | Count | Radius px | Damage a second on one enemy |
|---|---|---|---|---|---|
| 1 | 26 | 2.50 | 1 | 72 | 10 |
| 2 | 34 | 2.36 | 1 | 78 | 14 |
| 3 | 43 | 2.21 | 2 | 83 | 19 |
| 4 | 51 | 2.07 | 2 | 89 | 25 |
| 5 | 59 | 1.93 | 2 | 95 | 31 |
| 6 | 67 | 1.79 | 2 | 101 | 37 |
| 7 | 76 | 1.64 | 3 | 106 | 46 |
| 8 | 84 | 1.50 | 3 | 112 | 56 |

## Seconds to kill one enemy (base health, no growth)
| Level | Aam Sipahi | Tez Wala | Bhaari Wala |
|---|---|---|---|
| 1 | 1.2 | 0.7 | 6.7 |
| 2 | 0.8 | 0.5 | 4.9 |
| 3 | 0.6 | 0.4 | 3.6 |
| 4 | 0.5 | 0.3 | 2.8 |
| 5 | 0.4 | 0.2 | 2.3 |
| 6 | 0.3 | 0.2 | 1.9 |
| 7 | 0.3 | 0.2 | 1.5 |
| 8 | 0.2 | 0.1 | 1.2 |

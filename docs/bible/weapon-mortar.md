# Mortar (`mortar`)

Pattern: `sky`. Range 540 px.

- **Feel:** Whistle, pause, crump. Bigger circles than the grenade, further away.
- **Role:** Long-range area damage. Softens a wave before it arrives.
- **Rule:** Picks `count` random enemies within 540 px and drops a shell on each after 0.9 s, 0.15 s apart.
- **Edge cases:** Because targets are random it sometimes spends a shell on a lone enemy. That keeps it below the Bofors.
- **Look:** As the grenade, larger.
- **Sound:** whistle, then boom (names from `design/sfx.json`)
- **Tuning range:** Count at level 8 from 3 to 5.

## Levels
| Level | Damage | Cooldown s | Count | Radius px | Damage a second on one enemy |
|---|---|---|---|---|---|
| 1 | 40 | 3.80 | 1 | 86 | 11 |
| 2 | 52 | 3.60 | 1 | 92 | 14 |
| 3 | 64 | 3.40 | 2 | 97 | 19 |
| 4 | 76 | 3.20 | 2 | 103 | 24 |
| 5 | 89 | 3.00 | 3 | 109 | 30 |
| 6 | 101 | 2.80 | 3 | 115 | 36 |
| 7 | 113 | 2.60 | 4 | 120 | 43 |
| 8 | 125 | 2.40 | 4 | 126 | 52 |

## Seconds to kill one enemy (base health, no growth)
| Level | Aam Sipahi | Tez Wala | Bhaari Wala |
|---|---|---|---|
| 1 | 1.1 | 0.7 | 6.6 |
| 2 | 0.8 | 0.5 | 4.8 |
| 3 | 0.6 | 0.4 | 3.7 |
| 4 | 0.5 | 0.3 | 2.9 |
| 5 | 0.4 | 0.2 | 2.4 |
| 6 | 0.3 | 0.2 | 1.9 |
| 7 | 0.3 | 0.2 | 1.6 |
| 8 | 0.2 | 0.1 | 1.3 |
